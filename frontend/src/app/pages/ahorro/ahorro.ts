import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  DestroyRef,
  ElementRef,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { switchMap } from 'rxjs';
import { BarController, BarElement, CategoryScale, Chart, LinearScale, Tooltip } from 'chart.js';
import { Ahorro as DatosAhorro } from '../../models/viaje';
import { Tema } from '../../services/tema';
import { UsuarioService } from '../../services/usuario';

// Chart.js viene en partes: se registran solo las que usa el gráfico de barras, así pesa menos
Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip);

// Pantalla Mi ahorro (RF32): cuánto ahorró el usuario eligiendo opciones más baratas, en total y por mes
@Component({
  selector: 'app-ahorro',
  imports: [],
  templateUrl: './ahorro.html',
  styleUrl: './ahorro.css',
})
export class Ahorro {
  private readonly usuarios = inject(UsuarioService);
  private readonly tema = inject(Tema);

  // Lo que mandó el back; null hasta que responde
  protected readonly datos = signal<DatosAhorro | null>(null);
  // true hasta que responde el back
  protected readonly cargando = signal(true);
  // Aviso que se muestra si el back no pudo calcular el ahorro
  protected readonly error = signal('');
  // Sin viajes con una opción elegida no hay nada que mostrar: va el aviso en lugar del total y el gráfico
  protected readonly sinAhorro = computed(() => this.datos()?.viajes === 0);

  // El <canvas> donde dibuja Chart.js. Recién existe cuando llegaron los datos (está dentro de un @if)
  private readonly lienzo = viewChild<ElementRef<HTMLCanvasElement>>('porMes');

  // El gráfico dibujado, para borrarlo antes de volver a dibujar (Chart.js no deja reusar un canvas)
  private grafico: Chart | null = null;

  // Nombre corto de cada mes para el eje del gráfico
  private readonly meses = [
    'Ene',
    'Feb',
    'Mar',
    'Abr',
    'May',
    'Jun',
    'Jul',
    'Ago',
    'Sep',
    'Oct',
    'Nov',
    'Dic',
  ];

  constructor() {
    // El back pide el id de la cuenta en la dirección, y la sesión guarda solo el token:
    // primero se trae la cuenta (GET /usuarios/me) y con su id se pide el ahorro
    this.usuarios
      .actual()
      .pipe(switchMap((usuario) => this.usuarios.ahorro(usuario.id)))
      .subscribe({
        next: (datos) => {
          this.datos.set(datos);
          this.cargando.set(false);
        },
        // Si el back explica por qué falló, se muestra su texto; si no respondió, uno genérico
        error: (respuesta: HttpErrorResponse) => {
          this.error.set(respuesta.error?.message ?? 'No se pudo calcular tu ahorro.');
          this.cargando.set(false);
        },
      });

    // Se dibuja cuando llegan los datos y aparece el canvas, y otra vez al cambiar el tema:
    // los colores de Chart.js se fijan al dibujar, no siguen solos a las variables de CSS
    effect(() => {
      const datos = this.datos();
      const lienzo = this.lienzo()?.nativeElement;
      this.tema.oscuro();
      this.borrarGrafico();
      if (datos && lienzo) {
        this.dibujar(datos, lienzo);
      }
    });

    // Al salir de la pantalla se libera el gráfico
    inject(DestroyRef).onDestroy(() => this.borrarGrafico());
  }

  // Igual que en Cotizar e Historial: en pesos, sin centavos y con punto de miles
  protected formatearPrecio(precio: number) {
    return '$ ' + Math.round(precio).toLocaleString('es-AR');
  }

  private dibujar(datos: DatosAhorro, lienzo: HTMLCanvasElement) {
    // Los colores salen de las variables del tema (styles.css), así el gráfico combina con la app
    const estilos = getComputedStyle(document.documentElement);
    const color = (variable: string) => estilos.getPropertyValue(variable).trim();
    const texto = color('--color-texto-suave');

    this.grafico = new Chart(lienzo, {
      type: 'bar',
      data: {
        // "2026-11" → "Nov 26"
        labels: datos.porMes.map(
          (m) => this.meses[Number(m.mes.slice(5, 7)) - 1] + ' ' + m.mes.slice(2, 4),
        ),
        datasets: [
          {
            label: 'Ahorro',
            data: datos.porMes.map((m) => m.ahorro),
            backgroundColor: color('--color-primario'),
            borderRadius: 4,
          },
        ],
      },
      options: {
        // Ocupa el alto de su caja (.grafico en el CSS) en vez de calcularlo por el ancho
        maintainAspectRatio: false,
        plugins: {
          // Al pasar por una barra muestra el monto con el mismo formato que el resto de la app
          tooltip: { callbacks: { label: (item) => this.formatearPrecio(item.parsed.y ?? 0) } },
        },
        scales: {
          x: { ticks: { color: texto }, grid: { display: false } },
          y: {
            beginAtZero: true,
            ticks: { color: texto, callback: (valor) => this.formatearPrecio(Number(valor)) },
            grid: { color: color('--color-borde') },
          },
        },
      },
    });
  }

  private borrarGrafico() {
    this.grafico?.destroy();
    this.grafico = null;
  }
}
