package pe.indiewave.repositories;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pe.indiewave.dtos.ParrillaDTO.Horario;
import pe.indiewave.dtos.ParrillaDTO.Pista;
import pe.indiewave.dtos.ParrillaDTO.Solicitud;

import java.util.List;

@Repository
public class ParrillaRepository {
    private final JdbcClient jdbc;

    public ParrillaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Horario> horarios() {
        return jdbc.sql("SELECT id, nombre, inicio_min, fin_min FROM bloque_radio ORDER BY inicio_min")
                .query((r, fila) -> new Horario(r.getLong(1), r.getString(2), r.getInt(3), r.getInt(4)))
                .list();
    }

    public List<Pista> pistas(long id) {
        return jdbc.sql("""
                SELECT cancion_id, locucion FROM bloque_pista
                WHERE bloque_id = :id ORDER BY posicion
                """).param("id", id)
                .query((r, fila) -> new Pista(r.getLong(1), r.getBoolean(2)))
                .list();
    }

    public long crear(Solicitud datos) {
        var clave = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO bloque_radio (nombre, inicio_min, fin_min) VALUES (:nombre, :inicio, :fin)")
                .param("nombre", datos.nombre().strip())
                .param("inicio", datos.inicio())
                .param("fin", datos.fin())
                .update(clave, "id");
        return clave.getKey().longValue();
    }

    public int editar(long id, Solicitud datos) {
        return jdbc.sql("""
                UPDATE bloque_radio SET nombre = :nombre, inicio_min = :inicio, fin_min = :fin
                WHERE id = :id
                """).param("nombre", datos.nombre().strip())
                .param("inicio", datos.inicio())
                .param("fin", datos.fin())
                .param("id", id)
                .update();
    }

    public void guardarPistas(long id, List<Pista> pistas) {
        jdbc.sql("DELETE FROM bloque_pista WHERE bloque_id = :id").param("id", id).update();

        for (int i = 0; i < pistas.size(); i++) {
            var pista = pistas.get(i);
            jdbc.sql("""
                    INSERT INTO bloque_pista (bloque_id, posicion, cancion_id, locucion)
                    VALUES (:id, :posicion, :cancion, :locucion)
                    """).param("id", id)
                    .param("posicion", i)
                    .param("cancion", pista.cancionId())
                    .param("locucion", pista.locucion())
                    .update();
        }
    }

    public int eliminar(long id) {
        return jdbc.sql("DELETE FROM bloque_radio WHERE id = :id").param("id", id).update();
    }
}