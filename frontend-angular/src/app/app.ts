import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterOutlet } from '@angular/router';
import { SesionService } from './services/sesion.service';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  readonly sesion = inject(SesionService);
  private readonly router = inject(Router);

  cerrarSesion() {
    this.sesion.salir();
    void this.router.navigateByUrl('/');
  }
}