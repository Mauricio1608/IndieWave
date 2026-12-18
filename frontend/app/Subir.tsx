import { useRef, useState, FormEvent } from "react";
import { Plus, X } from "lucide-react";
import type { Cancion } from "./page";

export default function Subir({ agregar }: { agregar: (c: Cancion) => void }) {
  const dialogo = useRef<HTMLDialogElement>(null);
  const [error, setError] = useState("");
  const [ocupado, setOcupado] = useState(false);

  async function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    const datos = new FormData(form);
    const archivo = datos.get("archivo") as File;
    if (archivo.size > 16 * 1024 * 1024)
      return setError("El archivo supera los 16 MB.");
    const clave = String(datos.get("clave"));
    datos.delete("clave");
    setError("");
    setOcupado(true);
    try {
      const r = await fetch("/api/canciones", {
        method: "POST",
        body: datos,
        headers: { "X-Admin-Key": clave },
      });
      if (r.status === 403)
        return setError(
          "Clave incorrecta o subidas desactivadas. Revisa ADMIN_KEY en el servidor.",
        );
      if (!r.ok)
        return setError(
          "Revisa el título, el artista y el MP3. Debe durar entre un segundo y una hora.",
        );
      agregar(await r.json());
      form.reset();
      dialogo.current?.close();
    } catch {
      setError("No se pudo conectar con la radio.");
    } finally {
      setOcupado(false);
    }
  }

  return (
    <>
      <button className="pill" onClick={() => dialogo.current?.showModal()}>
        <Plus size={18} />
        Subir MP3
      </button>
      <dialog
        ref={dialogo}
        aria-label="Subir canción"
        onClose={() => setError("")}
      >
        <form onSubmit={enviar}>
          <div className="line">
            <h2>Subir canción</h2>
            <button
              type="button"
              aria-label="Cerrar"
              onClick={() => dialogo.current?.close()}
            >
              <X />
            </button>
          </div>
          <p>
            Se añadirá al catálogo y a la rotación de la radio. Usa solo música
            que tengas permiso de compartir.
          </p>
          <label>
            Archivo MP3 · hasta 16 MB
            <input
              required
              name="archivo"
              type="file"
              accept="audio/mpeg,.mp3"
            />
          </label>
          <label>
            Título
            <input required name="titulo" maxLength={100} />
          </label>
          <label>
            Artista
            <input required name="artista" maxLength={100} />
          </label>
          <label>
            Clave de administrador
            <input required name="clave" type="password" autoComplete="off" />
          </label>
          {error && <p role="alert">{error}</p>}
          <button disabled={ocupado} className="pill red">
            {ocupado ? "Subiendo…" : "Añadir a la radio"}
          </button>
        </form>
      </dialog>
    </>
  );
}
