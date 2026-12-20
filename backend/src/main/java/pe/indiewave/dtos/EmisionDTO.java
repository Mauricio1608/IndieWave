package pe.indiewave.dtos;

public record EmisionDTO(CancionDTO cancion, long posicionMs, String bloque, boolean locucion) {
    public EmisionDTO(CancionDTO cancion, long posicionMs) {
        this(cancion, posicionMs, null, false);
    }
}