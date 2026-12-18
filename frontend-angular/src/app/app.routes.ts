import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { Admin } from './components/admin/admin';
import { Biblioteca } from './components/biblioteca/biblioteca';
import { Cuenta } from './components/cuenta/cuenta';
import { Radio } from './components/radio/radio';
import { SesionService } from './services/sesion.service';

export const routes: Routes = [
  { path: '', component: Radio },
  { path: 'login', component: Cuenta },
  { path: 'registro', component: Cuenta, data: { registro: true } },
  { path: 'biblioteca', component: Biblioteca },
  {
    path: 'admin',
    component: Admin,
    canActivate: [() => {
      const sesion = inject(SesionService);
      const router = inject(Router);
      if (sesion.esAdmin()) return true;
      return router.parseUrl(sesion.activa() ? '/' : '/login');
    }]
  }
];