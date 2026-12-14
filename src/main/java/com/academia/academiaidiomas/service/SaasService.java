package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.*;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Modelo SaaS: catálogo público de planes, registro guiado de academias
 * (institución, propietario, plan y pago) y gestión de la suscripción.
 * <p>
 * El pago es una simulación con período de prueba de 14 días: la plataforma
 * nunca recibe ni almacena números de tarjeta; solo el método elegido y una
 * referencia generada. La integración con una pasarela real queda como trabajo futuro.
 */
@Service
@Transactional
public class SaasService extends ServicioAcademiaBase {

    private static final int DIAS_PRUEBA = 14;
    private static final int MAX_REGISTROS_POR_HORA = 5;
    private static final Set<String> METODOS = Set.of("TARJETA", "TRANSFERENCIA", "PAYPAL");
    private static final Pattern CORREO = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final SecureRandom ALEATORIO = new SecureRandom();

    /** Control simple de abuso: registros por dirección IP en la última hora. */
    private final Map<String, Deque<Long>> registrosPorIp = new ConcurrentHashMap<>();

    private final PasswordEncoder passwordEncoder;

    public SaasService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em,
                       PasswordEncoder passwordEncoder) {
        super(ctx, auditoria, em);
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    protected String modulo() {
        return "SUSCRIPCION";
    }

    // =====================================================
    // Público
    // =====================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> planes() {
        return em.createQuery("select p from Plan p where p.activo = true order by p.orden", Plan.class)
                .getResultList().stream().map(this::aMapa).toList();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> registrarAcademia(Map<String, Object> datos) {
        controlarFrecuencia();

        Map<String, Object> inst = datos.get("institucion") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        Map<String, Object> prop = datos.get("propietario") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        Map<String, Object> pago = datos.get("pago") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();

        // Paso 1. Institución
        String nombreAcademia = requerido(inst.get("nombreAcademia"), "Nombre de la academia", 120);
        String correoAcademia = correo(inst.get("correo"), "Correo institucional");
        String pais = requerido(inst.get("pais"), "País", 60);
        String ciudad = texto(inst.get("ciudad"));
        String telefono = texto(inst.get("telefono"));
        String rnc = texto(inst.get("rnc"));
        Long mismoNombre = em.createQuery("select count(a) from Academia a where lower(a.nombreAcademia) = :n", Long.class)
                .setParameter("n", nombreAcademia.toLowerCase()).getSingleResult();
        if (mismoNombre > 0) throw error(HttpStatus.CONFLICT, "Ya existe una academia registrada con ese nombre");

        // Paso 2. Propietario
        String nombre = requerido(prop.get("nombre"), "Nombre", 60);
        String apellido = requerido(prop.get("apellido"), "Apellido", 60);
        String correo = correo(prop.get("correo"), "Correo de acceso");
        String clave = Objects.toString(prop.get("clave"), "");
        validarClave(clave, correo);
        Long correoUsado = em.createQuery("select count(u) from Usuario u where lower(u.correo) = :c", Long.class)
                .setParameter("c", correo).getSingleResult();
        if (correoUsado > 0) throw error(HttpStatus.CONFLICT, "El correo de acceso ya está registrado");

        // Paso 3. Plan
        Integer idPlan = entero(datos.get("idPlan"));
        Plan plan = idPlan == null ? null : em.find(Plan.class, idPlan);
        if (plan == null || !Boolean.TRUE.equals(plan.getActivo())) throw error(HttpStatus.BAD_REQUEST, "Selecciona un plan válido");

        // Paso 4. Pago y activación
        String metodo = Optional.ofNullable(texto(pago.get("metodo"))).orElse("").toUpperCase();
        if (!METODOS.contains(metodo)) throw error(HttpStatus.BAD_REQUEST, "Selecciona un método de pago");
        if (!Boolean.TRUE.equals(datos.get("aceptaTerminos"))) {
            throw error(HttpStatus.BAD_REQUEST, "Debes aceptar los términos del servicio");
        }

        Rol rolAdmin = em.createQuery("select r from Rol r where upper(r.nombre) = 'ADMIN'", Rol.class)
                .getResultStream().findFirst()
                .orElseThrow(() -> error(HttpStatus.INTERNAL_SERVER_ERROR, "No existe el rol ADMIN"));

        Academia academia = new Academia();
        academia.setNombreAcademia(nombreAcademia);
        academia.setCorreo(correoAcademia);
        academia.setTelefono(telefono);
        academia.setRnc(rnc);
        academia.setDireccion(ciudad == null ? pais : ciudad + ", " + pais);
        academia.setEstado(true);
        academia.setFechaRegistro(LocalDateTime.now());
        em.persist(academia);

        Usuario propietario = new Usuario();
        propietario.setNombre(nombre);
        propietario.setApellido(apellido);
        propietario.setCorreo(correo);
        propietario.setClave(passwordEncoder.encode(clave));
        propietario.setEstado(true);
        propietario.setFechaRegistro(LocalDateTime.now());
        propietario.setRol(rolAdmin);
        propietario.setAcademia(academia);
        em.persist(propietario);

        UsuarioRol asignacion = new UsuarioRol();
        asignacion.setUsuario(propietario);
        asignacion.setRol(rolAdmin);
        asignacion.setAcademia(academia);
        em.persist(asignacion);

        Suscripcion s = new Suscripcion();
        s.setAcademia(academia);
        s.setPlan(plan);
        s.setEstado("PRUEBA");
        s.setFechaInicio(LocalDate.now());
        s.setFechaFin(LocalDate.now().plusDays(DIAS_PRUEBA));
        s.setMetodoPago(metodo);
        s.setReferencia(referencia());
        em.persist(s);

        auditoriaService.registrar(propietario, "REGISTRO", modulo(),
                "Academia «" + nombreAcademia + "» registrada con el plan " + plan.getNombre() + " (prueba de " + DIAS_PRUEBA + " días)", ip());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idAcademia", academia.getIdAcademia());
        r.put("academia", nombreAcademia);
        r.put("propietario", nombre + " " + apellido);
        r.put("correo", correo);
        r.put("plan", plan.getNombre());
        r.put("estado", s.getEstado());
        r.put("fechaFin", s.getFechaFin());
        r.put("referencia", s.getReferencia());
        return r;
    }

    // =====================================================
    // Suscripción de la academia (administrador)
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> miSuscripcion() {
        var ctx = contextoConRol("ADMIN");
        Integer a = ctx.academia().getIdAcademia();
        Suscripcion s = actual(a);

        Map<String, Object> uso = new LinkedHashMap<>();
        uso.put("estudiantes", em.createQuery("select count(e) from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a", Long.class)
                .setParameter("a", a).getSingleResult());
        uso.put("profesores", em.createQuery("select count(p) from Profesor p where p.academia.idAcademia = :a", Long.class)
                .setParameter("a", a).getSingleResult());
        uso.put("cursos", em.createQuery("select count(c) from Curso c where c.academia.idAcademia = :a", Long.class)
                .setParameter("a", a).getSingleResult());

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("academia", ctx.academia().getNombreAcademia());
        r.put("suscripcion", s == null ? null : suscripcionMapa(s));
        r.put("uso", uso);
        r.put("planes", planes());
        r.put("historial", em.createQuery("select s from Suscripcion s where s.academia.idAcademia = :a order by s.fechaRegistro desc", Suscripcion.class)
                .setParameter("a", a).setMaxResults(12).getResultList().stream().map(this::suscripcionMapa).toList());
        return r;
    }

    public Map<String, Object> cambiarPlan(Map<String, Object> datos) {
        var ctx = contextoConRol("ADMIN");
        Integer a = ctx.academia().getIdAcademia();
        Plan plan = Optional.ofNullable(entero(datos.get("idPlan"))).map(id -> em.find(Plan.class, id))
                .filter(p -> Boolean.TRUE.equals(p.getActivo()))
                .orElseThrow(() -> error(HttpStatus.BAD_REQUEST, "Selecciona un plan válido"));
        String metodo = Optional.ofNullable(texto(datos.get("metodoPago"))).orElse("").toUpperCase();
        if (!METODOS.contains(metodo)) throw error(HttpStatus.BAD_REQUEST, "Selecciona un método de pago");

        long estudiantes = em.createQuery("select count(e) from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a", Long.class)
                .setParameter("a", a).getSingleResult();
        long cursos = em.createQuery("select count(c) from Curso c where c.academia.idAcademia = :a", Long.class).setParameter("a", a).getSingleResult();
        if (plan.getMaxEstudiantes() != null && estudiantes > plan.getMaxEstudiantes()) {
            throw error(HttpStatus.CONFLICT, "El plan " + plan.getNombre() + " admite " + plan.getMaxEstudiantes() + " estudiantes y la academia tiene " + estudiantes);
        }
        if (plan.getMaxCursos() != null && cursos > plan.getMaxCursos()) {
            throw error(HttpStatus.CONFLICT, "El plan " + plan.getNombre() + " admite " + plan.getMaxCursos() + " cursos y la academia tiene " + cursos);
        }

        Suscripcion anterior = actual(a);
        if (anterior != null && !"CANCELADA".equals(anterior.getEstado())) anterior.setEstado("CANCELADA");

        Suscripcion s = new Suscripcion();
        s.setAcademia(ctx.academia());
        s.setPlan(plan);
        s.setEstado("ACTIVA");
        s.setFechaInicio(LocalDate.now());
        s.setFechaFin(LocalDate.now().plusMonths(1));
        s.setMetodoPago(metodo);
        s.setReferencia(referencia());
        em.persist(s);

        auditar(ctx.usuario(), "ACTUALIZAR", "Suscripción cambiada al plan " + plan.getNombre() + " (" + metodo + ", ref. " + s.getReferencia() + ")");
        return suscripcionMapa(s);
    }

    // =====================================================
    // Apoyo
    // =====================================================

    private Suscripcion actual(Integer idAcademia) {
        return em.createQuery("select s from Suscripcion s where s.academia.idAcademia = :a and s.estado <> 'CANCELADA' "
                        + "order by s.fechaRegistro desc", Suscripcion.class)
                .setParameter("a", idAcademia).setMaxResults(1).getResultStream().findFirst().orElse(null);
    }

    private Map<String, Object> suscripcionMapa(Suscripcion s) {
        Map<String, Object> m = new LinkedHashMap<>();
        String estado = s.getEstado();
        if (!"CANCELADA".equals(estado) && s.getFechaFin().isBefore(LocalDate.now())) estado = "VENCIDA";
        m.put("idSuscripcion", s.getIdSuscripcion());
        m.put("plan", aMapa(s.getPlan()));
        m.put("estado", estado);
        m.put("fechaInicio", s.getFechaInicio());
        m.put("fechaFin", s.getFechaFin());
        m.put("diasRestantes", Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), s.getFechaFin())));
        m.put("metodoPago", s.getMetodoPago());
        m.put("referencia", s.getReferencia());
        m.put("fechaRegistro", s.getFechaRegistro());
        return m;
    }

    private Map<String, Object> aMapa(Plan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("idPlan", p.getIdPlan());
        m.put("codigo", p.getCodigo());
        m.put("nombre", p.getNombre());
        m.put("descripcion", p.getDescripcion());
        m.put("precioMensual", p.getPrecioMensual());
        m.put("maxEstudiantes", p.getMaxEstudiantes());
        m.put("maxProfesores", p.getMaxProfesores());
        m.put("maxCursos", p.getMaxCursos());
        m.put("destacado", p.getDestacado());
        m.put("caracteristicas", p.getCaracteristicas() == null ? List.of() : List.of(p.getCaracteristicas().split("\\|")));
        return m;
    }

    private static String correo(Object valor, String campo) {
        String c = requerido(valor, campo, 120).toLowerCase();
        if (!CORREO.matcher(c).matches()) throw error(HttpStatus.BAD_REQUEST, "El " + campo.toLowerCase() + " no es válido");
        return c;
    }

    /** Política mínima: 8 caracteres, letras y números, distinta del correo. */
    private static void validarClave(String clave, String correo) {
        if (clave.length() < 8 || clave.length() > 64) throw error(HttpStatus.BAD_REQUEST, "La contraseña debe tener entre 8 y 64 caracteres");
        if (!clave.matches(".*[A-Za-z].*") || !clave.matches(".*\\d.*")) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña debe combinar letras y números");
        }
        if (clave.equalsIgnoreCase(correo) || clave.toLowerCase().contains(correo.split("@")[0])) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña no debe contener el correo");
        }
    }

    private void controlarFrecuencia() {
        String ip = Optional.ofNullable(ip()).orElse("desconocida");
        long ahora = System.currentTimeMillis();
        Deque<Long> marcas = registrosPorIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
        synchronized (marcas) {
            while (!marcas.isEmpty() && ahora - marcas.peekFirst() > 3_600_000L) marcas.pollFirst();
            if (marcas.size() >= MAX_REGISTROS_POR_HORA) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Demasiados registros desde esta conexión. Intenta más tarde.");
            }
            marcas.addLast(ahora);
        }
    }

    private static String ip() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpServletRequest request = atributos.getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }

    private static String referencia() {
        StringBuilder sb = new StringBuilder("SUB-").append(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)).append('-');
        String letras = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int i = 0; i < 6; i++) sb.append(letras.charAt(ALEATORIO.nextInt(letras.length())));
        return sb.toString();
    }
}
