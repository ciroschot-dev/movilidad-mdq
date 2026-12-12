import { Routes } from '@angular/router';
import { soloAdmin, soloInvitados, soloLogueados } from './guards/auth';
import { Admin } from './pages/admin/admin';
import { Cotizar } from './pages/cotizar/cotizar';
import { Favoritos } from './pages/favoritos/favoritos';
import { Historial } from './pages/historial/historial';
import { Login } from './pages/login/login';
import { Oauth2Redirect } from './pages/oauth2-redirect/oauth2-redirect';
import { Perfil } from './pages/perfil/perfil';
import { Recuperar } from './pages/recuperar/recuperar';
import { Registro } from './pages/registro/registro';
import { Restablecer } from './pages/restablecer/restablecer';

// Tabla de rutas: cada URL muestra una pantalla
export const routes: Routes = [
  // Si la URL está vacía, arranca en cotizar, que es la pantalla principal
  { path: '', redirectTo: 'cotizar', pathMatch: 'full' },
  { path: 'login', component: Login, canActivate: [soloInvitados] },
  { path: 'registro', component: Registro, canActivate: [soloInvitados] },
  // Recuperar la contraseña por mail (RF30): pedir el enlace y la pantalla a la que lleva
  { path: 'recuperar', component: Recuperar, canActivate: [soloInvitados] },
  { path: 'restablecer', component: Restablecer, canActivate: [soloInvitados] },
  // Adonde vuelve el back después de entrar con Google (RF03), con el token en la URL
  { path: 'oauth2/redirect', component: Oauth2Redirect },
  { path: 'cotizar', component: Cotizar, canActivate: [soloLogueados] },
  { path: 'historial', component: Historial, canActivate: [soloLogueados] },
  { path: 'favoritos', component: Favoritos, canActivate: [soloLogueados] },
  { path: 'perfil', component: Perfil, canActivate: [soloLogueados] },
  // Se carga recién al entrar, como Estadísticas: también usa Chart.js (RF32)
  {
    path: 'ahorro',
    loadComponent: () => import('./pages/ahorro/ahorro').then((m) => m.Ahorro),
    canActivate: [soloLogueados],
  },
  // Solo para el role ADMIN: a cualquier otro el guard lo manda a cotizar
  { path: 'admin', component: Admin, canActivate: [soloAdmin] },
  // Se carga recién al entrar (loadComponent): trae Chart.js, que pesa y solo lo usa el admin
  {
    path: 'estadisticas',
    loadComponent: () => import('./pages/estadisticas/estadisticas').then((m) => m.Estadisticas),
    canActivate: [soloAdmin],
  },
  // Cualquier URL que no existe vuelve a cotizar. Va última porque atrapa todo
  { path: '**', redirectTo: 'cotizar' },
];
