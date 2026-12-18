import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';

interface Sesion {
  token: string;
  username: string;
  roles: string[];
  expiraEn: number;
}

@Injectable({ providedIn: 'root' })
export class SesionService {
  private readonly http = inject(HttpClient);
  private readonly llave = 'radio1924.sesion';
  private readonly actual = signal<Sesion | null>(null);
  private vencimiento?: ReturnType<typeof setTimeout>;

  readonly activa = this.actual.asReadonly();
  readonly esAdmin = computed(() => this.actual()?.roles.includes('ROLE_ADMIN') ?? false);
  readonly esOyente = computed(() => this.actual()?.roles.includes('ROLE_OYENTE') ?? false);

  constructor() {
    const guardada = sessionStorage.getItem(this.llave);
    if (guardada) {
      try {
        this.conservar(JSON.parse(guardada) as Sesion);
      } catch {
        this.salir();
      }
    }
  }

  async entrar(username: string, password: string) {
    this.conservar(await firstValueFrom(this.http.post<Sesion>('/api/auth/login', { username, password })));
  }

  async registrar(correo: string, password: string) {
    this.conservar(await firstValueFrom(this.http.post<Sesion>('/api/auth/registro', { correo, password })));
  }

  salir() {
    clearTimeout(this.vencimiento);
    sessionStorage.removeItem(this.llave);
    this.actual.set(null);
  }

  private conservar(sesion: Sesion) {
    const restante = sesion.expiraEn * 1000 - Date.now();
    if (!Number.isFinite(restante) || restante <= 0) {
      this.salir();
      return;
    }
    clearTimeout(this.vencimiento);
    sessionStorage.setItem(this.llave, JSON.stringify(sesion));
    this.actual.set(sesion);
    this.vencimiento = setTimeout(() => this.salir(), restante);
  }
}