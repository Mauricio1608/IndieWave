package pe.indiewave.securities;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import pe.indiewave.configs.SeguridadProperties;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import pe.indiewave.repositories.OyenteRepository;
import java.util.Locale;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;

@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(SeguridadProperties.class)
public class SecurityConfig {
    private static final String[] LECTURA_PUBLICA = {
            "/api/radio", "/api/canciones/*/audio", "/api/canciones/*/portada", "/api/programacion", "/api/microfono/escuchar"
    };
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, SeguridadProperties propiedades,
                                            Environment ambiente) throws Exception {
        var autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("roles");
        autoridades.setAuthorityPrefix("");
        var conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(autoridades);

        http.cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(acceso -> acceso
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/api/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/canciones").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.HEAD, "/api/canciones").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, LECTURA_PUBLICA).permitAll()
                        .requestMatchers(HttpMethod.HEAD, LECTURA_PUBLICA).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro").permitAll()
                        .requestMatchers("/api/biblioteca", "/api/biblioteca/**").hasRole("OYENTE")
                        .requestMatchers(HttpMethod.POST, "/api/canciones").authenticated()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.PATCH, "/api/canciones/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/canciones/*").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(jwt -> jwt.jwt(config -> config.jwtAuthenticationConverter(conversor)));

        if (!ambiente.acceptsProfiles(Profiles.of("prod")) && !propiedades.claveLocal().isBlank()) {
            http.addFilterAfter(new FiltroClaveLocal(propiedades.claveLocal()), BearerTokenAuthenticationFilter.class);
        }

        return http.build();
    }

    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(SeguridadProperties propiedades,
                                                OyenteRepository oyentes, BCryptPasswordEncoder encoder) {
        UserDetails administrador = crearAdministrador(propiedades, encoder);

        var proveedor = new DaoAuthenticationProvider(nombre -> {
            if (administrador != null && administrador.getUsername().equalsIgnoreCase(nombre)) {
                return User.withUserDetails(administrador).build();
            }

            String correo = nombre.strip().toLowerCase(Locale.ROOT);
            String clave = oyentes.clave(correo)
                    .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada."));

            return User.withUsername(correo).password(clave).roles("OYENTE").build();
        });

        proveedor.setPasswordEncoder(encoder);
        return new ProviderManager(proveedor);
    }

    private UserDetails crearAdministrador(SeguridadProperties propiedades, BCryptPasswordEncoder encoder) {
        if (!propiedades.tieneAdministrador()) {
            return null;
        }
        if (propiedades.contrasena().getBytes(UTF_8).length > 72) {
            throw new IllegalStateException("ADMIN_PASSWORD admite hasta 72 bytes con BCrypt.");
        }

        return User.withUsername(propiedades.usuario())
                .password(encoder.encode(propiedades.contrasena()))
                .roles("ADMIN")
                .build();
    }

    @Bean
    SecretKey claveFirma(SeguridadProperties propiedades) {
        byte[] bytes;
        if (propiedades.secretoJwt().isBlank()) {
            if (propiedades.tieneAdministrador()) {
                throw new IllegalStateException("Configura JWT_SECRET antes de habilitar el inicio de sesión.");
            }
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            try {
                bytes = Base64.getDecoder().decode(propiedades.secretoJwt());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("JWT_SECRET debe estar codificado en Base64.");
            }
            if (bytes.length < 32) {
                throw new IllegalStateException("JWT_SECRET debe contener al menos 32 bytes.");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey claveFirma) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveFirma));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey claveFirma) {
        var decoder = NimbusJwtDecoder.withSecretKey(claveFirma).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(JwtTokenService.EMISOR));
        return decoder;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(SeguridadProperties propiedades) {
        var configuracion = new CorsConfiguration();
        configuracion.setAllowedOrigins(propiedades.origenesCors().stream()
                .map(String::strip).filter(s -> !s.isEmpty()).toList());
        configuracion.setAllowedMethods(List.of("GET", "HEAD", "POST", "PATCH", "DELETE", "OPTIONS"));
        configuracion.setAllowedHeaders(List.of("Authorization", "Content-Type", "Range", "X-Admin-Key"));
        configuracion.setExposedHeaders(List.of("Accept-Ranges", "Content-Range", "Content-Length"));

        var rutas = new UrlBasedCorsConfigurationSource();
        rutas.registerCorsConfiguration("/api/**", configuracion);
        return rutas;
    }
}
