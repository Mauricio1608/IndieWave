import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { Admin } from './components/admin/admin';
import { Biblioteca } from './components/biblioteca/biblioteca';
import { Cuenta } from './components/cuenta/cuenta';
import { Horarios } from './components/horarios/horarios';
import { Radio } from './components/radio/radio';
import { SesionService } from './services/sesion.service';

const soloAdmin: CanActivateFn = () => {
  const sesion = inject(SesionService);
  const router = inject(Router);
  return sesion.esAdmin() || router.parseUrl(sesion.activa() ? '/' : '/login');
};

export const routes: Routes = [
  { path: '', component: Radio },
  { path: 'login', component: Cuenta },
  { path: 'registro', component: Cuenta, data: { registro: true } },
  { path: 'biblioteca', component: Biblioteca },
  { path: 'admin/horarios', component: Horarios, canActivate: [soloAdmin] },
  { path: 'admin', component: Admin, canActivate: [soloAdmin] }
];