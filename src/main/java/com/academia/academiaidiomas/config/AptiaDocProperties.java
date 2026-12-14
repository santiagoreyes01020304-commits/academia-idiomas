package com.academia.academiaidiomas.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Configuración de AptiaDoc AI.
 *
 * El proveedor es configurable: GEMINI (Google Gemini, por defecto) u OPENAI.
 * La clave se lee de una variable de entorno del servidor (GEMINI_API_KEY u
 * OPENAI_API_KEY) y nunca se escribe en el código ni en application.properties.
 * Las demás propiedades tienen valores por defecto y pueden cambiarse en
 * application.properties sin modificar el código.
 */
@Component
public class AptiaDocProperties {

    public static final String GEMINI = "GEMINI";
    public static final String OPENAI = "OPENAI";

    @Value("${aptiadoc.proveedor:GEMINI}")
    private String proveedor;

    @Value("${GEMINI_API_KEY:}")
    private String claveGemini;

    @Value("${OPENAI_API_KEY:}")
    private String claveOpenAi;

    /** URL base; vacía usa la del proveedor. */
    @Value("${aptiadoc.url:}")
    private String url;

    /** Modelo; vacío usa el modelo por defecto del proveedor. */
    @Value("${aptiadoc.modelo:}")
    private String modelo;

    /** Modelos de respaldo, separados por comas, si el principal está saturado; vacío usa los del proveedor. */
    @Value("${aptiadoc.modelo-respaldo:}")
    private String modeloRespaldo;

    /** Esfuerzo de razonamiento del modelo: low, medium o high. */
    @Value("${aptiadoc.razonamiento:low}")
    private String razonamiento;

    @Value("${aptiadoc.tiempo-espera-segundos:25}")
    private int tiempoEsperaSegundos;

    @Value("${aptiadoc.max-tokens-respuesta:1500}")
    private int maxTokensRespuesta;

    /** Mensajes por usuario y por hora cuando la academia no tiene un límite propio. */
    @Value("${aptiadoc.limite-mensajes-hora:30}")
    private int limiteMensajesHora;

    /** Consultas por conexión y por hora en el asistente del portal público. */
    @Value("${aptiadoc.limite-publico-hora:10}")
    private int limitePublicoHora;

    /** Cuota mensual de tokens cuando la academia no tiene plan ni cuota propia. */
    @Value("${aptiadoc.cuota-por-defecto:100000}")
    private int cuotaPorDefecto;

    /** Cuota mensual de tokens del asistente del portal público (toda la plataforma). */
    @Value("${aptiadoc.cuota-publica-mes:300000}")
    private int cuotaPublicaMes;

    public String getProveedor() {
        return OPENAI.equalsIgnoreCase(proveedor) ? OPENAI : GEMINI;
    }

    public boolean esGemini() { return GEMINI.equals(getProveedor()); }

    public String getNombreProveedor() { return esGemini() ? "Google Gemini" : "OpenAI"; }

    /** Variable de entorno de la que se lee la clave del proveedor activo. */
    public String getVariableClave() { return esGemini() ? "GEMINI_API_KEY" : "OPENAI_API_KEY"; }

    public boolean configurado() {
        String c = credencial();
        return c != null && !c.isBlank();
    }

    public String getUrl() {
        if (url != null && !url.isBlank()) return url;
        return esGemini() ? "https://generativelanguage.googleapis.com/v1beta/openai" : "https://api.openai.com/v1";
    }

    public String getModelo() {
        if (modelo != null && !modelo.isBlank()) return modelo;
        return esGemini() ? "gemini-3.8-flash" : "gpt-6-luna";
    }

    public java.util.List<String> getModelosRespaldo() {
        String lista = (modeloRespaldo != null && !modeloRespaldo.isBlank()) ? modeloRespaldo
                : (esGemini() ? "gemini-3.6-flash,gemini-3.5-flash-lite,gemini-2.5-flash" : "");
        return java.util.Arrays.stream(lista.split(",")).map(String::trim).filter(m -> !m.isEmpty()).toList();
    }

    public String getRazonamiento() { return razonamiento; }
    public int getTiempoEsperaSegundos() { return tiempoEsperaSegundos; }
    public int getMaxTokensRespuesta() { return maxTokensRespuesta; }
    public int getLimiteMensajesHora() { return limiteMensajesHora; }
    public int getLimitePublicoHora() { return limitePublicoHora; }
    public int getCuotaPorDefecto() { return cuotaPorDefecto; }
    public int getCuotaPublicaMes() { return cuotaPublicaMes; }

    /** Uso exclusivo de OpenAiCliente; nunca se registra en logs ni se devuelve en respuestas. */
    public String credencial() {
        String c = esGemini() ? claveGemini : claveOpenAi;
        if (c != null && !c.isBlank()) return c;
        return variableDeUsuarioWindows(getVariableClave());
    }

    // ------------------------------------------------------------------
    // Respaldo para Windows: si el proceso se inició antes de guardar la clave,
    // la variable no está en su entorno; se lee de las variables del usuario
    // (HKCU\Environment). El valor se guarda en memoria y se vuelve a consultar
    // como máximo cada 30 segundos mientras no exista.

    private volatile String claveRegistro;
    private volatile long ultimaConsulta;

    private String variableDeUsuarioWindows(String nombre) {
        if (claveRegistro != null) return claveRegistro;
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) return null;
        long ahora = System.currentTimeMillis();
        if (ahora - ultimaConsulta < 30_000) return null;
        ultimaConsulta = ahora;
        try {
            Process p = new ProcessBuilder("reg", "query", "HKCU\\Environment", "/v", nombre)
                    .redirectErrorStream(true).start();
            String salida = new String(p.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            if (!p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS) || p.exitValue() != 0) return null;
            for (String linea : salida.split("\\R")) {
                String l = linea.trim();
                if (l.startsWith(nombre)) {
                    String[] partes = l.split("\\s+", 3);
                    if (partes.length == 3 && !partes[2].isBlank()) {
                        claveRegistro = partes[2].trim();
                        return claveRegistro;
                    }
                }
            }
        } catch (Exception e) {
            // Sin acceso al registro: la IA se informa como no configurada.
        }
        return null;
    }
}
