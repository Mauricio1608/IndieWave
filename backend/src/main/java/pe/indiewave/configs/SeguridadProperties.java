package pe.indiewave.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "radio.seguridad")
public record SeguridadProperties(
        String usuario,
        String contrasena,
        String secretoJwt,
        String claveLocal,
        List<String> origenesCors
) {
    public SeguridadProperties {
        origenesCors = origenesCors == null ? List.of() : List.copyOf(origenesCors);
    }

    public boolean tieneAdministrador() {
        return !contrasena.isBlank();
    }
}
