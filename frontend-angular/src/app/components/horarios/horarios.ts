import { DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal, DestroyRef } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Cancion } from '../../models/radio';
import { Bloque, ParrillaService, PistaBloque, hora } from '../../services/parrilla.service';
import { RadioService } from '../../services/radio.service';
import { SesionService } from '../../services/sesion.service';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { EMPTY, catchError, exhaustMap, firstValueFrom, timer } from 'rxjs';

@Component({
  selector: 'app-horarios',
  imports: [FormsModule, RouterLink, DecimalPipe],
  templateUrl: './horarios.html',
  styleUrl: '../admin/admin.css'
})
export class Horarios implements OnInit {
  private readonly parrilla = inject(ParrillaService);
  private readonly radio = inject(RadioService);
  private readonly sesion = inject(SesionService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
readonly idActivo = signal<number | null>(null);
  readonly bloques = signal<Bloque[]>([]);
  readonly catalogo = signal<Cancion[]>([]);
  readonly pistas = signal<PistaBloque[]>([]);
  readonly ocupado = signal(false);
  readonly aviso = signal('');
  readonly hora = hora;
  readonly duracion = computed(() =>
    this.pistas().reduce((total, pista) => total + (this.tema(pista.cancionId)?.duracionMs ?? 0), 0)
  );

  id: number | null = null;
  nombre = '';
  inicio = '14:00';
  fin = '16:00';

  async ngOnInit() {
    const token = this.sesion.activa()?.token;
    if (!token) return;
    timer(0, 3000).pipe(
  exhaustMap(() => this.parrilla.activo().pipe(catchError(() => EMPTY))),
  takeUntilDestroyed(this.destroyRef)
).subscribe(activo => this.idActivo.set(activo.id));

    this.ocupado.set(true);
    try {
      const [catalogo, bloques] = await Promise.all([
        firstValueFrom(this.radio.catalogo(token)),
        firstValueFrom(this.parrilla.bloques())
      ]);
      this.catalogo.set(catalogo);
      this.bloques.set(bloques);
    } catch (error) {
      this.error(error);
    } finally {
      this.ocupado.set(false);
    }
  }

  tema(id: number) {
    return this.catalogo().find(c => c.id === id);
  }

  agregar(valor: string, locucion: boolean) {
    const id = Number(valor);
    if (this.tema(id)) {
      this.pistas.update(pistas => [...pistas, { cancionId: id, locucion }]);
    }
  }

  mover(indice: number, delta: number) {
    const destino = indice + delta;
    if (destino < 0 || destino >= this.pistas().length) return;

    const pistas = [...this.pistas()];
    [pistas[indice], pistas[destino]] = [pistas[destino], pistas[indice]];
    this.pistas.set(pistas);
  }

  quitar(indice: number) {
    this.pistas.update(pistas => pistas.filter((_, i) => i !== indice));
  }

  editar(bloque: Bloque) {
    this.id = bloque.horario.id;
    this.nombre = bloque.horario.nombre;
    this.inicio = hora(bloque.horario.inicio);
    this.fin = hora(bloque.horario.fin);
    this.pistas.set(bloque.pistas);
    this.aviso.set('');
  }

  nuevo() {
    this.id = null;
    this.nombre = '';
    this.inicio = '14:00';
    this.fin = '16:00';
    this.pistas.set([]);
  }

  async guardar() {
    if (this.ocupado()) return;

    this.ocupado.set(true);
    try {
      await firstValueFrom(this.parrilla.guardar({
        nombre: this.nombre.trim(),
        inicio: this.minutos(this.inicio),
        fin: this.minutos(this.fin),
        pistas: this.pistas()
      }, this.id));

      this.bloques.set(await firstValueFrom(this.parrilla.bloques()));
      this.nuevo();
      this.aviso.set('Bloque publicado.');
    } catch (error) {
      this.error(error);
    } finally {
      this.ocupado.set(false);
    }
  }

  async eliminar(bloque: Bloque) {
    if (this.ocupado() || !window.confirm(`¿Quitar «${bloque.horario.nombre}» de la programación?`)) return;

    this.ocupado.set(true);
    try {
      await firstValueFrom(this.parrilla.eliminar(bloque.horario.id));
      this.bloques.update(lista => lista.filter(item => item.horario.id !== bloque.horario.id));
      if (this.id === bloque.horario.id) this.nuevo();
      this.aviso.set('Bloque eliminado.');
    } catch (error) {
      this.error(error);
    } finally {
      this.ocupado.set(false);
    }
  }

  private minutos(valor: string) {
    const [horas, minutos] = valor.split(':').map(Number);
    return horas * 60 + minutos;
  }

  async activar(id: number) {
  if (this.ocupado()) return;
  this.ocupado.set(true);

  try {
    const activo = await firstValueFrom(this.parrilla.activar(id));
    this.idActivo.set(activo.id);
    this.aviso.set('Bloque al aire.');
  } catch (error) {
    if (error instanceof HttpErrorResponse && error.status === 409) {
      this.aviso.set('Puedes activar el bloque dentro de su horario y si contiene pistas.');
    } else {
      this.error(error);
    }
  } finally {
    this.ocupado.set(false);
  }
}

async volverARotacion() {
  if (this.ocupado()) return;
  this.ocupado.set(true);

  try {
    await firstValueFrom(this.parrilla.detener());
    this.idActivo.set(null);
    this.aviso.set('Rotación habitual al aire.');
  } catch (error) {
    this.error(error);
  } finally {
    this.ocupado.set(false);
  }
}

  private error(error: unknown) {
    if (error instanceof HttpErrorResponse && error.status === 401) {
      this.sesion.salir();
      void this.router.navigateByUrl('/login');
      return;
    }

    this.aviso.set(error instanceof HttpErrorResponse && error.status === 409
      ? 'Ese horario se superpone con otro bloque.'
      : 'Revisa las horas y las pistas. El bloque debe tener al menos una pista y horas distintas.');
  }
}