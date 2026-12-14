package pe.indiewave.servicesimplements;

import pe.indiewave.entities.Cancion;
import pe.indiewave.servicesinterfaces.IAlmacenAudio;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Random;
import static java.lang.Math.*;
import static java.nio.ByteOrder.LITTLE_ENDIAN;

// Tres bucles instrumentales originales. PCM mono de 16 bits.
final class PistasDemo {
    private static final int HZ = 22050;
    private static final int[] MELODIA = {12, 7, 14, 16, 19, 14, 7, 11, 4, 7, 12, 16, 11, 7, 2, 4};

    static List<Cancion> generar(IAlmacenAudio almacen) throws IOException {
        return List.of(
            grabar(almacen, "Luz de tribuna", 110, 600, new int[]{0, 5, 9, 7}),
            grabar(almacen, "Costa Verde", 98, 500, new int[]{9, 5, 0, 7}),
            grabar(almacen, "Último paradero", 130.81, 750, new int[]{5, 7, 0, 9})
        );
    }

    private static Cancion grabar(IAlmacenAudio almacen, String nombre, double base, int pulso, int[] acordes)
            throws IOException {
        int ms = 64 * pulso;
        int bytes = 2 * (HZ * ms / 1000);
        ByteBuffer wav = ByteBuffer.allocate(bytes + 44).order(LITTLE_ENDIAN);
        wav.put("RIFF".getBytes()).putInt(bytes + 36).put("WAVEfmt ".getBytes()).putInt(16)
           .putShort((short) 1).putShort((short) 1).putInt(HZ).putInt(HZ * 2)
           .putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(bytes);
        Random ruido = new Random(pulso);
        for (int i = 0; i < bytes / 2; i++) {
            double beat = i * 1000.0 / (HZ * pulso);
            int b = (int) beat;
            double t = beat - b;
            double s = t * pulso / 1000;
            double semicorchea = (beat * 2) % 1;
            double bajo = base * pow(2, acordes[(b / 4) % 4] / 12.0);
            double nota = base * 2 * pow(2, MELODIA[(int)(beat * 2) % 16] / 12.0);
            double v = 0.24 * sin(PI * bajo * s) * sin(PI * t);
            v += 0.15 * sin(2 * PI * nota * semicorchea * pulso / 2000) * exp(-4 * semicorchea);
            v += 0.09 * sin(2 * PI * 3 * bajo * s) * sin(PI * t);
            if (b % 2 == 0) v += 0.32 * sin(300 * s + 8 * (1 - exp(-55 * s))) * exp(-16 * s);
            v += (ruido.nextDouble() - 0.5) * (b % 2 == 1 && t < 0.5 ? 0.32 : 0.12) * exp(-15 * semicorchea);
            wav.putShort((short) (v * 30000));
        }
        String archivo = "demo-" + pulso + ".wav";
        almacen.guardar(archivo, new ByteArrayInputStream(wav.array()));
        return new Cancion(nombre, "IndieWave", archivo, ms);
    }
}
