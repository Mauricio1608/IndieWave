import {
  Component, DestroyRef, ElementRef, OnInit, ViewChild, inject, signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Cancion, Emision } from '../../models/radio';
import { RadioService } from '../../services/radio.service';
import { HttpErrorResponse } from '@angular/common/http';
import { EMPTY, Subject, catchError, exhaustMap, merge, of, timer, firstValueFrom } from 'rxjs';
import { ActivatedRoute, Router } from '@angular/router';
import { BibliotecaService } from '../../services/biblioteca.service';
import { SesionService } from '../../services/sesion.service';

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
  readonly sesion = inject(SesionService);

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

  ngOnInit() {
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
      this.sintonizada.set(false);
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
      return;
    }

    const emision = this.emision();
    if (emision) {
      this.sintonizada.set(true);
      const posicion = emision.posicionMs + performance.now() - this.recibidaEn;
      this.cargar(emision.cancion, posicion);
    }
  }

  falloDeAudio() {
    this.sintonizada.set(false);
    this.aviso.set('No se pudo reproducir el audio. Pulsa Escuchar radio para reintentar.');
  }

  private sincronizar(emision: Emision) {
    const audio = this.audioRef.nativeElement;
    const posicion = emision.posicionMs / 1000;
    const reinicioPista = audio.ended && emision.posicionMs < emision.cancion.duracionMs - 500;

if (this.pistaCargada !== emision.cancion.id || reinicioPista) {
      this.cargar(emision.cancion, emision.posicionMs);
    } else if (!audio.paused && audio.readyState > 0 &&
               Math.abs(audio.currentTime - posicion) > 2) {
      audio.currentTime = posicion;
    }
  }

  private cargar(cancion: Cancion, posicionMs: number) {
    const audio = this.audioRef.nativeElement;
    const inicioCarga = performance.now();
    this.pistaCargada = cancion.id;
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