package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Auditoria;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.repository.AuditoriaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    public AuditoriaService(AuditoriaRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    public void registrar(
            Usuario usuario,
            String accion,
            String modulo,
            String descripcion,
            String direccionIP) {

        Auditoria auditoria = new Auditoria();

        auditoria.setUsuario(usuario);
        auditoria.setAccion(accion);
        auditoria.setModulo(modulo);
        auditoria.setDescripcion(descripcion);
        auditoria.setFechaHora(LocalDateTime.now());
        auditoria.setDireccionIP(direccionIP);

        auditoriaRepository.save(auditoria);
    }
}
