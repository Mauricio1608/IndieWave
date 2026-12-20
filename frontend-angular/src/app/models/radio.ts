export interface Cancion {
  id: number;
  titulo: string;
  artista: string;
  duracionMs: number;
  portadaUrl: string | null;
}

export interface Emision {
  cancion: Cancion;
  posicionMs: number;
  bloque: string | null;
  locucion: boolean;
}