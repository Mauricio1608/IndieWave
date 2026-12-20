package pe.indiewave.controllers;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pe.indiewave.dtos.ParrillaDTO.*;
import pe.indiewave.servicesimplements.ParrillaService;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ParrillaController {
    private final ParrillaService parrilla;

    public ParrillaController(ParrillaService parrilla) {
        this.parrilla = parrilla;
    }

    @GetMapping("/programacion")
    public List<Horario> horarios() {
        return parrilla.horarios();
    }

    @GetMapping("/admin/bloques/activo")
    public Activo activo() {
        return parrilla.activo();
    }

    @PostMapping("/admin/bloques/{id}/activar")
    public Activo activar(@PathVariable long id) {
        return parrilla.activar(id);
    }

    @DeleteMapping("/admin/bloques/activo")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void detener() {
        parrilla.detener();
    }

    @GetMapping("/admin/bloques")
    public List<Bloque> bloques() {
        return parrilla.bloques();
    }

    @PostMapping("/admin/bloques")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void crear(@Valid @RequestBody Solicitud datos) {
        parrilla.guardar(null, datos);
    }

    @PatchMapping("/admin/bloques/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editar(@PathVariable long id, @Valid @RequestBody Solicitud datos) {
        parrilla.guardar(id, datos);
    }

    @DeleteMapping("/admin/bloques/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable long id) {
        parrilla.eliminar(id);
    }
}