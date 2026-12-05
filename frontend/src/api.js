// En la fase 12 (Docker) se cambiará con la variable VITE_API_URL
export const BASE = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';

// Llama al gateway y devuelve el JSON. Si falla, lanza un Error con el mensaje del backend (Problem Details)
export async function api(ruta, { method = 'GET', body } = {}) {
  const res = await fetch(BASE + ruta, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 204) return null;   // DELETE sin contenido

  const datos = await res.json().catch(() => null);
  if (!res.ok) {
    // ms-clientes agrega "errores": { campo: mensaje } en los 400 de validación
    const campos = datos?.errores
      ? ': ' + Object.entries(datos.errores).map(([c, m]) => `${c} ${m}`).join(', ')
      : '';
    throw new Error((datos?.detail ?? `Error ${res.status}`) + campos);
  }
  return datos;
}