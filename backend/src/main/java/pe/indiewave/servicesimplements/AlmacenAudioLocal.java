package pe.indiewave.servicesimplements;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.servicesinterfaces.IAlmacenAudio;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@ConditionalOnProperty(name = "radio.almacen", havingValue = "local", matchIfMissing = true)
public class AlmacenAudioLocal implements IAlmacenAudio {
    private final Path directorio;

    public AlmacenAudioLocal(@Value("${radio.directorio}") Path directorio) throws IOException {
        this.directorio = Files.createDirectories(directorio.toAbsolutePath().normalize());
    }

    @Override
    public void guardar(String nombre, InputStream contenido) throws IOException {
        Files.copy(contenido, ruta(nombre), StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public Resource obtener(String nombre) {
        var archivo = ruta(nombre);
        if (!Files.isRegularFile(archivo) || !Files.isReadable(archivo)) {
            throw new ResponseStatusException(NOT_FOUND, "Audio no disponible.");
        }
        return new FileSystemResource(archivo);
    }

    @Override
    public void eliminar(String nombre) throws IOException {
        Files.deleteIfExists(ruta(nombre));
    }

    private Path ruta(String nombre) {
        var archivo = directorio.resolve(nombre).normalize();
        if (!directorio.equals(archivo.getParent())) {
            throw new IllegalArgumentException("Nombre de audio inválido.");
        }
        return archivo;
    }
}
