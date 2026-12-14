
package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.dto.UsuarioMapper;
import com.academia.academiaidiomas.dto.UsuarioResponse;
import com.academia.academiaidiomas.model.Usuario;
import com.academia.academiaidiomas.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listarUsuarios() {

        return usuarioService.listarUsuarios()
                .stream()
                .map(UsuarioMapper::convertirAResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UsuarioResponse buscarUsuario(@PathVariable Integer id) {

        Usuario usuario = usuarioService.buscarUsuario(id);

        if (usuario == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Usuario no encontrado"
            );
        }

        return UsuarioMapper.convertirAResponse(usuario);
    }

    @PostMapping
    public UsuarioResponse guardarUsuario(@RequestBody Usuario usuario) {

        Usuario usuarioGuardado = usuarioService.guardarUsuario(usuario);

        return UsuarioMapper.convertirAResponse(usuarioGuardado);
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizarUsuario(
            @PathVariable Integer id,
            @RequestBody Usuario usuario) {

        Usuario usuarioActualizado =
                usuarioService.actualizarUsuario(id, usuario);

        return UsuarioMapper.convertirAResponse(usuarioActualizado);
    }

    @DeleteMapping("/{id}")
    public void eliminarUsuario(@PathVariable Integer id) {

        usuarioService.eliminarUsuario(id);
    }
}
