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
import { BarController, BarElement, CategoryScale, Chart, LinearScale, Tooltip } from 'chart.js';
import { Estadisticas as DatosEstadisticas } from '../../models/viaje';
import { Tema } from '../../services/tema';
import { ViajeService } from '../../services/viaje';

// Chart.js viene en partes: se registran solo las que usan estos dos gráficos de barras, así pesa menos
Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip);

// Pantalla Estadísticas del admin (RF33): búsquedas por día y opciones elegidas, del último mes
@Component({
  selector: 'app-estadisticas',
  imports: [],
  templateUrl: './estadisticas.html',
  styleUrl: './estadisticas.css',
})
export class Estadisticas {
  private readonly viajes = inject(ViajeService);
  private readonly tema = inject(Tema);

  // Lo que mandó el back; null hasta que responde
  protected readonly datos = signal<DatosEstadisticas | null>(null);
  // true hasta que responde el back
  protected readonly cargando = signal(true);
  // Aviso que se muestra si el back no pudo traer las estadísticas
  protected readonly error = signal('');
  // Sin ninguna búsqueda en el mes los gráficos quedarían vacíos: se muestra un aviso en su lugar
  protected readonly sinBusquedas = computed(
    () => this.datos()?.busquedasPorDia.every((d) => d.cantidad === 0) ?? false,
  );

  // Los <canvas> donde dibuja Chart.js. Recién existen cuando llegaron los datos (están dentro de un @if)
  private readonly lienzoPorDia = viewChild<ElementRef<HTMLCanvasElement>>('porDia');
  private readonly lienzoPorOpcion = viewChild<ElementRef<HTMLCanvasElement>>('porOpcion');

  // Los gráficos dibujados, para borrarlos antes de volver a dibujar (Chart.js no deja reusar un canvas)
  private graficos: Chart[] = [];

  // Nombre que se ve en el gráfico para cada opción, igual que en Cotizar
  private readonly nombres = { TAXI: 'Taxi', UBER: 'Uber', DIDI: 'Didi' };

  constructor() {
    this.viajes.estadisticas().subscribe({
      next: (datos) => {
        this.datos.set(datos);
        this.cargando.set(false);
      },
      // Si el back explica por qué falló, se muestra su texto; si no respondió, uno genérico
      error: (respuesta: HttpErrorResponse) => {
        this.error.set(respuesta.error?.message ?? 'No se pudieron cargar las estadísticas.');
        this.cargando.set(false);
      },
    });

    // Se dibuja cuando llegan los datos y aparecen los canvas, y otra vez al cambiar el tema:
    // los colores de Chart.js se fijan al dibujar, no siguen solos a las variables de CSS
    effect(() => {
      const datos = this.datos();
      const porDia = this.lienzoPorDia()?.nativeElement;
      const porOpcion = this.lienzoPorOpcion()?.nativeElement;
      this.tema.oscuro();
      this.borrarGraficos();
      if (datos && porDia && porOpcion) {
        this.dibujar(datos, porDia, porOpcion);
      }
    });

    // Al salir de la pantalla se liberan los gráficos
    inject(DestroyRef).onDestroy(() => this.borrarGraficos());
  }

  private dibujar(
    datos: DatosEstadisticas,
    porDia: HTMLCanvasElement,
    porOpcion: HTMLCanvasElement,
  ) {
    // Los colores salen de las variables del tema (styles.css), así los gráficos combinan con la app
    const estilos = getComputedStyle(document.documentElement);
    const color = (variable: string) => estilos.getPropertyValue(variable).trim();
    const colores = {
      barra: color('--color-primario'),
      texto: color('--color-texto-suave'),
      lineas: color('--color-borde'),
    };

    this.graficos = [
      this.barras(
        porDia,
        // "2026-11-28" → "28/11": se corta el texto en vez de usar Date, que lo correría por la zona horaria
        datos.busquedasPorDia.map((d) => d.dia.slice(8, 10) + '/' + d.dia.slice(5, 7)),
        datos.busquedasPorDia.map((d) => d.cantidad),
        'Búsquedas',
        colores,
      ),
      this.barras(
        porOpcion,
        datos.eleccionesPorOpcion.map((o) => this.nombres[o.tipo]),
        datos.eleccionesPorOpcion.map((o) => o.cantidad),
        'Veces elegida',
        colores,
      ),
    ];
  }

  // Un gráfico de barras con el estilo de la app. Los dos gráficos son iguales salvo los datos
  private barras(
    lienzo: HTMLCanvasElement,
    etiquetas: string[],
    valores: number[],
    nombre: string,
    colores: { barra: string; texto: string; lineas: string },
  ) {
    return new Chart(lienzo, {
      type: 'bar',
      data: {
        labels: etiquetas,
        datasets: [
          { label: nombre, data: valores, backgroundColor: colores.barra, borderRadius: 4 },
        ],
      },
      options: {
        // Ocupa el alto de su caja (.grafico en el CSS) en vez de calcularlo por el ancho
        maintainAspectRatio: false,
        scales: {
          x: { ticks: { color: colores.texto }, grid: { display: false } },
          // Cantidades enteras desde 0: no hay media búsqueda
          y: {
            beginAtZero: true,
            ticks: { color: colores.texto, precision: 0 },
            grid: { color: colores.lineas },
          },
        },
      },
    });
  }

  private borrarGraficos() {
    this.graficos.forEach((grafico) => grafico.destroy());
    this.graficos = [];
  }
}
