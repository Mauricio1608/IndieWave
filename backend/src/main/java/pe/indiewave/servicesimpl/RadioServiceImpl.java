package pe.indiewave.servicesimpl;

import com.mpatric.mp3agic.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.*;
import pe.indiewave.entities.Cancion;
import pe.indiewave.repositories.ICancionRepository;
import pe.indiewave.servicesinterfaces.IRadioService;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@Service
public class RadioServiceImpl implements IRadioService {
    private final ICancionRepository canciones;
    private final Path carpeta;
    private long inicio = System.currentTimeMillis();

    public RadioServiceImpl(ICancionRepository canciones, @Value("${radio.directorio}") Path carpeta,
                            @Value("${radio.demos}") boolean demos) throws IOException {
        this.canciones = canciones;
        this.carpeta = Files.createDirectories(carpeta.toAbsolutePath());
        if (demos && canciones.count() == 0) {
            canciones.saveAll(PistasDemo.generar(this.carpeta));
        }
    }

    public List<CancionDTO> catalogo() {
        return canciones.findAllByOrderByIdAsc().stream().map(CancionDTO::desde).toList();
    }

    public synchronized EmisionDTO enVivo() {
        return programacion(catalogo(), System.currentTimeMillis() - inicio);
    }

    static EmisionDTO programacion(List<CancionDTO> lista, long tiempoMs) {
        long ciclo = lista.stream().mapToLong(CancionDTO::duracionMs).sum();
        if (ciclo == 0) throw new ResponseStatusException(NOT_FOUND);
        long posicion = Math.floorMod(tiempoMs, ciclo);
        for (var cancion : lista) {
            if (posicion < cancion.duracionMs()) return new EmisionDTO(cancion, posicion);
            posicion -= cancion.duracionMs();
        }
        throw new IllegalStateException("Duración de lista inválida");
    }

    public Resource audio(long id) {
        Cancion c = canciones.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        var recurso = new FileSystemResource(carpeta.resolve(c.getArchivo()));
        if (!recurso.isReadable()) throw new ResponseStatusException(NOT_FOUND);
        return recurso;
    }

    public CancionDTO subir(String titulo, String artista, MultipartFile mp3) throws IOException {
        String nombre = UUID.randomUUID() + ".mp3";
        Path destino = carpeta.resolve(nombre);
        boolean guardado = false;
        try {
            mp3.transferTo(destino);
            Mp3File audio = new Mp3File(destino.toString());
            long duracion = audio.getLengthInMilliseconds();
            if (!"III".equals(audio.getLayer()) || duracion < 1000 || duracion > 3_600_000) {
                throw new ResponseStatusException(UNPROCESSABLE_ENTITY);
            }
            var dto = agregar(new Cancion(titulo.strip(), artista.strip(), nombre, duracion));
            guardado = true;
            return dto;
        } catch (InvalidDataException | UnsupportedTagException | IllegalArgumentException e) {
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY);
        } finally {
            if (!guardado) Files.deleteIfExists(destino);
        }
    }

    // Mantener la canción y el segundo actuales al ampliar la rotación.
    private synchronized CancionDTO agregar(Cancion nueva) {
        long ciclo = catalogo().stream().mapToLong(CancionDTO::duracionMs).sum();
        long ahora = System.currentTimeMillis();
        inicio = ciclo == 0 ? ahora : ahora - Math.floorMod(ahora - inicio, ciclo);
        return CancionDTO.desde(canciones.save(nueva));
    }
}
