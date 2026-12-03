const soles = new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN' });

export const dinero = (n) => soles.format(n ?? 0);   // 250 → "S/ 250.00"

// "2026-12-05" → "05/12/2026"   (se agrega la hora para que no se corra un día por la zona horaria)
export const fecha = (iso) =>
  iso ? new Date(iso.length === 10 ? iso + 'T00:00' : iso).toLocaleDateString('es-PE') : '—';

// "2026-12-02T09:00:00" → "02/12/2026, 09:00"
export const fechaHora = (iso) =>
  iso ? new Date(iso).toLocaleString('es-PE', { dateStyle: 'short', timeStyle: 'short' }) : '—';