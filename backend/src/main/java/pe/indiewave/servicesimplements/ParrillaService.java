package pe.indiewave.servicesimplements;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pe.indiewave.dtos.CancionDTO;
import pe.indiewave.dtos.EmisionDTO;
import pe.indiewave.dtos.ParrillaDTO.*;
import pe.indiewave.entities.EstadoRadio;
import pe.indiewave.repositories.ICancionRepository;
import pe.indiewave.repositories.IEstadoRadioRepository;
import pe.indiewave.repositories.ParrillaRepository;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

import static org.springframework.http.HttpStatus.*;

@Service
public class ParrillaService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private final ParrillaRepository repo;
    private final ICancionRepository canciones;
    private final IEstadoRadioRepository estados;
    private final Clock reloj;

    public ParrillaService(ParrillaRepository repo, ICancionRepository canciones,
                           IEstadoRadioRepository estados, Clock reloj) {
        this.repo = repo;
        this.canciones = canciones;
        this.estados = estados;
        this.reloj = reloj;
    }

    @Transactional(readOnly = true)
    public List<Bloque> bloques() {
        return repo.horarios().stream().map(h -> new Bloque(h, repo.pistas(h.id()))).toList();
    }

    @Transactional(readOnly = true)
    public List<Horario> horarios() {
        return bloques().stream().filter(b -> !b.pistas().isEmpty()).map(Bloque::horario).toList();
    }

    @Transactional
    public void guardar(Long id, Solicitud datos) {
        var estado = bloquear();
        if (datos.inicio().equals(datos.fin())) {
            throw new ResponseStatusException(BAD_REQUEST, "La hora inicial y final deben ser distintas.");
        }

        var nuevo = new Horario(0, datos.nombre(), datos.inicio(), datos.fin());
        for (var existente : repo.horarios()) {
            if (!Objects.equals(existente.id(), id) && cruza(nuevo, existente)) {
                throw new ResponseStatusException(CONFLICT, "El horario coincide con otro bloque.");
            }
        }

        var ids = datos.pistas().stream().map(Pista::cancionId).distinct().toList();
        if (canciones.findAllById(ids).size() != ids.size()) {
            throw new ResponseStatusException(BAD_REQUEST, "Una de las pistas ya no existe.");
        }

        if (id == null) {
            id = repo.crear(datos);
        } else if (repo.editar(id, datos) == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Bloque no encontrado.");
        }

        repo.guardarPistas(id, datos.pistas());
        if (Objects.equals(estado.getBloqueActivoId(), id)) {
            estado.desactivarBloque();
        }
    }

    @Transactional
    public void eliminar(long id) {
        bloquear();
        if (repo.eliminar(id) == 0) {
            throw new ResponseStatusException(NOT_FOUND, "Bloque no encontrado.");
        }
    }

    @Transactional(readOnly = true)
    public Activo activo() {
        return activo(estados.findById((short) 1).orElseThrow(), reloj.millis());
    }

    @Transactional
    public Activo activar(long id) {
        var estado = bloquear();
        var instante = reloj.instant();
        var ahora = instante.atZone(LIMA);
        var horario = repo.horarios().stream().filter(h -> h.id() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Bloque no encontrado."));

        int minuto = ahora.getHour() * 60 + ahora.getMinute();
        if (!contiene(horario, minuto) || repo.pistas(id).isEmpty()) {
            throw new ResponseStatusException(CONFLICT, "Activa un bloque con pistas dentro de su horario.");
        }

        var vigente = activo(estado, instante.toEpochMilli());
        if (Objects.equals(vigente.id(), id)) return vigente;

        LocalDate cierre = ahora.toLocalDate();
        if (horario.fin() <= minuto) cierre = cierre.plusDays(1);

        long fin = cierre.atStartOfDay(LIMA).plusMinutes(horario.fin()).toInstant().toEpochMilli();
        estado.activarBloque(id, instante.toEpochMilli(), fin);
        return new Activo(id, fin);
    }

    @Transactional
    public void detener() {
        bloquear().desactivarBloque();
    }

    public Optional<EmisionDTO> alAire(EstadoRadio estado, Instant instante) {
        var activo = activo(estado, instante.toEpochMilli());
        if (activo.id() == null) return Optional.empty();

        return repo.horarios().stream().filter(h -> h.id() == activo.id()).findFirst()
                .flatMap(h -> reproducir(h, instante.toEpochMilli() - estado.getBloqueInicioMs()));
    }

    private Activo activo(EstadoRadio estado, long ahora) {
        Long id = estado.getBloqueActivoId();
        if (id == null || estado.getBloqueFinMs() <= ahora || repo.pistas(id).isEmpty()) {
            return new Activo(null, 0);
        }
        return new Activo(id, estado.getBloqueFinMs());
    }

    private Optional<EmisionDTO> reproducir(Horario horario, long transcurrido) {
        var pistas = repo.pistas(horario.id());
        var ids = pistas.stream().map(Pista::cancionId).distinct().toList();
        var catalogo = canciones.findAllById(ids).stream().map(CancionDTO::desde)
                .collect(Collectors.toMap(CancionDTO::id, c -> c));
        var secuencia = pistas.stream().filter(p -> catalogo.containsKey(p.cancionId())).toList();

        long ciclo = secuencia.stream().mapToLong(p -> catalogo.get(p.cancionId()).duracionMs()).sum();
        if (ciclo <= 0) return Optional.empty();

        long posicion = Math.floorMod(transcurrido, ciclo);
        for (var pista : secuencia) {
            var cancion = catalogo.get(pista.cancionId());
            if (posicion < cancion.duracionMs()) {
                return Optional.of(new EmisionDTO(cancion, posicion, horario.nombre(), pista.locucion()));
            }
            posicion -= cancion.duracionMs();
        }
        return Optional.empty();
    }

    private EstadoRadio bloquear() {
        return estados.bloquearPorId((short) 1).orElseThrow();
    }

    static boolean contiene(Horario h, int minuto) {
        return h.inicio() < h.fin()
                ? minuto >= h.inicio() && minuto < h.fin()
                : minuto >= h.inicio() || minuto < h.fin();
    }

    static boolean cruza(Horario a, Horario b) {
        return contiene(a, b.inicio()) || contiene(b, a.inicio());
    }
}