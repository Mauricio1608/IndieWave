package pe.indiewave.servicesimplements;

import com.mpatric.mp3agic.InvalidDataException;
import com.mpatric.mp3agic.Mp3File;
import com.mpatric.mp3agic.UnsupportedTagException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.dtos.EmisionDTO;
import pe.indiewave.entities.Cancion;
import pe.indiewave.repositories.ICancionRepository;
import pe.indiewave.servicesinterfaces.IAlmacenAudio;
import pe.indiewave.servicesinterfaces.IRadioService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNPROCESSABLE_ENTITY;

@Service
public class RadioServiceImplement implements IRadioService {
    private static final Logger LOG = LoggerFactory.getLogger(RadioServiceImplement.class);

    private final ICancionRepository canciones;
    private final IAlmacenAudio almacen;
    private final ProgramacionService programacion;

    public RadioServiceImplement(ICancionRepository canciones, IAlmacenAudio almacen,
                                 ProgramacionService programacion) {
        this.canciones = canciones;
        this.almacen = almacen;
        this.programacion = programacion;
    }

    @Override
    public List<CancionDTO> catalogo() {
        return canciones.findAllByOrderByIdAsc().stream().map(CancionDTO::desde).toList();
    }

    @Override
    public EmisionDTO enVivo() {
        return programacion.enVivo();
    }

    @Override
    public Resource audio(long id) {
        var cancion = canciones.findById(id).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Canción no encontrada."));
        return almacen.obtener(cancion.getArchivo());
    }

    @Override
    public CancionDTO subir(String titulo, String artista, MultipartFile mp3) throws IOException {
        var temporal = Files.createTempFile("indiewave-", ".mp3");

        try {
            mp3.transferTo(temporal);
            long duracion = validarMp3(temporal);
            String nombre = UUID.randomUUID() + ".mp3";
            var cancion = new Cancion(titulo.strip(), artista.strip(), nombre, duracion);
            return guardar(temporal, cancion);
        } finally {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException e) {
                LOG.warn("No se pudo limpiar un archivo temporal de audio.", e);
            }
        }
    }

    private long validarMp3(Path ruta) throws IOException {
        try {
            var audio = new Mp3File(ruta.toString());
            long duracion = audio.getLengthInMilliseconds();
            if ("III".equals(audio.getLayer()) && duracion >= 1000 && duracion <= 3_600_000) {
                return duracion;
            }
        } catch (InvalidDataException | UnsupportedTagException | IllegalArgumentException e) {
            throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "El archivo no contiene un MP3 válido.");
        }
        throw new ResponseStatusException(UNPROCESSABLE_ENTITY, "El MP3 debe durar entre un segundo y una hora.");
    }

    private CancionDTO guardar(Path temporal, Cancion cancion) throws IOException {
        try {
            try (var contenido = Files.newInputStream(temporal)) {
                almacen.guardar(cancion.getArchivo(), contenido);
            }
            return programacion.agregar(cancion);
        } catch (IOException | RuntimeException e) {
            try {
                almacen.eliminar(cancion.getArchivo());
            } catch (IOException limpieza) {
                e.addSuppressed(limpieza);
            }
            throw e;
        }
    }
}
