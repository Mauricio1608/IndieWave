package pe.indiewave;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prueba",
        "radio.directorio=target/test-audio",
        "radio.demos=true",
        "radio.seguridad.usuario=demo",
        "radio.seguridad.contrasena=prueba-indiewave",
        "radio.seguridad.secreto-jwt=dGVzdC1qd3QtaW5kaWV3YXZlLXNlY3JldC1kZS1wcnVlYmEtMTIz",
        "radio.seguridad.clave-local=prueba-local"
})
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;

    @Test
    void radioYAudioParcial() throws Exception {
        api.perform(get("/api/radio"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.cancion.id").exists());
        api.perform(get("/api/canciones/1/audio").header("Range", "bytes=0-43"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Length", "44"));
        api.perform(get("/api/canciones/99/audio")).andExpect(status().isNotFound());
    }

    @Test
    void cargaProtegida() throws Exception {
        api.perform(multipart("/api/canciones").file("archivo", new byte[50])
                        .param("titulo", "Demo").param("artista", "Artista"))
                .andExpect(status().isUnauthorized());

        var login = api.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"username":"demo","password":"prueba-indiewave"}
                            """))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.username").value("demo"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_ADMIN"))
                .andReturn();
        String token = json.readTree(login.getResponse().getContentAsString()).get("token").asText();

        api.perform(multipart("/api/canciones").file("archivo", new byte[5000])
                        .header("Authorization", "Bearer " + token)
                        .param("titulo", "Demo").param("artista", "Artista"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void conservaCargaDelFrontendActualEnDesarrollo() throws Exception {
        api.perform(multipart("/api/canciones").file("archivo", new byte[5000])
                        .header("X-Admin-Key", "prueba-local")
                        .param("titulo", "Demo").param("artista", "Artista"))
                .andExpect(status().isUnprocessableEntity());
        api.perform(multipart("/api/canciones").file("archivo", new byte[5000])
                        .header("X-Admin-Key", "incorrecta")
                        .param("titulo", "Demo").param("artista", "Artista"))
                .andExpect(status().isForbidden());
    }
}
