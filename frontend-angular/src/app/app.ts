import { Component, inject, effect } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { SesionService } from './services/sesion.service';
import { MicrofonoService } from './services/microfono.service';
@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  readonly sesion = inject(SesionService);
  readonly microfono = inject(MicrofonoService);

constructor() {
  effect(() => {
    if (!this.sesion.esAdmin()) void this.microfono.apagar();
  });
}
  private readonly router = inject(Router);

  cerrarSesion() {
    this.sesion.salir();
    void this.router.navigateByUrl('/');
  }
}