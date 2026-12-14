package pe.indiewave.controllers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.*;
import pe.indiewave.servicesinterfaces.IRadioService;

import java.io.IOException;
import java.security.MessageDigest;
import java.util.List;
import static java.nio.charset.StandardCharsets.UTF_8;

@RestController
@RequestMapping("/api")
public class RadioController {
    private final IRadioService radio;
    private final String clave;

    public RadioController(IRadioService radio, @Value("${radio.clave}") String clave) {
        this.radio = radio;
        this.clave = clave;
    }

    @GetMapping("/canciones")
    public List<CancionDTO> listar() { return radio.catalogo(); }

    @GetMapping("/radio")
    public ResponseEntity<EmisionDTO> directo() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(radio.enVivo());
    }

    @GetMapping("/canciones/{id}/audio")
    public ResponseEntity<Resource> audio(@PathVariable long id) {
        var recurso = radio.audio(id);
        String tipo = recurso.getFilename().endsWith(".mp3") ? "audio/mpeg" : "audio/wav";
        return ResponseEntity.ok().header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(tipo)).body(recurso);
    }

    @PostMapping("/canciones")
    @ResponseStatus(HttpStatus.CREATED)
    public CancionDTO subir(@RequestHeader(value = "X-Admin-Key", defaultValue = "") String enviada,
                            @RequestParam @NotBlank @Size(max = 100) String titulo,
                            @RequestParam @NotBlank @Size(max = 100) String artista,
                            @RequestParam MultipartFile archivo) throws IOException {
        if (clave.isBlank() || !MessageDigest.isEqual(clave.getBytes(UTF_8), enviada.getBytes(UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return radio.subir(titulo, artista, archivo);
    }
}
