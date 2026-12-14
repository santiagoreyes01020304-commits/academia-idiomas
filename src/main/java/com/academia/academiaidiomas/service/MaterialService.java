package com.academia.academiaidiomas.service;

import com.academia.academiaidiomas.model.Material;
import com.academia.academiaidiomas.repository.MaterialRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class MaterialService {

    private final MaterialRepository materialRepository;

    public MaterialService(MaterialRepository materialRepository) {
        this.materialRepository = materialRepository;
    }

    public List<Material> listarTodos() {
        return materialRepository.findAll();
    }

    public Optional<Material> buscarPorId(Integer id) {
        return materialRepository.findById(id);
    }

    public Material guardar(Material material) {
        return materialRepository.save(material);
    }

    public Material actualizar(Integer id, Material materialActualizado) {

        return materialRepository.findById(id)
                .map(material -> {

                    material.setCurso(materialActualizado.getCurso());
                    material.setTitulo(materialActualizado.getTitulo());
                    material.setDescripcion(materialActualizado.getDescripcion());
                    material.setTipoMaterial(materialActualizado.getTipoMaterial());
                    material.setUrlArchivo(materialActualizado.getUrlArchivo());
                    material.setFechaPublicacion(
                            materialActualizado.getFechaPublicacion()
                    );

                    return materialRepository.save(material);
                })
                .orElse(null);
    }

    public void eliminar(Integer id) {
        materialRepository.deleteById(id);
    }
}
