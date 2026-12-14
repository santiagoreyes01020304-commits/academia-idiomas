package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.config.AptiaDocProperties;
import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.IaConfiguracionAcademia;
import com.academia.academiaidiomas.model.IaConsumo;
import com.academia.academiaidiomas.model.Plan;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.service.OpenAiCliente.IaException;
import com.academia.academiaidiomas.service.OpenAiCliente.MensajeIa;
import com.academia.academiaidiomas.service.OpenAiCliente.RespuestaIa;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Punto de control de AptiaDoc AI. Toda llamada al modelo pasa por aquí:
 * verifica la configuración y la activación en la academia, aplica los límites
 * por hora y la cuota mensual, llama al proveedor de IA y registra el consumo.
 */
@Service
public class AptiaDocUsoService extends ServicioAcademiaBase {

    public static final String PRUEBA_CONEXION = "PRUEBA_CONEXION";
    public static final String ASISTENTE = "ASISTENTE";
    public static final String ASISTENTE_PUBLICO = "ASISTENTE_PUBLICO";
    public static final String EXAMENES = "EXAMENES";
    public static final String CORRECCION = "CORRECCION";
    public static final String HABILIDADES = "HABILIDADES";
    public static final String CANDIDATOS = "CANDIDATOS";
    public static final String VOZ = "VOZ";
    public static final String ANALITICA = "ANALITICA";

    /** Solicitud ya preparada por un servicio funcional. ctx es null en el portal público. */
    public record Solicitud(AcademiaContextService.ContextoAcademia ctx, String funcion, String instrucciones,
                            List<MensajeIa> mensajes, Integer maxTokens, String esfuerzo, String clavePublica) {}

    private final AptiaDocProperties props;
    private final OpenAiCliente cliente;
    private final TransactionTemplate nuevaTransaccion;
    /** Ventana deslizante de una hora por usuario o por conexión. */
    private final Map<String, Deque<Long>> ventanas = new ConcurrentHashMap<>();

    public AptiaDocUsoService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em,
                              AptiaDocProperties props, OpenAiCliente cliente, PlatformTransactionManager tm) {
        super(ctx, auditoria, em);
        this.props = props;
        this.cliente = cliente;
        this.nuevaTransaccion = new TransactionTemplate(tm);
        this.nuevaTransaccion.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    protected String modulo() { return "APTIADOC"; }

    // ------------------------------------------------------------------ ejecución

    public RespuestaIa ejecutar(Solicitud s) {
        Academia academia = s.ctx() == null ? null : s.ctx().academia();
        Usuario usuario = s.ctx() == null ? null : s.ctx().usuario();

        if (!props.configurado()) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "AptiaDoc AI no está configurado en el servidor");
        }
        if (academia != null) {
            IaConfiguracionAcademia conf = configuracion(academia);
            if (!Boolean.TRUE.equals(conf.getHabilitado())) {
                throw error(HttpStatus.FORBIDDEN, "AptiaDoc AI está desactivado en esta academia");
            }
            if (!funcionPermitida(conf, s.funcion())) {
                throw error(HttpStatus.FORBIDDEN, "Esta función de AptiaDoc AI no está habilitada en la academia");
            }
        }

        // Límite por hora: por usuario en el panel, por conexión en el portal público.
        String clave = usuario != null ? "U" + usuario.getIdUsuario() : "P" + Objects.toString(s.clavePublica(), "?");
        int limite = usuario != null ? limiteHora(academia) : props.getLimitePublicoHora();
        if (!registrarEnVentana(clave, limite)) {
            if (usuario != null) auditar(usuario, "IA_LIMITE_HORA", "Límite de " + limite + " mensajes por hora alcanzado");
            throw error(HttpStatus.TOO_MANY_REQUESTS,
                    "Alcanzaste el límite de " + limite + " consultas por hora. Intenta de nuevo más tarde.");
        }

        // Cuota mensual de la academia (o de la plataforma para el portal público).
        long usado = usoMes(academia);
        long cuota = academia != null ? cuotaMes(academia) : props.getCuotaPublicaMes();
        if (usado >= cuota) {
            if (usuario != null) auditar(usuario, "IA_CUOTA_AGOTADA", "Cuota mensual de " + cuota + " tokens agotada");
            throw error(HttpStatus.TOO_MANY_REQUESTS, "La cuota mensual de AptiaDoc AI de la academia está agotada");
        }

        int maxTokens = s.maxTokens() != null ? Math.min(s.maxTokens(), props.getMaxTokensRespuesta())
                : props.getMaxTokensRespuesta();
        String identificador = (academia != null ? "A" + academia.getIdAcademia() : "PUB") + ":" + clave;
        long inicio = System.currentTimeMillis();
        try {
            RespuestaIa r = cliente.generar(s.instrucciones(), s.mensajes(), maxTokens, s.esfuerzo(), identificador);
            registrar(academia, usuario, s.funcion(), r.modelo(), r.tokensEntrada(), r.tokensSalida(), true, null, inicio);
            return r;
        } catch (IaException e) {
            registrar(academia, usuario, s.funcion(), props.getModelo(), 0, 0, false, e.getCodigo(), inicio);
            HttpStatus estado = "LIMITE_PROVEEDOR".equals(e.getCodigo()) ? HttpStatus.TOO_MANY_REQUESTS
                    : HttpStatus.BAD_GATEWAY;
            throw error(estado, e.getMessage());
        }
    }

    private boolean registrarEnVentana(String clave, int limite) {
        long ahora = System.currentTimeMillis();
        Deque<Long> v = ventanas.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (v) {
            while (!v.isEmpty() && ahora - v.peekFirst() > 3_600_000L) v.pollFirst();
            if (v.size() >= limite) return false;
            v.addLast(ahora);
            return true;
        }
    }

    private int mensajesUltimaHora(String clave) {
        Deque<Long> v = ventanas.get(clave);
        if (v == null) return 0;
        long ahora = System.currentTimeMillis();
        synchronized (v) {
            return (int) v.stream().filter(t -> ahora - t <= 3_600_000L).count();
        }
    }

    private void registrar(Academia academia, Usuario usuario, String funcion, String modelo, int entrada,
                           int salida, boolean exito, String codigo, long inicio) {
        nuevaTransaccion.executeWithoutResult(t -> {
            IaConsumo c = new IaConsumo();
            c.setAcademia(academia == null ? null : em.getReference(Academia.class, academia.getIdAcademia()));
            c.setUsuario(usuario == null ? null : em.getReference(Usuario.class, usuario.getIdUsuario()));
            c.setFuncion(funcion);
            c.setModelo(modelo);
            c.setTokensEntrada(entrada);
            c.setTokensSalida(salida);
            c.setExito(exito);
            c.setCodigoError(codigo);
            c.setDuracionMs((int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - inicio));
            em.persist(c);
        });
    }

    // ------------------------------------------------------------------ configuración y cuotas

    private IaConfiguracionAcademia configuracion(Academia academia) {
        List<IaConfiguracionAcademia> l = em.createQuery(
                        "select c from IaConfiguracionAcademia c where c.academia.idAcademia = :a", IaConfiguracionAcademia.class)
                .setParameter("a", academia.getIdAcademia()).getResultList();
        if (!l.isEmpty()) return l.get(0);
        IaConfiguracionAcademia c = new IaConfiguracionAcademia();
        c.setHabilitado(true);
        return c; // valores por defecto; se guarda cuando alguien la modifica
    }

    private IaConfiguracionAcademia configuracionPersistente(Integer idAcademia) {
        List<IaConfiguracionAcademia> l = em.createQuery(
                        "select c from IaConfiguracionAcademia c where c.academia.idAcademia = :a", IaConfiguracionAcademia.class)
                .setParameter("a", idAcademia).getResultList();
        if (!l.isEmpty()) return l.get(0);
        IaConfiguracionAcademia c = new IaConfiguracionAcademia();
        c.setAcademia(em.getReference(Academia.class, idAcademia));
        c.setHabilitado(true);
        em.persist(c);
        return c;
    }

    private static boolean funcionPermitida(IaConfiguracionAcademia conf, String funcion) {
        String f = conf.getFuncionesHabilitadas();
        if (f == null || f.isBlank() || PRUEBA_CONEXION.equals(funcion)) return true;
        return Arrays.stream(f.split(",")).map(String::trim).anyMatch(x -> x.equalsIgnoreCase(funcion));
    }

    private int limiteHora(Academia academia) {
        if (academia == null) return props.getLimitePublicoHora();
        Integer propio = configuracion(academia).getLimiteMensajesHora();
        return propio != null && propio > 0 ? propio : props.getLimiteMensajesHora();
    }

    private long cuotaMes(Academia academia) {
        Integer propia = configuracion(academia).getCuotaTokensMes();
        if (propia != null) return propia;
        List<Plan> planes = em.createQuery("select s.plan from Suscripcion s where s.academia.idAcademia = :a "
                        + "and s.estado <> 'CANCELADA' order by s.fechaRegistro desc", Plan.class)
                .setParameter("a", academia.getIdAcademia()).setMaxResults(1).getResultList();
        if (!planes.isEmpty() && planes.get(0).getCuotaIaTokensMes() != null) return planes.get(0).getCuotaIaTokensMes();
        return props.getCuotaPorDefecto();
    }

    private String origenCuota(Academia academia) {
        if (configuracion(academia).getCuotaTokensMes() != null) return "Asignada por la plataforma";
        List<Plan> planes = em.createQuery("select s.plan from Suscripcion s where s.academia.idAcademia = :a "
                        + "and s.estado <> 'CANCELADA' order by s.fechaRegistro desc", Plan.class)
                .setParameter("a", academia.getIdAcademia()).setMaxResults(1).getResultList();
        if (!planes.isEmpty() && planes.get(0).getCuotaIaTokensMes() != null) return "Plan " + planes.get(0).getNombre();
        return "Valor por defecto";
    }

    private long usoMes(Academia academia) {
        LocalDateTime desde = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        String jpql = academia == null
                ? "select coalesce(sum(c.tokensEntrada + c.tokensSalida), 0) from IaConsumo c where c.academia is null and c.fecha >= :d"
                : "select coalesce(sum(c.tokensEntrada + c.tokensSalida), 0) from IaConsumo c where c.academia.idAcademia = :a and c.fecha >= :d";
        var q = em.createQuery(jpql, Number.class).setParameter("d", desde);
        if (academia != null) q.setParameter("a", academia.getIdAcademia());
        Number n = q.getSingleResult();
        return n == null ? 0 : n.longValue();
    }

    // ------------------------------------------------------------------ consultas para el panel

    /** Estado de la IA para el usuario autenticado (cualquier rol). */
    public Map<String, Object> estado() {
        var ctx = contexto();
        IaConfiguracionAcademia conf = configuracion(ctx.academia());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("configurado", props.configurado());
        r.put("habilitado", Boolean.TRUE.equals(conf.getHabilitado()));
        r.put("disponible", props.configurado() && Boolean.TRUE.equals(conf.getHabilitado()));
        r.put("proveedor", props.getNombreProveedor());
        r.put("variableClave", props.getVariableClave());
        r.put("modelo", props.getModelo());
        r.put("limiteHora", limiteHora(ctx.academia()));
        r.put("mensajesUltimaHora", mensajesUltimaHora("U" + ctx.usuario().getIdUsuario()));
        if (tieneRol(ctx, "ADMIN", "PLATAFORMA")) {
            long uso = usoMes(ctx.academia()), cuota = cuotaMes(ctx.academia());
            r.put("usoMes", uso);
            r.put("cuotaMes", cuota);
            r.put("origenCuota", origenCuota(ctx.academia()));
            r.put("porcentaje", cuota == 0 ? 100 : Math.min(100, Math.round(uso * 100.0 / cuota)));
        }
        return r;
    }

    /** Consumo de la academia del usuario: resumen del mes, por función, historial y últimas llamadas. */
    public Map<String, Object> consumo() {
        var ctx = contextoConRol("ADMIN", "PLATAFORMA");
        Integer a = ctx.academia().getIdAcademia();
        LocalDateTime desde = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        Map<String, Object> r = new LinkedHashMap<>(estado());
        r.put("academia", ctx.academia().getNombreAcademia());

        List<Map<String, Object>> porFuncion = new ArrayList<>();
        for (Object[] f : em.createQuery("select c.funcion, count(c), coalesce(sum(c.tokensEntrada + c.tokensSalida), 0), "
                        + "sum(case when c.exito = false then 1 else 0 end) from IaConsumo c "
                        + "where c.academia.idAcademia = :a and c.fecha >= :d group by c.funcion order by c.funcion", Object[].class)
                .setParameter("a", a).setParameter("d", desde).getResultList()) {
            porFuncion.add(Map.of("funcion", f[0], "llamadas", f[1], "tokens", f[2], "errores", f[3]));
        }
        r.put("porFuncion", porFuncion);

        LocalDateTime seisMeses = LocalDate.now().withDayOfMonth(1).minusMonths(5).atStartOfDay();
        List<Map<String, Object>> historial = new ArrayList<>();
        for (Object[] f : em.createQuery("select extract(year from c.fecha), extract(month from c.fecha), count(c), "
                        + "coalesce(sum(c.tokensEntrada + c.tokensSalida), 0) from IaConsumo c "
                        + "where c.academia.idAcademia = :a and c.fecha >= :d "
                        + "group by extract(year from c.fecha), extract(month from c.fecha) "
                        + "order by extract(year from c.fecha), extract(month from c.fecha)", Object[].class)
                .setParameter("a", a).setParameter("d", seisMeses).getResultList()) {
            historial.add(Map.of("anio", f[0], "mes", f[1], "llamadas", f[2], "tokens", f[3]));
        }
        r.put("historial", historial);

        List<Map<String, Object>> ultimos = new ArrayList<>();
        for (IaConsumo c : em.createQuery("select c from IaConsumo c left join fetch c.usuario "
                        + "where c.academia.idAcademia = :a order by c.fecha desc", IaConsumo.class)
                .setParameter("a", a).setMaxResults(20).getResultList()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("fecha", c.getFecha());
            m.put("funcion", c.getFuncion());
            m.put("usuario", c.getUsuario() == null ? "" : nombreCompleto(c.getUsuario()));
            m.put("tokens", c.getTokensEntrada() + c.getTokensSalida());
            m.put("exito", c.getExito());
            m.put("codigoError", c.getCodigoError());
            m.put("duracionMs", c.getDuracionMs());
            ultimos.add(m);
        }
        r.put("ultimos", ultimos);
        return r;
    }

    /** Vista de la plataforma: consumo y cuota de cada academia en el mes. */
    public Map<String, Object> consumoAcademias() {
        contextoConRol("PLATAFORMA");
        LocalDateTime desde = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        Map<Integer, Number> uso = new HashMap<>();
        for (Object[] f : em.createQuery("select c.academia.idAcademia, coalesce(sum(c.tokensEntrada + c.tokensSalida), 0) "
                        + "from IaConsumo c where c.academia is not null and c.fecha >= :d group by c.academia.idAcademia", Object[].class)
                .setParameter("d", desde).getResultList()) {
            uso.put((Integer) f[0], (Number) f[1]);
        }
        List<Map<String, Object>> filas = new ArrayList<>();
        for (Academia ac : em.createQuery("select a from Academia a order by a.nombreAcademia", Academia.class).getResultList()) {
            IaConfiguracionAcademia conf = configuracion(ac);
            long u = uso.getOrDefault(ac.getIdAcademia(), 0).longValue();
            long cuota = cuotaMes(ac);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idAcademia", ac.getIdAcademia());
            m.put("academia", ac.getNombreAcademia());
            m.put("activa", Boolean.TRUE.equals(ac.getEstado()));
            m.put("habilitado", Boolean.TRUE.equals(conf.getHabilitado()));
            m.put("usoMes", u);
            m.put("cuotaMes", cuota);
            m.put("cuotaPropia", conf.getCuotaTokensMes());
            m.put("origenCuota", origenCuota(ac));
            m.put("limiteHora", conf.getLimiteMensajesHora());
            m.put("porcentaje", cuota == 0 ? 100 : Math.min(100, Math.round(u * 100.0 / cuota)));
            filas.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("configurado", props.configurado());
        r.put("proveedor", props.getNombreProveedor());
        r.put("modelo", props.getModelo());
        r.put("usoPublicoMes", usoMes(null));
        r.put("cuotaPublicaMes", props.getCuotaPublicaMes());
        r.put("academias", filas);
        return r;
    }

    /** La plataforma asigna cuota propia y límite por hora a una academia. */
    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> actualizarAcademia(Integer idAcademia, Map<String, Object> datos) {
        var ctx = contextoConRol("PLATAFORMA");
        if (em.find(Academia.class, idAcademia) == null) throw error(HttpStatus.NOT_FOUND, "La academia no existe");
        IaConfiguracionAcademia c = configuracionPersistente(idAcademia);
        if (datos.containsKey("cuotaTokensMes")) {
            Integer v = entero(datos.get("cuotaTokensMes"));
            if (v != null && v < 0) throw error(HttpStatus.BAD_REQUEST, "La cuota no puede ser negativa");
            c.setCuotaTokensMes(v);
        }
        if (datos.containsKey("limiteMensajesHora")) {
            Integer v = entero(datos.get("limiteMensajesHora"));
            if (v != null && (v < 1 || v > 1000)) throw error(HttpStatus.BAD_REQUEST, "El límite por hora debe estar entre 1 y 1000");
            c.setLimiteMensajesHora(v);
        }
        auditar(ctx.usuario(), "IA_CUOTA_ACTUALIZADA", "Academia " + idAcademia + ": cuota "
                + c.getCuotaTokensMes() + ", límite por hora " + c.getLimiteMensajesHora());
        return Map.of("idAcademia", idAcademia, "cuotaTokensMes", Objects.toString(c.getCuotaTokensMes(), ""),
                "limiteMensajesHora", Objects.toString(c.getLimiteMensajesHora(), ""));
    }

    /** El administrador activa o desactiva la IA en su academia. */
    @org.springframework.transaction.annotation.Transactional
    public Map<String, Object> configurar(Map<String, Object> datos) {
        var ctx = contextoConRol("ADMIN");
        IaConfiguracionAcademia c = configuracionPersistente(ctx.academia().getIdAcademia());
        if (datos.containsKey("habilitado")) c.setHabilitado(Boolean.parseBoolean(String.valueOf(datos.get("habilitado"))));
        auditar(ctx.usuario(), "IA_CONFIGURACION", "AptiaDoc AI " + (c.getHabilitado() ? "activado" : "desactivado"));
        return Map.of("habilitado", c.getHabilitado());
    }

    /** Prueba de extremo a extremo de la conexión con el proveedor de IA. */
    public Map<String, Object> probar() {
        var ctx = contextoConRol("ADMIN", "PLATAFORMA");
        long inicio = System.currentTimeMillis();
        RespuestaIa r = ejecutar(new Solicitud(ctx, PRUEBA_CONEXION,
                "Eres AptiaDoc AI, el asistente de una plataforma de academias de idiomas. "
                        + "Responde en español con una sola frase breve que confirme que la conexión funciona.",
                List.of(new MensajeIa("user", "Prueba de conexión.")), 300, "none", null));
        auditar(ctx.usuario(), "IA_PRUEBA_CONEXION", "Prueba de conexión correcta con " + props.getNombreProveedor() + ", modelo " + r.modelo());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("respuesta", r.texto());
        m.put("proveedor", props.getNombreProveedor());
        m.put("modelo", r.modelo());
        m.put("tokens", r.tokensEntrada() + r.tokensSalida());
        m.put("milisegundos", System.currentTimeMillis() - inicio);
        return m;
    }
}
