import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { SesionService } from './sesion.service';

export interface BloqueActivo {
  id: number | null;
  finMs: number;
}

export interface Horario {
  id: number;
  nombre: string;
  inicio: number;
  fin: number;
}

export interface PistaBloque {
  cancionId: number;
  locucion: boolean;
}

export interface Bloque {
  horario: Horario;
  pistas: PistaBloque[];
}

export type NuevoBloque = Omit<Horario, 'id'> & { pistas: PistaBloque[] };

export function hora(minutos: number): string {
  const horas = Math.floor(minutos / 60);
  const resto = minutos % 60;
  return `${String(horas).padStart(2, '0')}:${String(resto).padStart(2, '0')}`;
}

@Injectable({ providedIn: 'root' })
export class ParrillaService {
  private readonly http = inject(HttpClient);
  private readonly sesion = inject(SesionService);
  private readonly ruta = '/api/admin/bloques';

  horarios() {
    return this.http.get<Horario[]>('/api/programacion');
  }

  bloques() {
    return this.http.get<Bloque[]>(this.ruta, this.opciones());
  }

  guardar(datos: NuevoBloque, id: number | null) {
    return id === null
      ? this.http.post<void>(this.ruta, datos, this.opciones())
      : this.http.patch<void>(`${this.ruta}/${id}`, datos, this.opciones());
  }

  activo() {
    return this.http.get<BloqueActivo>(`${this.ruta}/activo`, this.opciones());
  }

  activar(id: number) {
    return this.http.post<BloqueActivo>(`${this.ruta}/${id}/activar`, null, this.opciones());
  }

  detener() {
    return this.http.delete<void>(`${this.ruta}/activo`, this.opciones());
  }

  eliminar(id: number) {
    return this.http.delete<void>(`${this.ruta}/${id}`, this.opciones());
  }

  private opciones() {
    return { headers: { Authorization: `Bearer ${this.sesion.activa()?.token ?? ''}` } };
  }
}