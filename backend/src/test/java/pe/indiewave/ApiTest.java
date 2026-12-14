package pe.indiewave;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:prueba", "radio.directorio=target/test-audio",
        "radio.clave=prueba", "radio.demos=true"})
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc api;

    @Test void radioYAudioParcial() throws Exception {
        api.perform(get("/api/radio")).andExpect(status().isOk()).andExpect(jsonPath("$.cancion.id").exists());
        api.perform(get("/api/canciones/1/audio").header("Range", "bytes=0-43"))
           .andExpect(status().isPartialContent()).andExpect(header().string("Content-Length", "44"));
        api.perform(get("/api/canciones/99/audio")).andExpect(status().isNotFound());
    }

    @Test void cargaProtegida() throws Exception {
        api.perform(multipart("/api/canciones").file("archivo", new byte[50])
                .param("titulo", "Demo").param("artista", "Artista"))
           .andExpect(status().isForbidden());
        api.perform(multipart("/api/canciones").file("archivo", new byte[5000])
                .header("X-Admin-Key", "prueba").param("titulo", "Demo").param("artista", "Artista"))
           .andExpect(status().isUnprocessableEntity());
    }
}
