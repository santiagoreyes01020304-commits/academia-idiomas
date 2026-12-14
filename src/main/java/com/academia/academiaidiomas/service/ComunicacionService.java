package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.entity.Academia;
import com.academia.academiaidiomas.model.Aviso;
import com.academia.academiaidiomas.model.Mensaje;
import com.academia.academiaidiomas.model.Notificacion;
import com.academia.academiaidiomas.model.Usuario;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Comunicación interna de la academia: mensajes entre usuarios,
 * avisos generales y notificaciones del sistema.
 */
@Service
@Transactional
public class ComunicacionService extends ServicioAcademiaBase {

    private static final Set<String> DESTINOS_AVISO = Set.of("TODOS", "PROFESOR", "ESTUDIANTE", "SECRETARIA");
    private static final Set<String> PRIORIDADES = Set.of("NORMAL", "IMPORTANTE", "URGENTE");
    private static final int MAX_DESTINATARIOS = 50;

    public ComunicacionService(AcademiaContextService ctx, AuditoriaService auditoria, EntityManager em) {
        super(ctx, auditoria, em);
    }

    @Override
    protected String modulo() {
        return "COMUNICACION";
    }

    // =====================================================
    // Contactos
    // =====================================================

    /** Usuarios activos de la academia a los que el usuario puede escribir. */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> contactos() {
        var ctx = contexto();
        boolean esEstudiante = soloEstudiante(ctx);
        List<Usuario> usuarios = em.createQuery(
                        "select u from Usuario u left join fetch u.rol where u.academia.idAcademia = :a "
                                + "and u.estado = true and u.idUsuario <> :yo order by u.nombre, u.apellido", Usuario.class)
                .setParameter("a", ctx.academia().getIdAcademia())
                .setParameter("yo", ctx.usuario().getIdUsuario())
                .getResultList();

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Usuario u : usuarios) {
            String rol = rolPrincipal(u);
            // Por privacidad, un estudiante solo escribe al personal de la academia.
            if (esEstudiante && ("ESTUDIANTE".equals(rol) || "CANDIDATO".equals(rol))) continue;
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("idUsuario", u.getIdUsuario());
            c.put("nombre", nombreCompleto(u));
            c.put("correo", u.getCorreo());
            c.put("rol", rol);
            lista.add(c);
        }
        return lista;
    }

    // =====================================================
    // Mensajes
    // =====================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> bandeja(String carpeta) {
        var ctx = contexto();
        boolean enviados = "enviados".equalsIgnoreCase(carpeta);
        String jpql = enviados
                ? "select m from Mensaje m join fetch m.remitente join fetch m.destinatario where m.academia.idAcademia = :a "
                  + "and m.remitente.idUsuario = :yo and m.eliminadoRemitente = false order by m.fechaEnvio desc"
                : "select m from Mensaje m join fetch m.remitente join fetch m.destinatario where m.academia.idAcademia = :a "
                  + "and m.destinatario.idUsuario = :yo and m.eliminadoDestinatario = false order by m.fechaEnvio desc";
        return em.createQuery(jpql, Mensaje.class)
                .setParameter("a", ctx.academia().getIdAcademia())
                .setParameter("yo", ctx.usuario().getIdUsuario())
                .setMaxResults(200)
                .getResultList().stream().map(this::aMapa).toList();
    }

    public Map<String, Object> leer(Integer id) {
        var ctx = contexto();
        Mensaje m = buscarMensajePropio(ctx, id);
        if (m.getDestinatario().getIdUsuario().equals(ctx.usuario().getIdUsuario()) && !Boolean.TRUE.equals(m.getLeido())) {
            m.setLeido(true);
            m.setFechaLectura(LocalDateTime.now());
        }
        return aMapa(m);
    }

    public Map<String, Object> enviar(Map<String, Object> datos) {
        var ctx = contexto();
        String asunto = requerido(datos.get("asunto"), "Asunto", 150);
        String contenido = requerido(datos.get("contenido"), "Mensaje", 4000);

        Set<Integer> ids = new LinkedHashSet<>();
        if (datos.get("destinatarios") instanceof Collection<?> lista) {
            for (Object o : lista) ids.add(entero(o));
        }
        Integer uno = entero(datos.get("idDestinatario"));
        if (uno != null) ids.add(uno);
        ids.remove(null);

        if (ids.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "Selecciona al menos un destinatario");
        if (ids.size() > MAX_DESTINATARIOS) throw error(HttpStatus.BAD_REQUEST, "Máximo " + MAX_DESTINATARIOS + " destinatarios por mensaje");
        if (ids.contains(ctx.usuario().getIdUsuario())) throw error(HttpStatus.BAD_REQUEST, "No puedes enviarte un mensaje a ti mismo");

        boolean esEstudiante = soloEstudiante(ctx);
        int enviados = 0;
        for (Integer idDestino : ids) {
            Usuario destino = em.find(Usuario.class, idDestino);
            if (destino == null || destino.getAcademia() == null
                    || !destino.getAcademia().getIdAcademia().equals(ctx.academia().getIdAcademia())
                    || !Boolean.TRUE.equals(destino.getEstado())) {
                throw error(HttpStatus.BAD_REQUEST, "Uno de los destinatarios no pertenece a la academia");
            }
            if (esEstudiante && "ESTUDIANTE".equals(rolPrincipal(destino))) {
                throw error(HttpStatus.FORBIDDEN, "Los estudiantes solo pueden escribir al personal de la academia");
            }
            Mensaje m = new Mensaje();
            m.setAcademia(ctx.academia());
            m.setRemitente(ctx.usuario());
            m.setDestinatario(destino);
            m.setAsunto(asunto);
            m.setContenido(contenido);
            em.persist(m);
            notificar(ctx.academia(), destino, "MENSAJE", "Nuevo mensaje de " + nombreCompleto(ctx.usuario()), asunto, "/mensajes");
            enviados++;
        }
        auditar(ctx.usuario(), "ENVIAR", "Mensaje «" + asunto + "» enviado a " + enviados + " destinatario(s)");
        return Map.of("enviados", enviados);
    }

    public void eliminarMensaje(Integer id) {
        var ctx = contexto();
        Mensaje m = buscarMensajePropio(ctx, id);
        Integer yo = ctx.usuario().getIdUsuario();
        if (m.getRemitente().getIdUsuario().equals(yo)) m.setEliminadoRemitente(true);
        if (m.getDestinatario().getIdUsuario().equals(yo)) m.setEliminadoDestinatario(true);
    }

    // =====================================================
    // Avisos
    // =====================================================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> avisos() {
        var ctx = contexto();
        boolean gestion = tieneRol(ctx, "ADMIN", "SECRETARIA");
        List<Aviso> avisos = em.createQuery(
                        "select a from Aviso a join fetch a.autor where a.academia.idAcademia = :a "
                                + (gestion ? "" : "and a.activo = true ")
                                + "order by a.fechaPublicacion desc", Aviso.class)
                .setParameter("a", ctx.academia().getIdAcademia())
                .setMaxResults(100)
                .getResultList();

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Aviso a : avisos) {
            if (!gestion && !"TODOS".equals(a.getDirigidoA()) && !tieneRol(ctx, a.getDirigidoA())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("idAviso", a.getIdAviso());
            m.put("titulo", a.getTitulo());
            m.put("contenido", a.getContenido());
            m.put("dirigidoA", a.getDirigidoA());
            m.put("prioridad", a.getPrioridad());
            m.put("activo", a.getActivo());
            m.put("fechaPublicacion", a.getFechaPublicacion());
            m.put("autor", nombreCompleto(a.getAutor()));
            lista.add(m);
        }
        return lista;
    }

    public Map<String, Object> guardarAviso(Integer id, Map<String, Object> datos) {
        var ctx = contextoConRol("ADMIN", "SECRETARIA");
        String titulo = requerido(datos.get("titulo"), "Título", 150);
        String contenido = requerido(datos.get("contenido"), "Contenido", 4000);
        String dirigidoA = Optional.ofNullable(texto(datos.get("dirigidoA"))).orElse("TODOS").toUpperCase();
        String prioridad = Optional.ofNullable(texto(datos.get("prioridad"))).orElse("NORMAL").toUpperCase();
        if (!DESTINOS_AVISO.contains(dirigidoA)) throw error(HttpStatus.BAD_REQUEST, "Destinatarios del aviso no válidos");
        if (!PRIORIDADES.contains(prioridad)) throw error(HttpStatus.BAD_REQUEST, "Prioridad no válida");

        Aviso aviso = id == null ? new Aviso() : buscarAviso(ctx, id);
        boolean nuevo = id == null;
        aviso.setTitulo(titulo);
        aviso.setContenido(contenido);
        aviso.setDirigidoA(dirigidoA);
        aviso.setPrioridad(prioridad);
        if (datos.get("activo") instanceof Boolean activo) aviso.setActivo(activo);
        if (nuevo) {
            aviso.setAcademia(ctx.academia());
            aviso.setAutor(ctx.usuario());
            em.persist(aviso);
            for (Usuario u : usuariosConRol(ctx.academia(), dirigidoA)) {
                if (!u.getIdUsuario().equals(ctx.usuario().getIdUsuario())) {
                    notificar(ctx.academia(), u, "AVISO", titulo, recortar(contenido, 140), "/mensajes");
                }
            }
        }
        auditar(ctx.usuario(), nuevo ? "CREAR" : "ACTUALIZAR", "Aviso «" + titulo + "» para " + dirigidoA);
        return Map.of("idAviso", aviso.getIdAviso());
    }

    public void eliminarAviso(Integer id) {
        var ctx = contextoConRol("ADMIN", "SECRETARIA");
        Aviso aviso = buscarAviso(ctx, id);
        em.remove(aviso);
        auditar(ctx.usuario(), "ELIMINAR", "Aviso eliminado: " + aviso.getTitulo());
    }

    // =====================================================
    // Notificaciones
    // =====================================================

    @Transactional(readOnly = true)
    public Map<String, Object> resumen() {
        var ctx = contexto();
        Integer yo = ctx.usuario().getIdUsuario();
        Integer a = ctx.academia().getIdAcademia();
        long mensajes = em.createQuery("select count(m) from Mensaje m where m.academia.idAcademia = :a and m.destinatario.idUsuario = :yo "
                        + "and m.leido = false and m.eliminadoDestinatario = false", Long.class)
                .setParameter("a", a).setParameter("yo", yo).getSingleResult();
        List<Notificacion> notificaciones = em.createQuery("select n from Notificacion n where n.academia.idAcademia = :a "
                        + "and n.usuario.idUsuario = :yo order by n.fecha desc", Notificacion.class)
                .setParameter("a", a).setParameter("yo", yo).setMaxResults(20).getResultList();
        long sinLeer = em.createQuery("select count(n) from Notificacion n where n.academia.idAcademia = :a "
                        + "and n.usuario.idUsuario = :yo and n.leida = false", Long.class)
                .setParameter("a", a).setParameter("yo", yo).getSingleResult();

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("mensajesNoLeidos", mensajes);
        r.put("notificacionesNoLeidas", sinLeer);
        r.put("notificaciones", notificaciones);
        return r;
    }

    public void marcarNotificacionLeida(Integer id) {
        var ctx = contexto();
        Notificacion n = em.find(Notificacion.class, id);
        if (n == null || !n.getUsuario().getIdUsuario().equals(ctx.usuario().getIdUsuario())) {
            throw error(HttpStatus.NOT_FOUND, "Notificación no encontrada");
        }
        n.setLeida(true);
    }

    public void marcarTodasLeidas() {
        var ctx = contexto();
        em.createQuery("update Notificacion n set n.leida = true where n.usuario.idUsuario = :yo and n.academia.idAcademia = :a and n.leida = false")
                .setParameter("yo", ctx.usuario().getIdUsuario())
                .setParameter("a", ctx.academia().getIdAcademia())
                .executeUpdate();
    }

    /** Crea una notificación. Lo usan también otros módulos (calificaciones, asistencia). */
    public void notificar(Academia academia, Usuario usuario, String tipo, String titulo, String mensaje, String ruta) {
        if (academia == null || usuario == null) return;
        Notificacion n = new Notificacion();
        n.setAcademia(academia);
        n.setUsuario(usuario);
        n.setTipo(tipo);
        n.setTitulo(recortar(titulo, 150));
        n.setMensaje(recortar(mensaje, 500));
        n.setRuta(ruta);
        em.persist(n);
    }

    // =====================================================
    // Apoyo
    // =====================================================

    /** Usuarios activos de la academia con un rol (o todos si el rol es TODOS). */
    List<Usuario> usuariosConRol(Academia academia, String rol) {
        if ("TODOS".equals(rol)) {
            return em.createQuery("select u from Usuario u where u.academia.idAcademia = :a and u.estado = true", Usuario.class)
                    .setParameter("a", academia.getIdAcademia()).getResultList();
        }
        return em.createQuery("select distinct u from Usuario u left join u.rol r where u.academia.idAcademia = :a and u.estado = true "
                        + "and (upper(r.nombre) = :rol or exists (select ur from UsuarioRol ur where ur.usuario = u "
                        + "and ur.academia.idAcademia = :a and upper(ur.rol.nombre) = :rol))", Usuario.class)
                .setParameter("a", academia.getIdAcademia()).setParameter("rol", rol).getResultList();
    }

    private static boolean soloEstudiante(AcademiaContextService.ContextoAcademia ctx) {
        return tieneRol(ctx, "ESTUDIANTE") && !tieneRol(ctx, "ADMIN", "SECRETARIA", "PROFESOR");
    }

    private static String rolPrincipal(Usuario u) {
        return u.getRol() == null || u.getRol().getNombre() == null ? "" : u.getRol().getNombre().toUpperCase();
    }

    private Mensaje buscarMensajePropio(AcademiaContextService.ContextoAcademia ctx, Integer id) {
        Mensaje m = em.find(Mensaje.class, id);
        Integer yo = ctx.usuario().getIdUsuario();
        if (m == null || !m.getAcademia().getIdAcademia().equals(ctx.academia().getIdAcademia())
                || !(m.getRemitente().getIdUsuario().equals(yo) || m.getDestinatario().getIdUsuario().equals(yo))) {
            throw error(HttpStatus.NOT_FOUND, "Mensaje no encontrado");
        }
        return m;
    }

    private Aviso buscarAviso(AcademiaContextService.ContextoAcademia ctx, Integer id) {
        Aviso a = em.find(Aviso.class, id);
        if (a == null || !a.getAcademia().getIdAcademia().equals(ctx.academia().getIdAcademia())) {
            throw error(HttpStatus.NOT_FOUND, "Aviso no encontrado");
        }
        return a;
    }

    private Map<String, Object> aMapa(Mensaje m) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("idMensaje", m.getIdMensaje());
        r.put("asunto", m.getAsunto());
        r.put("contenido", m.getContenido());
        r.put("fechaEnvio", m.getFechaEnvio());
        r.put("leido", m.getLeido());
        r.put("fechaLectura", m.getFechaLectura());
        r.put("idRemitente", m.getRemitente().getIdUsuario());
        r.put("remitente", nombreCompleto(m.getRemitente()));
        r.put("correoRemitente", m.getRemitente().getCorreo());
        r.put("idDestinatario", m.getDestinatario().getIdUsuario());
        r.put("destinatario", nombreCompleto(m.getDestinatario()));
        r.put("correoDestinatario", m.getDestinatario().getCorreo());
        return r;
    }

    private static String recortar(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
