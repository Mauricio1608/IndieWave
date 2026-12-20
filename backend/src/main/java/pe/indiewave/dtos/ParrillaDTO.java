package pe.indiewave.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class ParrillaDTO {
    private ParrillaDTO() {}

    public record Activo(Long id, long finMs) {}

    public record Horario(long id, String nombre, int inicio, int fin) {}

    public record Pista(@Positive long cancionId, boolean locucion) {}

    public record Bloque(Horario horario, List<Pista> pistas) {}

    public record Solicitud(
            @NotBlank @Size(max = 100) String nombre,
            @NotNull @Min(0) @Max(1439) Integer inicio,
            @NotNull @Min(0) @Max(1439) Integer fin,
            @NotEmpty @Size(max = 100) List<@Valid @NotNull Pista> pistas
    ) {}
}