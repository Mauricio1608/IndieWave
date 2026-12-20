package pe.indiewave.controllers;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@RestController
@RequestMapping("/api")
public class MicrofonoController {
    private final String url;
    private final String clave;
    private final String secreto;
    private final Clock reloj;

    public MicrofonoController(@Value("${radio.livekit.url:}") String url,
                               @Value("${radio.livekit.clave:}") String clave,
                               @Value("${radio.livekit.secreto:}") String secreto,
                               Clock reloj) {
        this.url = url;
        this.clave = clave;
        this.secreto = secreto;
        this.reloj = reloj;
    }

    public record Acceso(String url, String token) {}

    @GetMapping("/microfono/escuchar")
    public ResponseEntity<Acceso> escuchar() throws JOSEException {
        return acceso("oyente-" + UUID.randomUUID(), false);
    }

    @PostMapping("/admin/microfono")
    public ResponseEntity<Acceso> transmitir() throws JOSEException {
        return acceso("locutor-radio1924", true);
    }

    private ResponseEntity<Acceso> acceso(String identidad, boolean publicar) throws JOSEException {
        if (url.isBlank() || clave.isBlank() || secreto.getBytes(UTF_8).length < 32) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Configura LiveKit para el micrófono.");
        }

        var ahora = reloj.instant();
        var permisos = Map.of(
                "roomJoin", true,
                "room", "radio1924",
                "canPublish", publicar,
                "canSubscribe", !publicar,
                "canPublishData", false,
                "canPublishSources", publicar ? List.of("microphone") : List.of()
        );
        var claims = new JWTClaimsSet.Builder()
                .issuer(clave)
                .subject(identidad)
                .notBeforeTime(Date.from(ahora.minusSeconds(5)))
                .expirationTime(Date.from(ahora.plusSeconds(900)))
                .claim("video", permisos)
                .build();

        var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        token.sign(new MACSigner(secreto.getBytes(UTF_8)));

        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Acceso(url, token.serialize()));
    }
}