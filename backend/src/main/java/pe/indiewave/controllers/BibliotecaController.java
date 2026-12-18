package pe.indiewave.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.servicesimplements.BibliotecaService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/biblioteca")
public class BibliotecaController {
    private final BibliotecaService biblioteca;

    public BibliotecaController(BibliotecaService biblioteca) {
        this.biblioteca = biblioteca;
    }

    @GetMapping
    public List<CancionDTO> listar(Principal usuario) {
        return biblioteca.listar(usuario.getName());
    }

    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void guardar(Principal usuario, @PathVariable long id) {
        biblioteca.guardar(usuario.getName(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitar(Principal usuario, @PathVariable long id) {
        biblioteca.quitar(usuario.getName(), id);
    }
}