import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, VOLVER_A } from '../services/auth';

// Para las pantallas de adentro (cotizar, perfil…): sin sesión, te manda al login.
// Antes anota adónde quería ir (ej. un link compartido por WhatsApp, RF31) para volver ahí al entrar
export const soloLogueados: CanActivateFn = (_ruta, estado) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.estaLogueado()) {
    return true;
  }
  sessionStorage.setItem(VOLVER_A, estado.url);
  return router.createUrlTree(['/login']);
};

// Para login y registro: si ya tenés sesión guardada, entrás directo a cotizar
export const soloInvitados: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.estaLogueado() ? router.createUrlTree(['/cotizar']) : true;
};

// Para las pantallas del admin: si no sos ADMIN, te manda a cotizar
// (y si encima no tenés sesión, el guard de cotizar te lleva al login)
export const soloAdmin: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.esAdmin() ? true : router.createUrlTree(['/cotizar']);
};
