package pe.indiewave.entities;

import jakarta.persistence.*;

@Entity
public class Cancion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String titulo;
    @Column(nullable = false)
    private String artista;
    @Column(nullable = false, unique = true)
    private String archivo;
    private long duracionMs;
    private String portada;

    protected Cancion() {}

    public Cancion(String titulo, String artista, String archivo, long duracionMs) {
        this.titulo = titulo;
        this.artista = artista;
        this.archivo = archivo;
        this.duracionMs = duracionMs;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getArtista() { return artista; }
    public String getArchivo() { return archivo; }
    public long getDuracionMs() { return duracionMs; }
    public String getPortada() {
        return portada;
    }

    public void editar(String titulo, String artista, String portada) {
        this.titulo = titulo;
        this.artista = artista;
        if (portada != null) {
            this.portada = portada;
        }
    }
}
