import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

// Pantalla para pedir el mail que permite elegir una contraseña nueva (RF30).
// Usa la misma tarjeta que el login para que se vean iguales
@Component({
  selector: 'app-recuperar',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './recuperar.html',
  styleUrl: '../login/login.css',
})
export class Recuperar {
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  // true cuando el back ya contestó: se cambia el formulario por el aviso
  protected readonly enviado = signal(false);
  protected readonly error = signal('');
  protected readonly cargando = signal(false);

  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

  protected mostrarError() {
    const campo = this.form.controls.email;
    return campo.invalid && campo.touched;
  }

  protected pedir() {
    this.error.set('');
    this.cargando.set(true);
    this.auth.recuperar(this.form.getRawValue().email).subscribe({
      next: () => this.enviado.set(true),
      error: () => {
        // El back nunca dice si el mail existe; si falla es porque no respondió
        this.error.set('No se pudo pedir el mail. Probá de nuevo en un rato.');
        this.cargando.set(false);
      },
    });
  }
}
