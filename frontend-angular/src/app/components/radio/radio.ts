import {
  Component, DestroyRef, ElementRef, OnInit, ViewChild, inject, signal, effect
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Cancion, Emision } from '../../models/radio';
import { RadioService } from '../../services/radio.service';
import { HttpErrorResponse } from '@angular/common/http';
import { EMPTY, Subject, catchError, exhaustMap, merge, of, timer, firstValueFrom } from 'rxjs';
import { ActivatedRoute, Router } from '@angular/router';
import { BibliotecaService } from '../../services/biblioteca.service';
import { SesionService } from '../../services/sesion.service';
import { Horario, ParrillaService, hora } from '../../services/parrilla.service';
import { MicrofonoService } from '../../services/microfono.service';
import { urlApi } from '../../api-url';

@Component({
  selector: 'app-radio',
  templateUrl: './radio.html'
})
export class Radio implements OnInit {
  private readonly api = inject(RadioService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ruta = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly biblioteca = inject(BibliotecaService);
  private readonly parrilla = inject(ParrillaService);
  readonly horarios = signal<Horario[]>([]);
  readonly hora = hora;
  readonly sesion = inject(SesionService);
  readonly urlApi = urlApi;
  readonly guardadas = signal(new Set<number>());
  readonly guardando = signal(false);
  readonly avisoBiblioteca = signal('');
  private recibidaEn = 0;
  private pistaCargada: number | null = null;
  private readonly finDeAudio = new Subject<void>();

  @ViewChild('audio', { static: true })
  private audioRef!: ElementRef<HTMLAudioElement>;

  readonly emision = signal<Emision | null>(null);
  readonly sintonizada = signal(false);
  readonly aviso = signal('');

    readonly barras = [
    18, 68, 46, 56, 28, 35, 52, 25, 33, 48, 68, 44, 22, 58, 33, 50,
    27, 63, 40, 31, 50, 26, 42, 64, 36, 54, 25, 39, 62, 45, 30, 56,
    22, 66, 38, 50, 28, 43, 58, 29, 37, 59, 33, 47, 25, 62, 44, 33
  ];
  readonly microfono = inject(MicrofonoService);
readonly nivel = signal(1);
private bloqueCargado: string | null = null;

@ViewChild('voz', { static: true })
private vozRef!: ElementRef<HTMLAudioElement>;

constructor() {
  effect(() => this.ajustarVolumen(this.nivel(), this.microfono.vozAlAire()));
  this.destroyRef.onDestroy(() => void this.microfono.dejarEscucha());
}

private ajustarVolumen(nivel: number, vozAlAire: boolean) {
  if (this.audioRef) this.audioRef.nativeElement.volume = nivel * (vozAlAire ? 0.3 : 1);
  if (this.vozRef) this.vozRef.nativeElement.volume = nivel;
}

  ngOnInit() {
    timer(0, 30000).pipe(
  exhaustMap(() => this.parrilla.horarios().pipe(catchError(() => EMPTY))),
  takeUntilDestroyed(this.destroyRef)
).subscribe(horarios => this.horarios.set(horarios));
    if (this.sesion.esOyente()) {
  this.biblioteca.listar().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
    next: lista => this.guardadas.update(ids => new Set([...ids, ...lista.map(c => c.id)])),
    error: () => this.avisoBiblioteca.set('No se pudo consultar tu biblioteca.')
  });

  const pendiente = Number(this.ruta.snapshot.queryParamMap.get('guardar'));
  if (Number.isSafeInteger(pendiente) && pendiente > 0) {
    void this.guardarAlAire(pendiente);
    void this.router.navigate([], {
      relativeTo: this.ruta,
      queryParams: { guardar: null },
      queryParamsHandling: 'merge',
      replaceUrl: true
    });
  }
}
  merge(timer(0, 2500), this.finDeAudio).pipe(
    exhaustMap(() => this.api.directo().pipe(catchError(error =>
      error instanceof HttpErrorResponse && error.status === 404 ? of(null) : EMPTY
    ))),
    takeUntilDestroyed(this.destroyRef)
  ).subscribe(emision => {
    this.emision.set(emision);
    this.recibidaEn = performance.now();

    if (!emision) {
      this.pistaCargada = null;
      this.audioRef.nativeElement.pause();
      this.aviso.set('');
    } else if (this.sintonizada()) {
      this.sincronizar(emision);
    }
  });
}

async guardarAlAire(id: number) {
  if (this.guardando()) return;

  if (!this.sesion.activa()) {
    void this.router.navigate(['/login'], { queryParams: { guardar: id } });
    return;
  }

  if (this.guardadas().has(id)) return;

  this.guardando.set(true);
  this.avisoBiblioteca.set('');

  try {
    await firstValueFrom(this.biblioteca.guardar(id));
    this.guardadas.update(ids => new Set([...ids, id]));
    this.avisoBiblioteca.set('Canción guardada en Mi biblioteca.');
  } catch (error) {
    const estado = error instanceof HttpErrorResponse ? error.status : 0;

    if (estado === 401) {
      this.sesion.salir();
      void this.router.navigate(['/login'], { queryParams: { guardar: id } });
    } else if (estado === 409 || estado === 404) {
      this.avisoBiblioteca.set('La canción ya salió del aire.');
    } else {
      this.avisoBiblioteca.set('No se pudo guardar la canción.');
    }
  } finally {
    this.guardando.set(false);
  }
}

alTerminarPista() {
  if (this.sintonizada()) this.finDeAudio.next();
}

  alternar() {
    const audio = this.audioRef.nativeElement;

    if (this.sintonizada()) {
      this.sintonizada.set(false);
      audio.pause();
      void this.microfono.dejarEscucha();
      return;
    }

    this.sintonizada.set(true);
    this.ajustarVolumen(this.nivel(), this.microfono.vozAlAire());
    void this.microfono.escuchar(this.vozRef.nativeElement);

    const emision = this.emision();
    if (emision) {
      const posicion = emision.posicionMs + performance.now() - this.recibidaEn;
      this.cargar(emision.cancion, posicion, emision.bloque);
    }
  }

  falloDeAudio() {
    this.pistaCargada = null;
    this.aviso.set('No se pudo reproducir la música.');
  }

  private sincronizar(emision: Emision) {
    const audio = this.audioRef.nativeElement;
    const posicion = emision.posicionMs / 1000;
    const reinicioPista = audio.ended && emision.posicionMs < emision.cancion.duracionMs - 500;

    if (this.pistaCargada !== emision.cancion.id ||
        this.bloqueCargado !== emision.bloque || reinicioPista) {
      this.cargar(emision.cancion, emision.posicionMs, emision.bloque);
    } else if (!audio.paused && audio.readyState > 0 &&
               Math.abs(audio.currentTime - posicion) > 2) {
      audio.currentTime = posicion;
    }
  }

  private cargar(cancion: Cancion, posicionMs: number, bloque: string | null) {
    const audio = this.audioRef.nativeElement;
    const inicioCarga = performance.now();
    this.pistaCargada = cancion.id;
    this.bloqueCargado = bloque;
    this.aviso.set('');

    audio.onloadedmetadata = () => {
      const espera = performance.now() - inicioCarga;
      audio.currentTime = Math.min(posicionMs + espera, cancion.duracionMs - 50) / 1000;
    };
    audio.src = this.api.audio(cancion.id);

    audio.play().catch((error: DOMException) => {
      if (error.name !== 'AbortError' && this.sintonizada()) {
        this.falloDeAudio();
      }
    });
  }
}