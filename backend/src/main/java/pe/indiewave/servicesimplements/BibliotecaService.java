package pe.indiewave.servicesimplements;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.repositories.ICancionRepository;
import pe.indiewave.repositories.OyenteRepository;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class BibliotecaService {
    private final OyenteRepository oyentes;
    private final ICancionRepository canciones;
    private final ProgramacionService programacion;

    public BibliotecaService(OyenteRepository oyentes, ICancionRepository canciones,
                             ProgramacionService programacion) {
        this.oyentes = oyentes;
        this.canciones = canciones;
        this.programacion = programacion;
    }

    @Transactional(readOnly = true)
    public List<CancionDTO> listar(String correo) {
        var ids = oyentes.canciones(correo);
        var porId = canciones.findAllById(ids).stream()
                .map(CancionDTO::desde)
                .collect(Collectors.toMap(CancionDTO::id, cancion -> cancion));

        return ids.stream().map(porId::get).filter(Objects::nonNull).toList();
    }

    @Transactional
    public void guardar(String correo, long id) {
        var alAire = programacion.enVivoParaGuardar();
        if (alAire.locucion() || alAire.cancion().id() != id) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta pista no se puede guardar.");
        }
        oyentes.guardar(correo, id);
    }

    public void quitar(String correo, long id) {
        oyentes.quitar(correo, id);
    }
}