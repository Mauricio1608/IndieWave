package pe.indiewave.servicesimplements;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import pe.indiewave.servicesinterfaces.IAlmacenAudio;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.Duration;

@Service
@ConditionalOnProperty(name = "radio.almacen", havingValue = "supabase")
public class AlmacenAudioSupabase implements IAlmacenAudio {
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final String base;
    private final String bucket;
    private final String clave;

    public AlmacenAudioSupabase(@Value("${supabase.url}") String url,
                                @Value("${supabase.bucket:radio1924}") String bucket,
                                @Value("${supabase.secret}") String clave) {
        this.base = url.strip().replaceAll("/+$", "") + "/storage/v1/object";
        this.bucket = segmento(bucket);
        this.clave = clave.strip();
    }

    @Override
    public void guardar(String nombre, InputStream contenido) throws IOException {
        var temporal = Files.createTempFile("radio-storage-", ".tmp");
        try {
            Files.copy(contenido, temporal, StandardCopyOption.REPLACE_EXISTING);
            var solicitud = peticion(base + "/" + bucket + "/" + segmento(nombre))
                    .header("Content-Type", tipo(nombre))
                    .POST(HttpRequest.BodyPublishers.ofFile(temporal)).build();
            enviar(solicitud);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    @Override
    public Resource obtener(String nombre) {
        try {
            return new UrlResource(URI.create(base + "/public/" + bucket + "/" + segmento(nombre)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void eliminar(String nombre) throws IOException {
        String cuerpo = "{\"prefixes\":[\"" + segmento(nombre) + "\"]}";
        var solicitud = peticion(base + "/" + bucket)
                .header("Content-Type", "application/json")
                .method("DELETE", HttpRequest.BodyPublishers.ofString(cuerpo)).build();
        enviar(solicitud);
    }

    private HttpRequest.Builder peticion(String url) {
        var builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(45))
                .header("apikey", clave);
        if (!clave.startsWith("sb_secret_")) {
            builder.header("Authorization", "Bearer " + clave);
        }
        return builder;
    }

    private void enviar(HttpRequest solicitud) throws IOException {
        try {
            int estado = cliente.send(solicitud, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (estado < 200 || estado >= 300) {
                throw new IOException("Supabase Storage respondió HTTP " + estado + ".");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Operación de almacenamiento interrumpida.", e);
        }
    }

    private static String segmento(String valor) {
        if (!valor.matches("[A-Za-z0-9_-][A-Za-z0-9._-]*")) {
            throw new IllegalArgumentException("Nombre de archivo o bucket inválido.");
        }
        return valor;
    }

    private static String tipo(String nombre) {
        if (nombre.endsWith(".png")) return "image/png";
        if (nombre.endsWith(".jpg")) return "image/jpeg";
        return nombre.endsWith(".wav") ? "audio/wav" : "audio/mpeg";
    }
}