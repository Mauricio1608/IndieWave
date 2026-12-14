package pe.indiewave.dtos;

import pe.indiewave.entities.Cancion;

public record CancionDTO(long id, String titulo, String artista, long duracionMs) {
    public static CancionDTO desde(Cancion c) {
        return new CancionDTO(c.getId(), c.getTitulo(), c.getArtista(), c.getDuracionMs());
    }
}
