import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { Cancion } from '../../models/radio';
import { RadioService } from '../../services/radio.service';
import { Router, RouterLink } from '@angular/router';
import { SesionService } from '../../services/sesion.service';
import { urlApi } from '../../api-url';

@Component({
  selector: 'app-admin',
  templateUrl: './admin.html',
  styleUrl: './admin.css',
  imports: [RouterLink]
})
export class Admin implements OnInit {
  readonly radio = inject(RadioService);
  private readonly sesion = inject(SesionService);
  private readonly router = inject(Router);
  readonly token = computed(() => this.sesion.activa()?.token);
  readonly canciones = signal<Cancion[]>([]);
  readonly busqueda = signal('');
  readonly ocupado = signal(false);
  readonly aviso = signal('');
  readonly mostrarSubida = signal(false);
  readonly editando = signal<Cancion | null>(null);
  readonly previa = signal<Cancion | null>(null);
  readonly urlApi = urlApi;
  
  readonly visibles = computed(() => {
    const texto = this.busqueda().trim().toLocaleLowerCase('es');
    return this.canciones().filter(cancion =>
      `${cancion.titulo} ${cancion.artista}`.toLocaleLowerCase('es').includes(texto)
    );
  });

  ngOnInit() {
    if (this.token()) {
      void this.cargarCatalogo();
    }
  }


  

  abrirEditor(cancion: Cancion) {
  this.mostrarSubida.set(false);
  this.editando.set(cancion);
  this.aviso.set('');
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

cerrarFormulario() {
  this.mostrarSubida.set(false);
  this.editando.set(null);
}

async guardar(evento: Event) {
  evento.preventDefault();
  const token = this.token();
  if (!token || this.ocupado()) return;

  const datos = new FormData(evento.currentTarget as HTMLFormElement);
  const portada = datos.get('portada');
  if (portada instanceof File && portada.size === 0) {
    datos.delete('portada');
  }

  const id = this.editando()?.id;
  this.ocupado.set(true);
  this.aviso.set('');

  try {
    const cancion = await firstValueFrom(this.radio.guardar(token, datos, id));
    this.canciones.update(lista => id === undefined
      ? [...lista, cancion]
      : lista.map(item => item.id === id ? cancion : item));

    if (this.previa()?.id === id && id !== undefined) {
      this.previa.set(cancion);
    }

    this.busqueda.set('');
    this.cerrarFormulario();
    this.aviso.set(id === undefined ? 'Canción publicada.' : 'Cambios guardados.');
  } catch (error) {
    this.mostrarError(error, 'No se pudo guardar. Revisa los datos y el formato de los archivos.');
  } finally {
    this.ocupado.set(false);
  }
}

async eliminar(cancion: Cancion) {
  const token = this.token();
  if (!token || this.ocupado() || !window.confirm(`¿Eliminar «${cancion.titulo}» del catálogo y la rotación?`)) {
    return;
  }

  this.ocupado.set(true);
  this.aviso.set('');

  try {
    await firstValueFrom(this.radio.eliminar(token, cancion.id));
    this.canciones.update(lista => lista.filter(item => item.id !== cancion.id));

    if (this.previa()?.id === cancion.id) this.previa.set(null);
    if (this.editando()?.id === cancion.id) this.cerrarFormulario();

    this.aviso.set('Canción eliminada.');
  } catch (error) {
    this.mostrarError(error, 'No se pudo eliminar la canción.');
  } finally {
    this.ocupado.set(false);
  }
}

  tiempo(ms: number): string {
    const total = Math.floor(ms / 1000);
    const minutos = Math.floor(total / 60);
    const segundos = String(total % 60).padStart(2, '0');
    return `${minutos}:${segundos}`;
  }

  private async cargarCatalogo() {
    const token = this.token();
    if (!token) return;

    this.ocupado.set(true);
    try {
      this.canciones.set(await firstValueFrom(this.radio.catalogo(token)));
    } catch (error) {
      this.mostrarError(error, 'No se pudo cargar el catálogo.');
    } finally {
      this.ocupado.set(false);
    }
  }

  private mostrarError(error: unknown, mensaje: string) {
    if (error instanceof HttpErrorResponse && (error.status === 401 || error.status === 403)) {
      this.sesion.salir();
void this.router.navigateByUrl('/login');
      return;
    }
    this.aviso.set(mensaje);
  }
}