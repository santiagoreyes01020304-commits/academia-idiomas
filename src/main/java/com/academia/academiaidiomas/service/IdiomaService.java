package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Idioma;
import com.academia.academiaidiomas.repository.IdiomaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class IdiomaService {

    private final IdiomaRepository idiomaRepository;

    public IdiomaService(IdiomaRepository idiomaRepository) {
        this.idiomaRepository = idiomaRepository;
    }

    public List<Idioma> listarIdiomas() {
        return idiomaRepository.findAll();
    }

    public Optional<Idioma> buscarPorId(Integer id) {
        return idiomaRepository.findById(id);
    }

    public Idioma guardarIdioma(Idioma idioma) {
        return idiomaRepository.save(idioma);
    }

    public Idioma actualizarIdioma(Integer id, Idioma idioma) {
        Optional<Idioma> idiomaExistente = idiomaRepository.findById(id);

        if (idiomaExistente.isPresent()) {
            Idioma existente = idiomaExistente.get();

            existente.setNombreIdioma(idioma.getNombreIdioma());
            existente.setDescripcion(idioma.getDescripcion());

            return idiomaRepository.save(existente);
        }

        return null;
    }

    public void eliminarIdioma(Integer id) {
        idiomaRepository.deleteById(id);
    }
}