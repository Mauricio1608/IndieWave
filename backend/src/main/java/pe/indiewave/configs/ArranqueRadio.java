package pe.indiewave.configs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pe.indiewave.servicesimplements.ProgramacionService;

import java.io.IOException;

@Component
public class ArranqueRadio implements ApplicationRunner {
    private final ProgramacionService programacion;
    private final boolean demos;

    public ArranqueRadio(ProgramacionService programacion, @Value("${radio.demos}") boolean demos) {
        this.programacion = programacion;
        this.demos = demos;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        programacion.inicializar(demos);
    }
}
