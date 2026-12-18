package pe.indiewave.repositories;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.indiewave.entities.EstadoRadio;

import java.util.Optional;

public interface IEstadoRadioRepository extends JpaRepository<EstadoRadio, Short> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select estado from EstadoRadio estado where estado.id = :id")
    Optional<EstadoRadio> bloquearPorId(@Param("id") short id);
}
