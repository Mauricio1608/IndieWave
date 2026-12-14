package pe.indiewave.servicesinterfaces;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import pe.indiewave.dtos.*;
import java.io.IOException;
import java.util.List;

public interface IRadioService {
    List<CancionDTO> catalogo();
    EmisionDTO enVivo();
    Resource audio(long id);
    CancionDTO subir(String titulo, String artista, MultipartFile mp3) throws IOException;
}
