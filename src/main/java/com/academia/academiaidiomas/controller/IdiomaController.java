package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Idioma;
import com.academia.academiaidiomas.service.IdiomaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/idiomas")
@CrossOrigin(origins = "*")
public class IdiomaController {

    private final IdiomaService idiomaService;

    public IdiomaController(IdiomaService idiomaService) {
        this.idiomaService = idiomaService;
    }

    @GetMapping
    public List<Idioma> listarIdiomas() {
        return idiomaService.listarIdiomas();
    }

    @GetMapping("/{id}")
    public Idioma buscarIdioma(@PathVariable Integer id) {
        return idiomaService.buscarPorId(id)
                .orElse(null);
    }

    @PostMapping
    public Idioma guardarIdioma(@RequestBody Idioma idioma) {
        return idiomaService.guardarIdioma(idioma);
    }

    @PutMapping("/{id}")
    public Idioma actualizarIdioma(
            @PathVariable Integer id,
            @RequestBody Idioma idioma) {

        return idiomaService.actualizarIdioma(id, idioma);
    }

    @DeleteMapping("/{id}")
    public void eliminarIdioma(@PathVariable Integer id) {
        idiomaService.eliminarIdioma(id);
    }
}