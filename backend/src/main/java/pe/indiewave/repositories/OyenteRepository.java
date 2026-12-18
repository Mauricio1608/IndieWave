package pe.indiewave.repositories;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class OyenteRepository {
    private final JdbcClient jdbc;

    public OyenteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<String> clave(String correo) {
        return jdbc.sql("SELECT clave FROM oyente WHERE correo = :correo")
                .param("correo", correo).query(String.class).optional();
    }

    public int registrar(String correo, String clave) {
        return jdbc.sql("""
                INSERT INTO oyente (correo, clave) VALUES (:correo, :clave)
                ON CONFLICT DO NOTHING
                """).param("correo", correo).param("clave", clave).update();
    }

    public List<Long> canciones(String correo) {
        return jdbc.sql("""
                SELECT cancion_id FROM biblioteca WHERE correo = :correo
                ORDER BY guardada_en DESC, cancion_id DESC
                """).param("correo", correo).query(Long.class).list();
    }

    public void guardar(String correo, long id) {
        jdbc.sql("""
                INSERT INTO biblioteca (correo, cancion_id) VALUES (:correo, :id)
                ON CONFLICT DO NOTHING
                """).param("correo", correo).param("id", id).update();
    }

    public void quitar(String correo, long id) {
        jdbc.sql("DELETE FROM biblioteca WHERE correo = :correo AND cancion_id = :id")
                .param("correo", correo).param("id", id).update();
    }
}