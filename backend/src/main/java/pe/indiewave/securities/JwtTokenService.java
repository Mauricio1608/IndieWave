package pe.indiewave.securities;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import pe.indiewave.dtos.LoginResponseDTO;

import java.time.Clock;
import java.time.Duration;

@Service
public class JwtTokenService {
    static final String EMISOR = "indiewave";
    private static final Duration VIGENCIA = Duration.ofHours(1);

    private final JwtEncoder encoder;
    private final Clock reloj;

    public JwtTokenService(JwtEncoder encoder, Clock reloj) {
        this.encoder = encoder;
        this.reloj = reloj;
    }

    public LoginResponseDTO emitir(Authentication usuario) {
        var ahora = reloj.instant();
        var vence = ahora.plus(VIGENCIA);
        var roles = usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        var claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(usuario.getName())
                .issuedAt(ahora)
                .expiresAt(vence)
                .claim("roles", roles)
                .build();
        var encabezado = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = encoder.encode(JwtEncoderParameters.from(encabezado, claims)).getTokenValue();

        return new LoginResponseDTO(token, usuario.getName(), roles, vence.getEpochSecond());
    }
}
