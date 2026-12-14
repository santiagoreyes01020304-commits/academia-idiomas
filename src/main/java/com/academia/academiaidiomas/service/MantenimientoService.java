package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.ConceptoPago;
import com.academia.academiaidiomas.model.MetodoPago;
import com.academia.academiaidiomas.model.PeriodoAcademico;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.AcademiaRepository;
import com.academia.academiaidiomas.repository.ConceptoPagoRepository;
import com.academia.academiaidiomas.repository.MetodoPagoRepository;
import com.academia.academiaidiomas.repository.PeriodoAcademicoRepository;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Mantenimiento de la academia: datos institucionales, períodos académicos,
 * conceptos de cobro, métodos de pago, diagnóstico y respaldo.
 * Todas las operaciones se limitan a la academia del usuario autenticado
 * y los cambios quedan registrados en la auditoría.
 */
@Service
@Transactional
public class MantenimientoService {

    private static final String MODULO = "MANTENIMIENTO";
    private static final Set<String> ESTADOS_PERIODO = Set.of("PLANIFICADO", "ACTIVO", "CERRADO");
    private static final Set<String> TIPOS_CONCEPTO = Set.of("INSCRIPCION", "MENSUALIDAD", "MATERIAL", "EXAMEN", "OTRO");
    private static final List<String[]> METODOS_PREDETERMINADOS = List.of(
            new String[]{"EFECTIVO", "Pago en efectivo en la academia"},
            new String[]{"TRANSFERENCIA", "Transferencia o depósito bancario"},
            new String[]{"TARJETA", "Tarjeta de crédito o débito"}
    );

    private final AcademiaContextService academiaContextService;
    private final AcademiaRepository academiaRepository;
    private final PeriodoAcademicoRepository periodoRepository;
    private final ConceptoPagoRepository conceptoRepository;
    private final MetodoPagoRepository metodoRepository;
    private final AuditoriaService auditoriaService;
    private final EntityManager entityManager;

    public MantenimientoService(
            AcademiaContextService academiaContextService,
            AcademiaRepository academiaRepository,
            PeriodoAcademicoRepository periodoRepository,
            ConceptoPagoRepository conceptoRepository,
            MetodoPagoRepository metodoRepository,
            AuditoriaService auditoriaService,
            EntityManager entityManager) {

        this.academiaContextService = academiaContextService;
        this.academiaRepository = academiaRepository;
        this.periodoRepository = periodoRepository;
        this.conceptoRepository = conceptoRepository;
        this.metodoRepository = metodoRepository;
        this.auditoriaService = auditoriaService;
        this.entityManager = entityManager;
    }

    // =====================================================
    // Datos de la academia
    // =====================================================

    @Transactional(readOnly = true)
    public Academia obtenerAcademia() {
        return contexto().academia();
    }

    public Academia actualizarAcademia(Academia datos) {

        AcademiaContextService.ContextoAcademia ctx = contexto();
        Academia academia = academiaRepository.findById(ctx.academia().getIdAcademia())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Academia no encontrada"));

        String nombre = texto(datos.getNombreAcademia());
        String correo = texto(datos.getCorreo());

        if (nombre == null) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre de la academia es obligatorio");
        }
        if (correo == null || !correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw error(HttpStatus.BAD_REQUEST, "El correo institucional no es válido");
        }

        String logo = texto(datos.getLogoUrl());
        if (logo != null && !logo.startsWith("https://")) {
            throw error(HttpStatus.BAD_REQUEST, "El enlace del logo debe comenzar con https://");
        }

        academia.setNombreAcademia(nombre);
        academia.setCorreo(correo);
        academia.setRnc(texto(datos.getRnc()));
        academia.setTelefono(texto(datos.getTelefono()));
        academia.setDireccion(texto(datos.getDireccion()));
        academia.setLogoUrl(logo);

        Academia guardada = academiaRepository.save(academia);
        auditar(ctx.usuario(), "ACTUALIZAR", "Datos de la academia actualizados");
        return guardada;
    }

    // =====================================================
    // Períodos académicos
    // =====================================================

    @Transactional(readOnly = true)
    public List<PeriodoAcademico> listarPeriodos() {
        return periodoRepository.findByAcademia_IdAcademiaOrderByFechaInicioDesc(idAcademia());
    }

    public PeriodoAcademico guardarPeriodo(Integer id, PeriodoAcademico datos) {

        AcademiaContextService.ContextoAcademia ctx = contexto();
        Integer idAcademia = ctx.academia().getIdAcademia();

        PeriodoAcademico periodo = id == null
                ? new PeriodoAcademico()
                : periodoRepository.findByIdPeriodoAndAcademia_IdAcademia(id, idAcademia)
                    .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Período no encontrado"));

        String nombre = texto(datos.getNombre());
        if (nombre == null) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre del período es obligatorio");
        }
        if (datos.getFechaInicio() == null || datos.getFechaFin() == null) {
            throw error(HttpStatus.BAD_REQUEST, "Las fechas de inicio y fin son obligatorias");
        }
        if (!datos.getFechaFin().isAfter(datos.getFechaInicio())) {
            throw error(HttpStatus.BAD_REQUEST, "La fecha de fin debe ser posterior a la de inicio");
        }

        String estado = datos.getEstado() == null ? "PLANIFICADO" : datos.getEstado().trim().toUpperCase();
        if (!ESTADOS_PERIODO.contains(estado)) {
            throw error(HttpStatus.BAD_REQUEST, "Estado no válido. Use PLANIFICADO, ACTIVO o CERRADO");
        }

        boolean nombreCambia = id == null || !nombre.equalsIgnoreCase(periodo.getNombre());
        if (nombreCambia && periodoRepository.existsByAcademia_IdAcademiaAndNombreIgnoreCase(idAcademia, nombre)) {
            throw error(HttpStatus.CONFLICT, "Ya existe un período con ese nombre");
        }

        if ("ACTIVO".equals(estado)) {
            boolean otroActivo = periodoRepository
                    .findByAcademia_IdAcademiaAndEstado(idAcademia, "ACTIVO")
                    .stream()
                    .anyMatch(p -> !p.getIdPeriodo().equals(periodo.getIdPeriodo()));
            if (otroActivo) {
                throw error(HttpStatus.CONFLICT, "Ya hay un período activo. Ciérrelo antes de activar otro");
            }
        }

        periodo.setAcademia(ctx.academia());
        periodo.setNombre(nombre);
        periodo.setFechaInicio(datos.getFechaInicio());
        periodo.setFechaFin(datos.getFechaFin());
        periodo.setEstado(estado);
        periodo.setDescripcion(texto(datos.getDescripcion()));

        PeriodoAcademico guardado = periodoRepository.save(periodo);
        auditar(ctx.usuario(), id == null ? "CREAR" : "ACTUALIZAR", "Período académico: " + nombre + " (" + estado + ")");
        return guardado;
    }

    public void eliminarPeriodo(Integer id) {
        AcademiaContextService.ContextoAcademia ctx = contexto();
        PeriodoAcademico periodo = periodoRepository
                .findByIdPeriodoAndAcademia_IdAcademia(id, ctx.academia().getIdAcademia())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Período no encontrado"));
        if ("ACTIVO".equals(periodo.getEstado())) {
            throw error(HttpStatus.CONFLICT, "No se puede eliminar el período activo");
        }
        periodoRepository.delete(periodo);
        auditar(ctx.usuario(), "ELIMINAR", "Período académico eliminado: " + periodo.getNombre());
    }

    // =====================================================
    // Conceptos de cobro
    // =====================================================

    @Transactional(readOnly = true)
    public List<ConceptoPago> listarConceptos() {
        return conceptoRepository.findByAcademia_IdAcademiaOrderByNombreAsc(idAcademia());
    }

    public ConceptoPago guardarConcepto(Integer id, ConceptoPago datos) {

        AcademiaContextService.ContextoAcademia ctx = contexto();
        Integer idAcademia = ctx.academia().getIdAcademia();

        ConceptoPago concepto = id == null
                ? new ConceptoPago()
                : conceptoRepository.findByIdConceptoAndAcademia_IdAcademia(id, idAcademia)
                    .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Concepto no encontrado"));

        String nombre = texto(datos.getNombre());
        if (nombre == null) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre del concepto es obligatorio");
        }
        String tipo = datos.getTipo() == null ? "OTRO" : datos.getTipo().trim().toUpperCase();
        if (!TIPOS_CONCEPTO.contains(tipo)) {
            throw error(HttpStatus.BAD_REQUEST, "Tipo no válido. Use INSCRIPCION, MENSUALIDAD, MATERIAL, EXAMEN u OTRO");
        }
        if (datos.getMonto() == null || datos.getMonto().compareTo(BigDecimal.ZERO) < 0) {
            throw error(HttpStatus.BAD_REQUEST, "El monto debe ser mayor o igual que cero");
        }

        conceptoRepository.findByAcademia_IdAcademiaAndNombreIgnoreCase(idAcademia, nombre)
                .filter(otro -> !otro.getIdConcepto().equals(concepto.getIdConcepto()))
                .ifPresent(otro -> { throw error(HttpStatus.CONFLICT, "Ya existe un concepto con ese nombre"); });

        concepto.setAcademia(ctx.academia());
        concepto.setNombre(nombre);
        concepto.setTipo(tipo);
        concepto.setMonto(datos.getMonto());
        concepto.setDescripcion(texto(datos.getDescripcion()));
        concepto.setActivo(datos.getActivo() == null || datos.getActivo());

        ConceptoPago guardado = conceptoRepository.save(concepto);
        auditar(ctx.usuario(), id == null ? "CREAR" : "ACTUALIZAR", "Concepto de cobro: " + nombre + " RD$ " + datos.getMonto());
        return guardado;
    }

    public void eliminarConcepto(Integer id) {
        AcademiaContextService.ContextoAcademia ctx = contexto();
        ConceptoPago concepto = conceptoRepository
                .findByIdConceptoAndAcademia_IdAcademia(id, ctx.academia().getIdAcademia())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Concepto no encontrado"));
        conceptoRepository.delete(concepto);
        auditar(ctx.usuario(), "ELIMINAR", "Concepto de cobro eliminado: " + concepto.getNombre());
    }

    // =====================================================
    // Métodos de pago
    // =====================================================

    @Transactional(readOnly = true)
    public List<MetodoPago> listarMetodos(boolean soloActivos) {
        Integer idAcademia = idAcademia();
        return soloActivos
                ? metodoRepository.findByAcademia_IdAcademiaAndActivoTrueOrderByNombreAsc(idAcademia)
                : metodoRepository.findByAcademia_IdAcademiaOrderByNombreAsc(idAcademia);
    }

    public MetodoPago guardarMetodo(Integer id, MetodoPago datos) {

        AcademiaContextService.ContextoAcademia ctx = contexto();
        Integer idAcademia = ctx.academia().getIdAcademia();

        MetodoPago metodo = id == null
                ? new MetodoPago()
                : metodoRepository.findByIdMetodoPagoAndAcademia_IdAcademia(id, idAcademia)
                    .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Método de pago no encontrado"));

        String nombre = texto(datos.getNombre());
        if (nombre == null) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre del método de pago es obligatorio");
        }
        nombre = nombre.toUpperCase().replaceAll("\\s+", "_");
        if (nombre.length() > 30) {
            throw error(HttpStatus.BAD_REQUEST, "El nombre admite como máximo 30 caracteres");
        }

        final String nombreFinal = nombre;
        metodoRepository.findByAcademia_IdAcademiaAndNombreIgnoreCase(idAcademia, nombreFinal)
                .filter(otro -> !otro.getIdMetodoPago().equals(metodo.getIdMetodoPago()))
                .ifPresent(otro -> { throw error(HttpStatus.CONFLICT, "Ese método de pago ya existe"); });

        metodo.setAcademia(ctx.academia());
        metodo.setNombre(nombreFinal);
        metodo.setDescripcion(texto(datos.getDescripcion()));
        metodo.setActivo(datos.getActivo() == null || datos.getActivo());

        MetodoPago guardado = metodoRepository.save(metodo);
        auditar(ctx.usuario(), id == null ? "CREAR" : "ACTUALIZAR", "Método de pago: " + nombreFinal);
        return guardado;
    }

    public List<MetodoPago> agregarMetodosPredeterminados() {
        AcademiaContextService.ContextoAcademia ctx = contexto();
        Integer idAcademia = ctx.academia().getIdAcademia();
        int agregados = 0;

        for (String[] m : METODOS_PREDETERMINADOS) {
            if (metodoRepository.findByAcademia_IdAcademiaAndNombreIgnoreCase(idAcademia, m[0]).isEmpty()) {
                MetodoPago metodo = new MetodoPago();
                metodo.setAcademia(ctx.academia());
                metodo.setNombre(m[0]);
                metodo.setDescripcion(m[1]);
                metodo.setActivo(true);
                metodoRepository.save(metodo);
                agregados++;
            }
        }

        if (agregados > 0) {
            auditar(ctx.usuario(), "CREAR", agregados + " métodos de pago predeterminados agregados");
        }
        return metodoRepository.findByAcademia_IdAcademiaOrderByNombreAsc(idAcademia);
    }

    public void eliminarMetodo(Integer id) {
        AcademiaContextService.ContextoAcademia ctx = contexto();
        MetodoPago metodo = metodoRepository
                .findByIdMetodoPagoAndAcademia_IdAcademia(id, ctx.academia().getIdAcademia())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Método de pago no encontrado"));
        metodoRepository.delete(metodo);
        auditar(ctx.usuario(), "ELIMINAR", "Método de pago eliminado: " + metodo.getNombre());
    }

    // =====================================================
    // Diagnóstico
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> diagnostico() {

        Integer a = idAcademia();
        List<Map<String, Object>> revisiones = new ArrayList<>();

        long usuarios = contar("select count(u) from Usuario u where u.academia.idAcademia = :a", a);
        long inactivos = contar("select count(u) from Usuario u where u.academia.idAcademia = :a and (u.estado = false or u.estado is null)", a);
        long sinCifrar = contar("select count(u) from Usuario u where u.academia.idAcademia = :a and (u.clave is null or u.clave not like '$2_$%' or length(u.clave) <> 60)", a);
        long estudiantes = contar("select count(e) from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a", a);
        long sinInscripcion = contar("select count(e) from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a and not exists (select m from Matricula m where m.estudiante = e)", a);
        long cursos = contar("select count(c) from Curso c where c.academia.idAcademia = :a", a);
        long sinProfesor = contar("select count(c) from Curso c where c.academia.idAcademia = :a and c.profesor is null", a);
        long sinAula = contar("select count(c) from Curso c where c.academia.idAcademia = :a and not exists (select av from AulaVirtual av where av.curso = c)", a);
        long pendientes = contar("select count(p) from Pago p, Usuario u where p.estudiante.idUsuario = u.idUsuario and u.academia.idAcademia = :a and p.estado = 'PENDIENTE'", a);
        long vencidos = contar("select count(p) from Pago p, Usuario u where p.estudiante.idUsuario = u.idUsuario and u.academia.idAcademia = :a and p.estado = 'VENCIDO'", a);
        long periodosActivos = periodoRepository.findByAcademia_IdAcademiaAndEstado(a, "ACTIVO").size();
        long metodos = metodoRepository.findByAcademia_IdAcademiaAndActivoTrueOrderByNombreAsc(a).size();
        long conceptos = conceptoRepository.findByAcademia_IdAcademiaOrderByNombreAsc(a).size();

        revisiones.add(revision("seguridad", "Contraseñas sin cifrar", sinCifrar, sinCifrar > 0 ? "critico" : "ok",
                "Restablezca la contraseña de esas cuentas desde la aplicación para guardarlas con BCrypt.", "/usuarios"));
        revisiones.add(revision("periodo", "Período académico activo", periodosActivos, periodosActivos == 1 ? "ok" : "advertencia",
                "Defina y active el período académico en curso.", null));
        revisiones.add(revision("metodos", "Métodos de pago activos", metodos, metodos > 0 ? "ok" : "advertencia",
                "Agregue al menos un método de pago aceptado.", null));
        revisiones.add(revision("conceptos", "Conceptos de cobro definidos", conceptos, conceptos > 0 ? "ok" : "advertencia",
                "Registre las tarifas de inscripción y mensualidad.", null));
        revisiones.add(revision("cursosProfesor", "Cursos sin profesor asignado", sinProfesor, sinProfesor > 0 ? "advertencia" : "ok",
                "Asigne un profesor a cada curso.", "/cursos"));
        revisiones.add(revision("cursosAula", "Cursos sin aula virtual", sinAula, sinAula > 0 ? "advertencia" : "ok",
                "Cree el aula virtual de cada curso.", "/aulas"));
        revisiones.add(revision("estudiantes", "Estudiantes sin inscripción", sinInscripcion, sinInscripcion > 0 ? "advertencia" : "ok",
                "Inscriba a los estudiantes en sus cursos.", "/inscripciones"));
        revisiones.add(revision("pagosVencidos", "Pagos vencidos", vencidos, vencidos > 0 ? "advertencia" : "ok",
                "Dé seguimiento a los cobros vencidos.", "/pagos"));
        revisiones.add(revision("usuariosInactivos", "Usuarios inactivos", inactivos, "info",
                "Revise si las cuentas inactivas deben conservarse.", "/usuarios"));

        long criticos = revisiones.stream().filter(r -> "critico".equals(r.get("nivel"))).count();
        long advertencias = revisiones.stream().filter(r -> "advertencia".equals(r.get("nivel"))).count();
        long correctas = revisiones.stream().filter(r -> "ok".equals(r.get("nivel"))).count();
        long evaluadas = revisiones.stream().filter(r -> !"info".equals(r.get("nivel"))).count();

        Map<String, Object> conteos = new LinkedHashMap<>();
        conteos.put("usuarios", usuarios);
        conteos.put("estudiantes", estudiantes);
        conteos.put("cursos", cursos);
        conteos.put("pagosPendientes", pendientes);

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("generadoEn", LocalDateTime.now());
        respuesta.put("puntuacion", evaluadas == 0 ? 100 : Math.round(correctas * 100.0 / evaluadas));
        respuesta.put("criticos", criticos);
        respuesta.put("advertencias", advertencias);
        respuesta.put("conteos", conteos);
        respuesta.put("revisiones", revisiones);
        return respuesta;
    }

    // Marca como VENCIDO cada pago PENDIENTE registrado hace más de "dias" días.
    public Map<String, Object> marcarPagosVencidos(int dias) {

        if (dias < 1 || dias > 365) {
            throw error(HttpStatus.BAD_REQUEST, "Los días deben estar entre 1 y 365");
        }

        AcademiaContextService.ContextoAcademia ctx = contexto();
        LocalDate limite = LocalDate.now().minusDays(dias);

        int actualizados = entityManager.createQuery(
                        "update Pago p set p.estado = 'VENCIDO' where p.estado = 'PENDIENTE' and p.fechaPago < :limite "
                                + "and p.estudiante.idEstudiante in (select e.idEstudiante from Estudiante e, Usuario u "
                                + "where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a)")
                .setParameter("limite", limite.atStartOfDay())
                .setParameter("a", ctx.academia().getIdAcademia())
                .executeUpdate();

        auditar(ctx.usuario(), "ACTUALIZAR", actualizados + " pagos pendientes marcados como vencidos (más de " + dias + " días)");
        return Map.of("actualizados", actualizados, "dias", dias);
    }

    // =====================================================
    // Respaldo lógico de la academia (JSON)
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> respaldo() {

        AcademiaContextService.ContextoAcademia ctx = contexto();
        Integer a = ctx.academia().getIdAcademia();
        Academia academia = ctx.academia();

        Map<String, Object> datosAcademia = new LinkedHashMap<>();
        datosAcademia.put("idAcademia", academia.getIdAcademia());
        datosAcademia.put("nombre", academia.getNombreAcademia());
        datosAcademia.put("rnc", academia.getRnc());
        datosAcademia.put("correo", academia.getCorreo());
        datosAcademia.put("telefono", academia.getTelefono());
        datosAcademia.put("direccion", academia.getDireccion());

        Map<String, Object> respaldo = new LinkedHashMap<>();
        respaldo.put("generadoEn", LocalDateTime.now());
        respaldo.put("generadoPor", ctx.usuario().getCorreo());
        respaldo.put("academia", datosAcademia);
        respaldo.put("usuarios", lista("select new map(u.idUsuario as id, u.nombre as nombre, u.apellido as apellido, u.correo as correo, u.estado as estado, r.nombre as rol) from Usuario u left join u.rol r where u.academia.idAcademia = :a order by u.idUsuario", a));
        respaldo.put("estudiantes", lista("select new map(e.idEstudiante as id, e.idUsuario as idUsuario, e.telefono as telefono, e.direccion as direccion, e.fechaNacimiento as fechaNacimiento) from Estudiante e, Usuario u where e.idUsuario = u.idUsuario and u.academia.idAcademia = :a order by e.idEstudiante", a));
        respaldo.put("cursos", lista("select new map(c.idCurso as id, c.nombreCurso as nombre, c.fechaInicio as fechaInicio, c.fechaFin as fechaFin) from Curso c where c.academia.idAcademia = :a order by c.idCurso", a));
        respaldo.put("inscripciones", lista("select new map(m.idMatricula as id, m.estudiante.idEstudiante as idEstudiante, m.curso.idCurso as idCurso, m.fechaMatricula as fecha, m.estado as estado) from Matricula m where m.curso.academia.idAcademia = :a order by m.idMatricula", a));
        respaldo.put("pagos", lista("select new map(p.idPago as id, p.estudiante.idEstudiante as idEstudiante, p.monto as monto, p.fechaPago as fecha, p.metodoPago as metodo, p.concepto as concepto, p.estado as estado) from Pago p, Usuario u where p.estudiante.idUsuario = u.idUsuario and u.academia.idAcademia = :a order by p.idPago", a));
        respaldo.put("periodos", listarPeriodos());
        respaldo.put("conceptosPago", listarConceptos());
        respaldo.put("metodosPago", listarMetodos(false));

        auditar(ctx.usuario(), "EXPORTAR", "Respaldo de datos de la academia generado");
        return respaldo;
    }

    // =====================================================
    // Utilidades
    // =====================================================

    private AcademiaContextService.ContextoAcademia contexto() {
        AcademiaContextService.ContextoAcademia ctx = academiaContextService.obtenerContextoActual();
        if (!ctx.roles().contains("ADMIN")) {
            throw error(HttpStatus.FORBIDDEN, "Solo el administrador puede usar el mantenimiento");
        }
        return ctx;
    }

    private Integer idAcademia() {
        return contexto().academia().getIdAcademia();
    }

    private long contar(String jpql, Integer idAcademia) {
        return entityManager.createQuery(jpql, Long.class)
                .setParameter("a", idAcademia)
                .getSingleResult();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> lista(String jpql, Integer idAcademia) {
        return entityManager.createQuery(jpql)
                .setParameter("a", idAcademia)
                .getResultList();
    }

    private Map<String, Object> revision(String clave, String titulo, long valor, String nivel, String recomendacion, String ruta) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("clave", clave);
        r.put("titulo", titulo);
        r.put("valor", valor);
        r.put("nivel", nivel);
        r.put("recomendacion", recomendacion);
        r.put("ruta", ruta);
        return r;
    }

    private void auditar(Usuario usuario, String accion, String descripcion) {
        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpServletRequest request = atributos.getRequest();
            ip = request.getRemoteAddr();
        }
        auditoriaService.registrar(usuario, accion, MODULO, descripcion, ip);
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }
}
