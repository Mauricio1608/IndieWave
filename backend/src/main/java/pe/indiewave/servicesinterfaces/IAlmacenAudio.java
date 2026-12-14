package pe.indiewave.servicesinterfaces;

import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;

public interface IAlmacenAudio {
    void guardar(String nombre, InputStream contenido) throws IOException;
    Resource obtener(String nombre);
    void eliminar(String nombre) throws IOException;
}
