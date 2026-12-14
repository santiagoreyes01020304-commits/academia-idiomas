package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.config.AptiaDocProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Único punto de comunicación de la plataforma con el proveedor de IA mediante el
 * protocolo compatible con OpenAI. Con Google Gemini (proveedor por defecto) usa el
 * endpoint compatible Chat Completions; con OpenAI usa la Responses API.
 * No conoce usuarios ni academias: recibe instrucciones y mensajes ya preparados
 * por AptiaDocUsoService y devuelve el texto y los tokens consumidos.
 */
@Service
public class OpenAiCliente {

    private static final Log log = LogFactory.getLog(OpenAiCliente.class);

    /** Margen de tokens para el razonamiento interno de Gemini, que cuenta dentro del límite de salida. */
    private static final int MARGEN_RAZONAMIENTO_GEMINI = 1024;

    /** Mensaje de la conversación: rol "user" o "assistant". */
    public record MensajeIa(String rol, String contenido) {}

    public record RespuestaIa(String texto, int tokensEntrada, int tokensSalida, String modelo, boolean incompleta) {}

    /** Error controlado de la integración; el código se guarda en IaConsumo. */
    public static class IaException extends RuntimeException {
        private final String codigo;
        public IaException(String codigo, String mensaje) { super(mensaje); this.codigo = codigo; }
        public String getCodigo() { return codigo; }
    }

    private static final long PAUSA_MODELO_MS = 5 * 60 * 1000L;
    private static final long PAUSA_MODELO_RETIRADO_MS = 60 * 60 * 1000L;
    private final java.util.concurrent.ConcurrentHashMap<String, Long> enPausa = new java.util.concurrent.ConcurrentHashMap<>();
    private final AptiaDocProperties props;
    private final ObjectMapper mapper;
    private final RestClient http;

    public OpenAiCliente(AptiaDocProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;
        // HTTP/1.1 y cuerpo en memoria: la petición viaja con Content-Length, el formato más compatible.
        HttpClient cliente = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(cliente);
        fabrica.setReadTimeout(Duration.ofSeconds(props.getTiempoEsperaSegundos()));
        this.http = RestClient.builder()
                .requestFactory(new BufferingClientHttpRequestFactory(fabrica))
                .baseUrl(props.getUrl())
                .build();
    }

    public RespuestaIa generar(String instrucciones, List<MensajeIa> mensajes, int maxTokens,
                               String esfuerzo, String identificador) {
        if (!props.configurado()) {
            throw new IaException("NO_CONFIGURADO", "AptiaDoc AI no está configurado en el servidor");
        }
        String esf = esfuerzo != null && !esfuerzo.isBlank() ? esfuerzo : props.getRazonamiento();
        boolean gemini = props.esGemini();
        ObjectNode cuerpo = gemini
                ? cuerpoChat(instrucciones, mensajes, maxTokens + MARGEN_RAZONAMIENTO_GEMINI, esf)
                : cuerpoResponses(instrucciones, mensajes, maxTokens, esf, identificador);
        String ruta = gemini ? "/chat/completions" : "/responses";

        // Cadena de modelos: el principal (dos intentos) y, si está saturado o no disponible,
        // los modelos de respaldo en orden. Un error de credencial detiene la cadena de inmediato.
        // Un modelo que acaba de responder "saturado" o no respondió a tiempo queda en pausa unos
        // minutos: se pasa directo al siguiente de la cadena y no se repite la espera en cada mensaje.
        List<String> cadena = new ArrayList<>();
        cadena.add(props.getModelo());
        for (String m : props.getModelosRespaldo()) if (!cadena.contains(m)) cadena.add(m);
        long ahora = System.currentTimeMillis();
        // Los modelos en pausa no se descartan: pasan al final de la cadena como último recurso.
        List<String> modelos = new ArrayList<>();
        List<String> pausados = new ArrayList<>();
        for (String m : cadena) {
            if (enPausa.getOrDefault(m, 0L) > ahora) { pausados.add(m); continue; }
            modelos.add(m);
            if (modelos.size() == 1 && m.equals(props.getModelo())) modelos.add(m); // el principal se intenta dos veces
        }
        modelos.addAll(pausados);

        JsonNode r = null;
        int ultimoEstado = 0;
        String ultimoDetalle = null;
        boolean ultimoFueTiempo = false;
        int estadoSaturacion = 0;
        String detalleSaturacion = null;
        for (int i = 0; i < modelos.size() && r == null; i++) {
            String modelo = modelos.get(i);
            boolean repeticion = i > 0 && modelo.equals(modelos.get(i - 1));
            if (repeticion) esperar(1500);
            else if (i > 0) log.warn("AptiaDoc AI: modelo anterior sin respuesta; se usa el modelo de respaldo " + modelo);
            cuerpo.put("model", modelo);
            try {
                r = enviar(ruta, cuerpo);
                enPausa.remove(modelo);
            } catch (RestClientResponseException e) {
                ultimoEstado = e.getStatusCode().value();
                ultimoDetalle = e.getResponseBodyAsString();
                ultimoFueTiempo = false;
                String d = ultimoDetalle == null ? "" : ultimoDetalle.replaceAll("\\s+", " ");
                log.warn("AptiaDoc AI: " + props.getNombreProveedor() + " (" + modelo + ") respondió "
                        + ultimoEstado + ": " + d.substring(0, Math.min(240, d.length())));
                if (esErrorDeCredencial(ultimoEstado, ultimoDetalle)) throw traducirError(ultimoEstado, ultimoDetalle);
                if (ultimoEstado >= 500 || ultimoEstado == 429) {
                    pausar(modelo, PAUSA_MODELO_MS);
                    estadoSaturacion = ultimoEstado;
                    detalleSaturacion = ultimoDetalle;
                }
                else if (ultimoEstado == 404) pausar(modelo, PAUSA_MODELO_RETIRADO_MS); // modelo retirado o inexistente
                // un error que no es de saturación no se reintenta con el mismo modelo
                if (!(ultimoEstado >= 500) && i + 1 < modelos.size() && modelos.get(i + 1).equals(modelo)) i++;
            } catch (RuntimeException e) {
                // Tiempo de espera agotado o conexión interrumpida (incluye la cancelación interna del cliente HTTP).
                Throwable causa = e;
                while (causa.getCause() != null && causa.getCause() != causa) causa = causa.getCause();
                log.warn("AptiaDoc AI: fallo de conexión con " + props.getNombreProveedor() + " (" + modelo + "): "
                        + e.getClass().getSimpleName() + " / " + causa.getClass().getSimpleName() + ": " + causa.getMessage());
                ultimoFueTiempo = true;
                pausar(modelo, PAUSA_MODELO_MS);
            }
        }
        if (r == null) {
            if (ultimoFueTiempo) {
                throw new IaException("TIEMPO_AGOTADO", props.getNombreProveedor() + " no respondió a tiempo; intenta de nuevo en unos minutos");
            }
            // Si el último modelo estaba retirado (404) pero otro estaba saturado, se informa la saturación.
            if (ultimoEstado == 404 && estadoSaturacion != 0) throw traducirError(estadoSaturacion, detalleSaturacion);
            throw traducirError(ultimoEstado, ultimoDetalle);
        }
        if (r == null) throw new IaException("RESPUESTA_VACIA", props.getNombreProveedor() + " no devolvió contenido");
        return gemini ? leerChat(r) : leerResponses(r);
    }

    private void pausar(String modelo, long ms) {
        enPausa.put(modelo, System.currentTimeMillis() + ms);
    }

    private JsonNode enviar(String ruta, ObjectNode cuerpo) {
        return http.post().uri(ruta)
                .header("Authorization", "Bearer " + props.credencial())
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .body(JsonNode.class);
    }

    private static void esperar(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    // ---------------------------------------------------------------- Chat Completions (Gemini)

    private ObjectNode cuerpoChat(String instrucciones, List<MensajeIa> mensajes, int maxTokens, String esfuerzo) {
        ObjectNode cuerpo = mapper.createObjectNode();
        cuerpo.put("model", props.getModelo());
        ArrayNode lista = cuerpo.putArray("messages");
        lista.addObject().put("role", "system").put("content", instrucciones);
        for (MensajeIa m : mensajes) {
            lista.addObject().put("role", "assistant".equals(m.rol()) ? "assistant" : "user").put("content", m.contenido());
        }
        cuerpo.put("max_tokens", maxTokens);
        // Gemini 3 no permite desactivar el razonamiento: "none" se trata como "low".
        String e = "none".equalsIgnoreCase(esfuerzo) || "minimal".equalsIgnoreCase(esfuerzo) ? "low" : esfuerzo;
        if (e != null && !e.isBlank()) cuerpo.put("reasoning_effort", e);
        return cuerpo;
    }

    private RespuestaIa leerChat(JsonNode r) {
        JsonNode eleccion = r.path("choices").path(0);
        String texto = eleccion.path("message").path("content").asText("").trim();
        JsonNode uso = r.path("usage");
        boolean incompleta = "length".equals(eleccion.path("finish_reason").asText());
        return new RespuestaIa(texto, uso.path("prompt_tokens").asInt(0), uso.path("completion_tokens").asInt(0),
                r.path("model").asText(props.getModelo()), incompleta);
    }

    // ---------------------------------------------------------------- Responses API (OpenAI)

    private ObjectNode cuerpoResponses(String instrucciones, List<MensajeIa> mensajes, int maxTokens,
                                       String esfuerzo, String identificador) {
        ObjectNode cuerpo = mapper.createObjectNode();
        cuerpo.put("model", props.getModelo());
        cuerpo.put("instructions", instrucciones);
        ArrayNode entrada = cuerpo.putArray("input");
        for (MensajeIa m : mensajes) {
            entrada.addObject().put("role", "assistant".equals(m.rol()) ? "assistant" : "user").put("content", m.contenido());
        }
        cuerpo.put("max_output_tokens", maxTokens);
        cuerpo.put("store", false);
        if (esfuerzo != null && !esfuerzo.isBlank()) cuerpo.putObject("reasoning").put("effort", esfuerzo);
        if (identificador != null) cuerpo.put("safety_identifier", hash(identificador));
        return cuerpo;
    }

    private RespuestaIa leerResponses(JsonNode r) {
        StringBuilder texto = new StringBuilder();
        for (JsonNode item : r.path("output")) {
            if (!"message".equals(item.path("type").asText())) continue;
            for (JsonNode c : item.path("content")) {
                if ("output_text".equals(c.path("type").asText())) texto.append(c.path("text").asText());
                if ("refusal".equals(c.path("type").asText())) texto.append(c.path("refusal").asText());
            }
        }
        JsonNode uso = r.path("usage");
        boolean incompleta = "incomplete".equals(r.path("status").asText());
        return new RespuestaIa(texto.toString().trim(), uso.path("input_tokens").asInt(0),
                uso.path("output_tokens").asInt(0), r.path("model").asText(props.getModelo()), incompleta);
    }

    // ---------------------------------------------------------------- errores

    private static boolean esErrorDeCredencial(int estado, String cuerpo) {
        String c = cuerpo == null ? "" : cuerpo.toUpperCase();
        return estado == 401 || estado == 403 || (estado == 400 && (c.contains("API_KEY") || c.contains("API KEY")));
    }

    private IaException traducirError(int estado, String cuerpo) {
        // Se registra solo el código de estado: nunca la clave ni el contenido enviado.
        log.warn("AptiaDoc AI: " + props.getNombreProveedor() + " respondió con estado " + estado);
        String c = cuerpo == null ? "" : cuerpo.toUpperCase();
        String p = props.getNombreProveedor();
        // Gemini responde 400 cuando la clave no es válida.
        if (estado == 401 || estado == 403 || (estado == 400 && (c.contains("API_KEY") || c.contains("API KEY")))) {
            return new IaException("CREDENCIAL_INVALIDA", "La credencial de " + p + " no es válida o no tiene permisos");
        }
        if (estado == 429) {
            return new IaException("LIMITE_PROVEEDOR", p + " rechazó la solicitud por límite de uso o saldo insuficiente");
        }
        if (estado == 500 || estado == 502 || estado == 503 || estado == 504) {
            return new IaException("PROVEEDOR_SATURADO", p + " está saturado en este momento; intenta de nuevo en unos minutos");
        }
        if (estado == 400 || estado == 404) {
            return new IaException("SOLICITUD_RECHAZADA", p + " rechazó la solicitud (revise el modelo configurado)");
        }
        return new IaException("ERROR_PROVEEDOR", "El servicio de " + p + " no está disponible en este momento");
    }

    /** Identificador anónimo para el control de abuso del proveedor: no revela el usuario real. */
    private static String hash(String valor) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d).substring(0, 32);
        } catch (Exception e) {
            return null;
        }
    }
}
