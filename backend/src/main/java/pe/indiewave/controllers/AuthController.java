package pe.indiewave.controllers;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.indiewave.configs.SeguridadProperties;
import pe.indiewave.dtos.RegistroRequestDTO;
import pe.indiewave.repositories.OyenteRepository;
import java.util.Locale;
import pe.indiewave.dtos.LoginRequestDTO;
import pe.indiewave.dtos.LoginResponseDTO;
import pe.indiewave.securities.JwtTokenService;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokens;
    private final OyenteRepository oyentes;
    private final BCryptPasswordEncoder encoder;
    private final SeguridadProperties propiedades;

    public AuthController(AuthenticationManager authenticationManager, JwtTokenService tokens,
                          OyenteRepository oyentes, BCryptPasswordEncoder encoder,
                          SeguridadProperties propiedades) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.oyentes = oyentes;
        this.encoder = encoder;
        this.propiedades = propiedades;
    }

    @PostMapping("/registro")
    public ResponseEntity<LoginResponseDTO> registrar(@Valid @RequestBody RegistroRequestDTO solicitud) {
        String correo = solicitud.correo().strip().toLowerCase(Locale.ROOT);

        if (solicitud.password().getBytes(UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña admite hasta 72 bytes.");
        }

        if (correo.equalsIgnoreCase(propiedades.usuario())
                || oyentes.registrar(correo, encoder.encode(solicitud.password())) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado.");
        }

        var credenciales = UsernamePasswordAuthenticationToken.unauthenticated(correo, solicitud.password());
        var usuario = authenticationManager.authenticate(credenciales);

        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(tokens.emitir(usuario));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO solicitud) {
        if (solicitud.password().getBytes(UTF_8).length > 72) {
            throw new ResponseStatusException(UNAUTHORIZED, "Credenciales incorrectas.");
        }
        var credenciales = UsernamePasswordAuthenticationToken.unauthenticated(
                solicitud.username(), solicitud.password());

        try {
            var usuario = authenticationManager.authenticate(credenciales);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tokens.emitir(usuario));
        } catch (AuthenticationException e) {
            throw new ResponseStatusException(UNAUTHORIZED, "Credenciales incorrectas.");
        }
    }
}
