import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

// Pantalla para entrar con usuario y contraseña: si sale bien, va a cotizar
@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  // true si viene de cambiar la contraseña con el enlace del mail (RF30): muestra el aviso
  protected readonly cambiada = inject(ActivatedRoute).snapshot.queryParamMap.has('cambiada');

  // Aviso que se muestra si el back rechazó el login
  protected readonly error = signal('');
  // true mientras espera al back: bloquea el botón para no mandar el login dos veces
  protected readonly cargando = signal(false);

  // Mismas reglas que LoginRequest del backend: los dos campos son obligatorios.
  // Cada campo: [valor inicial, validaciones].
  protected readonly loginForm = this.fb.nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });

  // Error solo si el campo está mal Y el usuario ya lo tocó; si no, se vería en rojo apenas abre la página
  protected mostrarError(control: string) {
    return this.loginForm.get(control)?.invalid && this.loginForm.get(control)?.touched;
  }

  protected entrar() {
    this.error.set('');
    this.cargando.set(true);
    // getRawValue() da el objeto con todos los campos, con la forma de Credenciales
    this.auth.login(this.loginForm.getRawValue()).subscribe({
      // Salió bien: guarda el token y entra
      next: (sesion) => {
        this.auth.guardarSesion(sesion);
        this.router.navigateByUrl(this.auth.consumirVolverA());
      },
      // Salió mal: muestra el motivo que manda el back (ej.: "Usuario o contraseña incorrectos").
      // Si el back no respondió, no hay motivo y queda el aviso genérico.
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(respuesta.error?.message ?? 'No se pudo iniciar sesión. Probá de nuevo en un rato.');
        this.cargando.set(false);
      },
    });
  }
}
