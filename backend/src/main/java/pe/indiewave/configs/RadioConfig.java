package pe.indiewave.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class RadioConfig {
    @Bean
    Clock reloj() {
        return Clock.systemUTC();
    }
}
