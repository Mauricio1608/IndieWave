package pe.indiewave.dtos;

import pe.indiewave.entities.Cancion;

public record CancionDTO(long id, String titulo, String artista, long duracionMs, String portadaUrl) {
    public CancionDTO(long id, String titulo, String artista, long duracionMs) {
        this(id, titulo, artista, duracionMs, null);
    }

    public static CancionDTO desde(Cancion c) {
        String url = c.getPortada() == null ? null
                : "/api/canciones/" + c.getId() + "/portada?v=" + c.getPortada();

        return new CancionDTO(c.getId(), c.getTitulo(), c.getArtista(), c.getDuracionMs(), url);
    }
}