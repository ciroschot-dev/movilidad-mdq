import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth';

// Pantalla a la que lleva el enlace del mail: pide la contraseña nueva dos veces (RF30)
@Component({
  selector: 'app-restablecer',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './restablecer.html',
  styleUrl: '../login/login.css',
})
export class Restablecer {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  // El código viene en el enlace del mail: /restablecer?token=...
  protected readonly token = inject(ActivatedRoute).snapshot.queryParamMap.get('token') ?? '';
  protected readonly error = signal('');
  protected readonly cargando = signal(false);

  // Misma regla que el registro: al menos 6 caracteres
  protected readonly form = this.fb.nonNullable.group({
    password: ['', [Validators.required, Validators.minLength(6)]],
    repetir: ['', Validators.required],
  });

  protected mostrarError(control: 'password' | 'repetir') {
    const campo = this.form.controls[control];
    return campo.invalid && campo.touched;
  }

  // Las dos contraseñas tienen que ser iguales, para no quedar afuera por un error de tipeo
  protected distintas() {
    const { password, repetir } = this.form.getRawValue();
    return repetir !== '' && password !== repetir;
  }

  protected cambiar() {
    this.error.set('');
    this.cargando.set(true);
    this.auth.restablecer(this.token, this.form.getRawValue().password).subscribe({
      // Salió bien: va al login, que muestra el aviso de contraseña cambiada
      next: () => this.router.navigate(['/login'], { queryParams: { cambiada: 1 } }),
      // Ej.: "El enlace no es válido o ya venció. Pedí uno nuevo."
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(respuesta.error?.message ?? 'No se pudo cambiar la contraseña. Probá de nuevo en un rato.');
        this.cargando.set(false);
      },
    });
  }
}
