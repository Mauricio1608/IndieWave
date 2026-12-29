import { HttpInterceptorFn } from '@angular/common/http';

declare const RADIO_API_URL: string | undefined;

const origen = typeof RADIO_API_URL === 'string'
  ? RADIO_API_URL.replace(/\/+$/, '')
  : '';

export function urlApi(ruta: string): string {
  return ruta.startsWith('/api/') ? origen + ruta : ruta;
}

export const apiPublica: HttpInterceptorFn = (req, next) => {
  const url = urlApi(req.url);
  return next(url === req.url ? req : req.clone({ url }));
};