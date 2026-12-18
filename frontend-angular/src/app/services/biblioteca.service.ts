import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Cancion } from '../models/radio';
import { SesionService } from './sesion.service';

@Injectable({ providedIn: 'root' })
export class BibliotecaService {
  private readonly http = inject(HttpClient);
  private readonly sesion = inject(SesionService);

  listar() {
    return this.http.get<Cancion[]>('/api/biblioteca', this.opciones());
  }

  guardar(id: number) {
    return this.http.post<void>(`/api/biblioteca/${id}`, null, this.opciones());
  }

  quitar(id: number) {
    return this.http.delete<void>(`/api/biblioteca/${id}`, this.opciones());
  }

  private opciones() {
    return { headers: { Authorization: `Bearer ${this.sesion.activa()?.token ?? ''}` } };
  }
}