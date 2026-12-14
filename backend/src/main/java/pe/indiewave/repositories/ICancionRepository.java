package pe.indiewave.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.indiewave.entities.Cancion;
import java.util.List;

public interface ICancionRepository extends JpaRepository<Cancion, Long> {
    List<Cancion> findAllByOrderByIdAsc();
}
