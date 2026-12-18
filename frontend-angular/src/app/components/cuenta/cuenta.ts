import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { SesionService } from '../../services/sesion.service';

@Component({
  selector: 'app-cuenta',
  imports: [RouterLink],
  templateUrl: './cuenta.html'
})
export class Cuenta {
  private readonly ruta = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly sesion = inject(SesionService);

  readonly registro = this.ruta.snapshot.data['registro'] === true;
  readonly retorno = this.ruta.snapshot.queryParams;
  readonly ocupado = signal(false);
  readonly aviso = signal('');

  async enviar(evento: Event) {
    evento.preventDefault();
    if (this.ocupado()) return;

    const datos = new FormData(evento.currentTarget as HTMLFormElement);
    const usuario = String(datos.get('usuario') ?? '').trim();
    const password = String(datos.get('password') ?? '');

    if (this.registro && password !== datos.get('confirmar')) {
      this.aviso.set('Las contraseñas deben coincidir.');
      return;
    }
    if (new TextEncoder().encode(password).length > 72) {
      this.aviso.set('Elige una contraseña de hasta 72 bytes.');
      return;
    }

    this.ocupado.set(true);
    this.aviso.set('');

    try {
      if (this.registro) {
        await this.sesion.registrar(usuario, password);
      } else {
        await this.sesion.entrar(usuario, password);
      }

      const guarda = Number(this.retorno['guardar']);
      if (this.sesion.esOyente() && Number.isSafeInteger(guarda) && guarda > 0) {
        await this.router.navigate(['/'], { queryParams: { guardar: guarda } });
      } else if (this.retorno['de'] === 'biblioteca' && this.sesion.esOyente()) {
        await this.router.navigateByUrl('/biblioteca');
      } else {
        await this.router.navigateByUrl('/');
      }
    } catch (error) {
      const estado = error instanceof HttpErrorResponse ? error.status : 0;

      if (estado === 409) {
        this.aviso.set('Ese correo ya está registrado. Inicia sesión con tu cuenta.');
      } else if (estado === 401) {
        this.aviso.set('Revisa tu usuario o correo y contraseña.');
      } else {
        this.aviso.set('No se pudo completar el acceso. Revisa los datos e inténtalo de nuevo.');
      }
    } finally {
      this.ocupado.set(false);
    }
  }
}