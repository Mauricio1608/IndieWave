package pe.indiewave.controllers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.dtos.EmisionDTO;
import pe.indiewave.servicesinterfaces.IRadioService;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RadioController {
    private final IRadioService radio;

    public RadioController(IRadioService radio) {
        this.radio = radio;
    }

    @GetMapping("/canciones")
    public List<CancionDTO> listar() {
        return radio.catalogo();
    }

    @GetMapping("/radio")
    public ResponseEntity<EmisionDTO> directo() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(radio.enVivo());
    }

    @GetMapping("/canciones/{id}/audio")
    public ResponseEntity<Resource> audio(@PathVariable long id) {
        var recurso = radio.audio(id);
        String tipo = recurso.getFilename().endsWith(".mp3") ? "audio/mpeg" : "audio/wav";
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(tipo))
                .body(recurso);
    }

    @PostMapping("/canciones")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CancionDTO subir(@RequestParam @NotBlank @Size(max = 100) String titulo,
                            @RequestParam @NotBlank @Size(max = 100) String artista,
                            @RequestParam MultipartFile archivo) throws IOException {
        return radio.subir(titulo, artista, archivo);
    }
}
