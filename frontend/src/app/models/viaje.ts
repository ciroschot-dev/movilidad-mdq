import { Lugar } from './lugar';

// Lo que se carga en el formulario de cotizar (los dos campos obligatorios de CalculoViajeRequest del back)
export interface BusquedaForm {
  origen: string;
  destino: string;
}

// Lo que se manda al back al cotizar (igual a CalculoViajeRequest): el texto de los campos más los datos
// de Google de cada dirección elegida, que el back usa para medir la distancia y armar el link de Uber
export interface CalculoViaje extends BusquedaForm {
  origenAddressLine1: string; // nombre corto
  origenAddressLine2: string; // dirección completa
  origenPlaceId: string;
  origenLat: number;
  origenLng: number;
  destinoAddressLine1: string;
  destinoAddressLine2: string;
  destinoPlaceId: string;
  destinoLat: number;
  destinoLng: number;
}

// Un viaje del historial (los campos de ViajeHistorialResponse que muestra la pantalla Historial, RF13)
export interface ViajeHistorial {
  id: number;
  origen: string;
  destino: string;
  distanciaEnMetros: number;
  tiempoEstimadoMin: number;
  // Los precios de aquel momento; null si esa app no se pudo cotizar
  precioTaxi: number | null;
  precioUber: number | null;
  precioDidi: number | null;
  fechaHora: string; // llega como aaaa-mm-ddThh:mm:ss
  favorito: boolean; // si tiene la ⭐ (RF17)
  // Los datos de Google de cada dirección, para repetir la búsqueda (RF16). Un viaje viejo puede no tenerlos
  origenPlaceId: string | null;
  origenLat: number | null;
  origenLng: number | null;
  destinoPlaceId: string | null;
  destinoLat: number | null;
  destinoLng: number | null;
}

// Lo que el historial le pasa a Cotizar al tocar "Repetir" (RF16): las dos direcciones ya elegidas
export interface ViajeARepetir {
  origen: Lugar;
  destino: Lugar;
}

// El viaje que el usuario más repite (igual a ViajeFrecuenteResponse, RF15). El back lo da desde 3 veces
export interface ViajeFrecuente {
  origen: string;
  destino: string;
  cantidad: number;
}

// Un destino del ranking de los más buscados (igual a DestinoPopularResponse): el lugar y cuántas veces se buscó
export interface DestinoPopular {
  destino: string;
  cantidad: number;
}

// Los datos de los gráficos de Estadísticas (igual a EstadisticasResponse, RF33). Los dos son del último mes:
// el back manda todos los días (con 0 los que no tuvieron búsquedas) y siempre las tres opciones
export interface Estadisticas {
  busquedasPorDia: { dia: string; cantidad: number }[]; // dia viene sin hora: "2026-11-28"
  eleccionesPorOpcion: { tipo: OpcionTransporte['tipo']; cantidad: number }[];
}

// Lo que muestra Mi ahorro (igual a AhorroResponse, RF32). El ahorro de un viaje es la opción más cara de esa
// búsqueda menos la elegida; el back manda siempre los últimos 6 meses, con 0 los que no tuvieron ahorro
export interface Ahorro {
  total: number; // en pesos
  viajes: number; // cuántos viajes con una opción elegida suman; 0 = todavía no hay ahorro
  porMes: { mes: string; ahorro: number }[]; // mes viene sin día: "2026-11"
}

// Lo que se completa en el filtro del ranking (RF25): las dos fechas. Son opcionales
export interface FiltroDestinos {
  desde: string; // llegan como aaaa-mm-dd desde el input de fecha
  hasta: string;
}

// Una de las opciones que devuelve el back al cotizar (igual a OpcionTransporteResponse)
export interface OpcionTransporte {
  viajeId: number | null; // id del viaje guardado; null si el back no pudo guardarlo
  tipo: 'TAXI' | 'UBER' | 'DIDI';
  precio: number; // en pesos
  tiempoMinutos: number;
  distanciaEnMetros: number;
  url: string; // link para abrir Uber o Didi, o para llamar al taxi
}
