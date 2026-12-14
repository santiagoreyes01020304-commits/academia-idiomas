package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Candidato;
import com.academia.academiaidiomas.model.Profesor;
import com.academia.academiaidiomas.service.CandidatoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidatos")
public class CandidatoController {

    private final CandidatoService candidatoService;

    public CandidatoController(CandidatoService candidatoService) {
        this.candidatoService = candidatoService;
    }

    @GetMapping
    public List<Candidato> listarCandidatos() {
        return candidatoService.listarCandidatos();
    }

    @GetMapping("/{id}")
    public Candidato buscarCandidato(@PathVariable Integer id) {
        return candidatoService.buscarCandidato(id);
    }

    @PostMapping
    public Candidato guardarCandidato(@RequestBody Candidato candidato) {
        return candidatoService.guardarCandidato(candidato);
    }

    @PutMapping("/{id}")
    public Candidato actualizarCandidato(
            @PathVariable Integer id,
            @RequestBody Candidato candidato) {

        return candidatoService.actualizarCandidato(id, candidato);
    }

    @DeleteMapping("/{id}")
    public void eliminarCandidato(@PathVariable Integer id) {
        candidatoService.eliminarCandidato(id);
    }

    // Convertir candidato APTO en profesor
    @PostMapping("/{id}/convertir-profesor")
    public Profesor convertirEnProfesor(@PathVariable Integer id) {
        return candidatoService.convertirEnProfesor(id);
    }
}