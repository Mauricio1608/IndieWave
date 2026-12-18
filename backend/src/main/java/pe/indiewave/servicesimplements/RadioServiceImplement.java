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
import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Locale;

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
    public CancionDTO subir(String titulo, String artista, MultipartFile mp3, MultipartFile portada) throws IOException {
        var temporal = Files.createTempFile("indiewave-", ".mp3");
        String portadaNueva = null;

        try {
            mp3.transferTo(temporal);
            long duracion = validarMp3(temporal);
            var cancion = new Cancion(titulo.strip(), artista.strip(), UUID.randomUUID() + ".mp3", duracion);

            portadaNueva = guardarPortada(portada);
            cancion.editar(cancion.getTitulo(), cancion.getArtista(), portadaNueva);
            return guardar(temporal, cancion);
        } catch (IOException | RuntimeException e) {
            limpiarArchivo(portadaNueva);
            throw e;
        } finally {
            try {
                Files.deleteIfExists(temporal);
            } catch (IOException e) {
                LOG.warn("No se pudo limpiar un archivo temporal de audio.", e);
            }
        }
    }

    @Override
    public Resource portada(long id) {
        var cancion = canciones.findById(id).orElseThrow(
                () -> new ResponseStatusException(NOT_FOUND, "Canción no encontrada."));
        if (cancion.getPortada() == null) {
            throw new ResponseStatusException(NOT_FOUND, "Esta canción no tiene portada.");
        }
        return almacen.obtener(cancion.getPortada());
    }

    @Override
    public CancionDTO editar(long id, String titulo, String artista, MultipartFile portada) throws IOException {
        String nombre = guardarPortada(portada);
        ProgramacionService.Edicion edicion;
        try {
            edicion = programacion.editar(id, titulo.strip(), artista.strip(), nombre);
        } catch (RuntimeException e) {
            limpiarArchivo(nombre);
            throw e;
        }
        limpiarArchivo(edicion.portadaAnterior());
        return edicion.cancion();
    }

    @Override
    public void eliminar(long id) {
        var cancion = programacion.eliminar(id);
        limpiarArchivo(cancion.getArchivo());
        limpiarArchivo(cancion.getPortada());
    }

    private String guardarPortada(MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            return null;
        }
        if (archivo.getSize() > 5 * 1024 * 1024) {
            throw portadaInvalida();
        }

        String formato;
        var datos = new ByteArrayOutputStream();

        try (var contenido = archivo.getInputStream();
             var imagen = ImageIO.createImageInputStream(contenido)) {
            if (imagen == null) {
                throw portadaInvalida();
            }
            var lectores = ImageIO.getImageReaders(imagen);
            if (!lectores.hasNext()) {
                throw portadaInvalida();
            }

            var lector = lectores.next();
            try {
                formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!"jpeg".equals(formato) && !"png".equals(formato)) {
                    throw portadaInvalida();
                }

                lector.setInput(imagen, true, true);
                if (lector.getWidth(0) > 3000 || lector.getHeight(0) > 3000) {
                    throw portadaInvalida();
                }
                if (!ImageIO.write(lector.read(0), formato, datos)) {
                    throw portadaInvalida();
                }
            } finally {
                lector.dispose();
            }
        } catch (IOException e) {
            throw portadaInvalida();
        }

        String nombre = UUID.randomUUID() + ("jpeg".equals(formato) ? ".jpg" : ".png");
        try (var contenido = new ByteArrayInputStream(datos.toByteArray())) {
            almacen.guardar(nombre, contenido);
        } catch (IOException e) {
            limpiarArchivo(nombre);
            throw e;
        }
        return nombre;
    }

    private ResponseStatusException portadaInvalida() {
        return new ResponseStatusException(UNPROCESSABLE_ENTITY,
                "La portada debe ser JPG o PNG, de hasta 5 MB y 3000 px por lado.");
    }

    private void limpiarArchivo(String nombre) {
        if (nombre == null) {
            return;
        }
        try {
            almacen.eliminar(nombre);
        } catch (IOException e) {
            LOG.warn("No se pudo limpiar el archivo {}", nombre, e);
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
