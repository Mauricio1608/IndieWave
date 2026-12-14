package pe.indiewave.servicesimpl;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.CancionDTO;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RadioTest {
    private final List<CancionDTO> temas = List.of(
        new CancionDTO(1, "Uno", "A", 1000), new CancionDTO(2, "Dos", "B", 2000));

    @Test void cambioDeTema() {
        assertEquals(1, RadioServiceImpl.programacion(temas, 999).cancion().id());
        assertEquals(2, RadioServiceImpl.programacion(temas, 1000).cancion().id());
        assertEquals(50, RadioServiceImpl.programacion(temas, 1050).posicionMs());
    }

    @Test void nuevaVuelta() {
        assertEquals(1, RadioServiceImpl.programacion(temas, 6000).cancion().id());
        assertEquals(0, RadioServiceImpl.programacion(temas, 6000).posicionMs());
    }

    @Test void sinCanciones() {
        assertThrows(ResponseStatusException.class, () -> RadioServiceImpl.programacion(List.of(), 0));
    }
}
