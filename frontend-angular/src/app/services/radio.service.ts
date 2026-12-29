import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Cancion, Emision } from '../models/radio';
import { urlApi } from '../api-url';

@Injectable({ providedIn: 'root' })
export class RadioService {
  private readonly http = inject(HttpClient);


  catalogo(token: string) {
    return this.http.get<Cancion[]>('/api/canciones', {
      headers: { Authorization: `Bearer ${token}` }
    });
  }

  guardar(token: string, datos: FormData, id?: number) {
  const opciones = { headers: { Authorization: `Bearer ${token}` } };

  if (id === undefined) {
    return this.http.post<Cancion>('/api/canciones', datos, opciones);
  }

  return this.http.patch<Cancion>(`/api/canciones/${id}`, datos, opciones);
}

eliminar(token: string, id: number) {
  return this.http.delete<void>(`/api/canciones/${id}`, {
    headers: { Authorization: `Bearer ${token}` }
  });
}

  directo() {
    return this.http.get<Emision>('/api/radio');
  }

  audio(id: number): string {
  return urlApi(`/api/canciones/${id}/audio`);
}
}