package com.academia.academiaidiomas.controller;

import com.academia.academiaidiomas.model.Pago;
import com.academia.academiaidiomas.service.PagoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pagos")
@CrossOrigin(origins = "*")
public class PagoController {

    private final PagoService pagoService;

    public PagoController(PagoService pagoService) {
        this.pagoService = pagoService;
    }

    // Obtener todos los pagos
    @GetMapping
    public List<Pago> listarTodos() {
        return pagoService.listarTodos();
    }

    // Obtener un pago por ID
    @GetMapping("/{id}")
    public ResponseEntity<Pago> buscarPorId(@PathVariable Integer id) {

        return pagoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Registrar un pago
    @PostMapping
    public ResponseEntity<Pago> guardar(@RequestBody Pago pago) {
        return ResponseEntity.ok(pagoService.guardar(pago));
    }

    // Actualizar un pago
    @PutMapping("/{id}")
    public ResponseEntity<Pago> actualizar(
            @PathVariable Integer id,
            @RequestBody Pago pago) {

        return pagoService.buscarPorId(id)
                .map(pagoExistente -> {

                    pago.setIdPago(id);

                    return ResponseEntity.ok(
                            pagoService.guardar(pago)
                    );
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Eliminar un pago
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {

        if (pagoService.buscarPorId(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        pagoService.eliminar(id);

        return ResponseEntity.noContent().build();
    }
}
