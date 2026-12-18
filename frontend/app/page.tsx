"use client";
import { useEffect, useRef, useState } from "react";
import {
  AudioLines,
  Headphones,
  Pause,
  Play,
  Radio,
  Search,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
} from "lucide-react";
import Portada from "./Portada";
import Subir from "./Subir";

export type Cancion = {
  id: number;
  titulo: string;
  artista: string;
  duracionMs: number;
};
type Emision = { cancion: Cancion; posicionMs: number };
const reloj = (s: number) =>
  Math.floor(s / 60) + ":" + String(Math.floor(s % 60)).padStart(2, "0");
const normalizar = (s: string) =>
  s
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

export default function Inicio() {
  const audio = useRef<HTMLAudioElement>(null);
  const solicitud = useRef(0);
  const [lista, setLista] = useState<Cancion[]>([]);
  const [actual, setActual] = useState<Cancion>();
  const [vivo, setVivo] = useState(true);
  const [suena, setSuena] = useState(false);
  const [pos, setPos] = useState(0);
  const [vol, setVol] = useState(0.75);
  const [silencio, setSilencio] = useState(false);
  const [texto, setTexto] = useState("");
  const [aviso, setAviso] = useState("");
  const [cargando, setCargando] = useState(true);

  async function catalogo() {
    try {
      const r = await fetch("/api/canciones", { cache: "no-store" });
      if (!r.ok) throw Error();
      setLista(await r.json());
    } catch {
      setAviso("No se pudo conectar con el catálogo. Revisa el servidor.");
    } finally {
      setCargando(false);
    }
  }

  function cargar(c: Cancion, segundo: number, iniciar: boolean) {
    const a = audio.current!;
    const ruta = "/api/canciones/" + c.id + "/audio";
    if (a.getAttribute("src") !== ruta || a.error) a.src = ruta;
    if (a.paused || Math.abs(a.currentTime - segundo) > 0.8)
      a.currentTime = segundo;
    setActual(c);
    setPos(segundo);
    setAviso("");
    if (iniciar)
      a.play().catch((e) => {
        if (e.name !== "AbortError")
          setAviso(
            "No pudimos iniciar el audio. Prueba de nuevo con Reproducir.",
          );
      });
  }

  async function directo(iniciar = true) {
    const id = ++solicitud.current;
    const antes = performance.now();
    try {
      const r = await fetch("/api/radio", { cache: "no-store" });
      if (id !== solicitud.current || !audio.current) return;
      if (r.status === 404) {
        setVivo(true);
        return;
      }
      if (!r.ok) throw Error();
      const d: Emision = await r.json();
      if (id !== solicitud.current || !audio.current) return;
      setVivo(true);
      cargar(
        d.cancion,
        (d.posicionMs + (performance.now() - antes) / 2) / 1000,
        iniciar,
      );
    } catch {
      if (id === solicitud.current)
        setAviso("Se perdió la señal. Comprueba que el servidor esté activo.");
    }
  }

  useEffect(() => {
    audio.current!.volume = 0.75;
    catalogo();
    return () => {
      solicitud.current++;
    };
  }, []);
  useEffect(() => {
    if (!vivo) return;
    directo(suena);
    const refrescar = () => {
      if (!document.hidden) directo(suena);
    };
    const timer = setInterval(refrescar, 10000);
    document.addEventListener("visibilitychange", refrescar);
    return () => {
      clearInterval(timer);
      document.removeEventListener("visibilitychange", refrescar);
    };
  }, [vivo, suena]);
  useEffect(() => {
    const timer = setInterval(catalogo, 30000);
    return () => clearInterval(timer);
  }, []);

  function elegir(c: Cancion) {
    solicitud.current++;
    setVivo(false);
    cargar(c, 0, true);
  }
  function mover(delta: number) {
    if (!lista.length) return;
    const indice = lista.findIndex((c) => c.id === actual?.id);
    elegir(lista[(indice + delta + lista.length) % lista.length]);
  }
  function alternar() {
    if (!audio.current!.paused) {
      solicitud.current++;
      audio.current!.pause();
    } else if (vivo) directo();
    else if (actual) cargar(actual, audio.current!.currentTime, true);
  }
  const duracion = (actual?.duracionMs ?? 0) / 1000;
  const filtrada = lista.filter((c) =>
    normalizar(c.titulo + " " + c.artista).includes(normalizar(texto.trim())),
  );
  const Boton = suena ? Pause : Play;

  return (
    <main>
      <audio
        ref={audio}
        preload="metadata"
        onPlaying={() => setSuena(true)}
        onPause={(e) => {
          if (!e.currentTarget.ended) setSuena(false);
        }}
        onTimeUpdate={(e) => setPos(e.currentTarget.currentTime)}
        onError={() => {
          setSuena(false);
          setAviso(
            "Audio no disponible. Elige otra canción o vuelve a intentarlo.",
          );
        }}
        onEnded={() => (vivo ? directo() : mover(1))}
      />
      <header className="line">
        <div className="marca">
          <AudioLines size={39} strokeWidth={3} />
          IndieWave
        </div>
        <Subir
          agregar={(c) => {
            setLista((prev) => [...prev.filter((x) => x.id !== c.id), c]);
            if (!actual) directo(false);
          }}
        />
      </header>
      <section className="player" aria-label="Reproductor">
        <div className="disco">
          <div className={"vinilo " + (suena ? "gira" : "")} />
          <Portada id={actual?.id || 1} />
        </div>
        <div className="panel">
          <div className="line modo">
            {vivo ? (
              <span className="etiqueta">
                <i /> EN VIVO
              </span>
            ) : (
              <span className="etiqueta">
                <Headphones size={15} /> A DEMANDA
              </span>
            )}
            {vivo ? (
              <span className="radio">
                <Radio size={18} /> Radio IndieWave
              </span>
            ) : (
              <button className="radio" onClick={() => directo()}>
                <Radio size={18} /> Volver al vivo
              </button>
            )}
          </div>
          <h1>
            {actual?.titulo || (cargando ? "Sintonizando…" : "Sin canciones")}
          </h1>
          <p className="artista">{actual?.artista || "IndieWave"}</p>
          <div className="onda">
            {Array.from({ length: 86 }, (_, i) => (
              <i
                key={i}
                style={{
                  height:
                    Math.round(
                      12 +
                        75 * Math.abs(Math.cos(i * 0.14) * Math.sin(i * 3.78)) +
                        10 * Math.cos(i * 9),
                    ) + "%",
                  background:
                    i / 86 < pos / duracion ? "var(--rojo)" : undefined,
                }}
              />
            ))}
            {!vivo && (
              <input
                aria-label="Posición"
                type="range"
                min={0}
                max={duracion}
                step={0.1}
                value={pos}
                onChange={(e) => {
                  audio.current!.currentTime = Number(e.target.value);
                  setPos(Number(e.target.value));
                }}
              />
            )}
          </div>
          <div className="line tiempo">
            <span>{reloj(pos)}</span>
            <span>{reloj(duracion)}</span>
          </div>
          <div className="controles">
            {!vivo && (
              <button aria-label="Anterior" onClick={() => mover(-1)}>
                <SkipBack fill="currentColor" />
              </button>
            )}
            <button
              disabled={!actual}
              className={"play red " + (vivo ? "ancho" : "")}
              aria-label={suena ? "Pausar" : "Reproducir"}
              onClick={alternar}
            >
              <Boton size={22} fill="currentColor" />
              {vivo && (suena ? "Pausar" : "Escuchar radio")}
            </button>
            {!vivo && (
              <button aria-label="Siguiente" onClick={() => mover(1)}>
                <SkipForward fill="currentColor" />
              </button>
            )}
            <div className="volumen">
              <button
                aria-label={silencio ? "Activar sonido" : "Silenciar"}
                onClick={() => {
                  audio.current!.muted = !silencio;
                  setSilencio(!silencio);
                }}
              >
                {silencio || vol === 0 ? <VolumeX /> : <Volume2 />}
              </button>
              <input
                aria-label="Volumen"
                type="range"
                min={0}
                max={1}
                step={0.01}
                value={silencio ? 0 : vol}
                onChange={(e) => {
                  audio.current!.volume = Number(e.target.value);
                  audio.current!.muted = false;
                  setSilencio(false);
                  setVol(Number(e.target.value));
                }}
              />
            </div>
          </div>
        </div>
      </section>
      {aviso && (
        <p role="alert">
          {aviso}{" "}
          <button
            onClick={() => {
              setAviso("");
              catalogo();
              directo();
            }}
          >
            Reintentar
          </button>
        </p>
      )}
      <section aria-label="Catálogo">
        <div className="line catalogo">
          <h2>Catálogo</h2>
          <label className="buscar">
            <Search size={18} />
            <input
              type="search"
              aria-label="Buscar"
              placeholder="Buscar música"
              value={texto}
              onChange={(e) => setTexto(e.target.value)}
            />
          </label>
        </div>
        {filtrada.map((c) => {
          const activa = actual?.id === c.id;
          const Icono = activa && suena && !vivo ? Pause : Play;
          return (
            <button
              className={"tema " + (activa ? "activo" : "")}
              key={c.id}
              onClick={() => (activa && !vivo ? alternar() : elegir(c))}
            >
              <Portada id={c.id} />
              <span className="datos">
                <strong>{c.titulo}</strong>
                <small>{c.artista}</small>
              </span>
              {activa && <AudioLines className="ondas" size={20} />}
              <span className="duracion">{reloj(c.duracionMs / 1000)}</span>
              <Icono size={17} fill="currentColor" />
            </button>
          );
        })}
        {!filtrada.length && !cargando && (
          <p>
            {lista.length
              ? "No se encontraron canciones."
              : "Sube un MP3 para iniciar la radio."}
          </p>
        )}
      </section>
    </main>
  );
}
