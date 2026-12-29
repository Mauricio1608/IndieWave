import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { Cancion } from '../../models/radio';
import { BibliotecaService } from '../../services/biblioteca.service';
import { RadioService } from '../../services/radio.service';
import { SesionService } from '../../services/sesion.service';
import { urlApi } from '../../api-url';

@Component({
  selector: 'app-biblioteca',
  imports: [RouterLink],
  templateUrl: './biblioteca.html'
})
export class Biblioteca implements OnInit {
  private readonly biblioteca = inject(BibliotecaService);
  readonly sesion = inject(SesionService);
  readonly radio = inject(RadioService);
  readonly urlApi = urlApi;

  readonly canciones = signal<Cancion[]>([]);
  readonly seleccion = signal<Cancion | null>(null);
  readonly ocupado = signal(false);
  readonly aviso = signal('');

  async ngOnInit() {
    if (!this.sesion.esOyente()) return;

    this.ocupado.set(true);
    try {
      this.canciones.set(await firstValueFrom(this.biblioteca.listar()));
    } catch (error) {
      this.mostrarError(error);
    } finally {
      this.ocupado.set(false);
    }
  }

  async quitar(id: number) {
    if (this.ocupado()) return;

    this.ocupado.set(true);
    this.aviso.set('');
    try {
      await firstValueFrom(this.biblioteca.quitar(id));
      this.canciones.update(lista => lista.filter(cancion => cancion.id !== id));
      if (this.seleccion()?.id === id) this.seleccion.set(null);
    } catch (error) {
      this.mostrarError(error);
    } finally {
      this.ocupado.set(false);
    }
  }

  private mostrarError(error: unknown) {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      this.sesion.salir();
      return;
    }
    this.aviso.set('No se pudo actualizar tu biblioteca.');
  }
}