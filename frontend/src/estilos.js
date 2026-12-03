// Botones y campos translúcidos, con esquinas redondeadas como los paneles
export const botonPrincipal =
  'rounded-xl bg-sello px-4 py-2 font-bold text-white shadow-lg shadow-sello/25 hover:bg-sello/90 hover:shadow-sello/45 disabled:opacity-60'
export const botonSecundario =
  'rounded-xl border border-linea bg-white/5 px-4 py-2 hover:border-white/25 hover:bg-white/10 disabled:opacity-60'
export const campo =
  'w-full rounded-xl border border-linea bg-white/5 px-3 py-2 placeholder:text-tinta/40 hover:border-white/25 focus:border-sello focus:outline-none focus:ring-2 focus:ring-sello/30'

// Filtro tipo píldora (Deudas, Avisos, Historial): el activo se rellena de claro
export const chip = (activo) =>
  'rounded-full border px-3.5 py-1.5 text-sm ' +
  (activo ? 'border-tinta bg-tinta font-bold text-papel' : 'border-linea bg-white/5 text-tinta/75 hover:border-white/25 hover:text-tinta')

// Contenedor y celdas de las tablas, iguales en todas las páginas
export const marcoTabla = 'mt-4 overflow-x-auto rounded-2xl border border-linea bg-white/5'
