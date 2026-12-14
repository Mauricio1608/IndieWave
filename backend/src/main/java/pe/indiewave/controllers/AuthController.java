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

    public AuthController(AuthenticationManager authenticationManager, JwtTokenService tokens) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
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
