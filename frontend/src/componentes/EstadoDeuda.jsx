const ESTADOS = {
  PENDIENTE: { texto: 'Pendiente', clase: 'border-linea text-tinta/80' },
  VENCIDA: { texto: 'Vencida', clase: 'border-vencida/40 text-vencida' },
  INCUMPLIDA: { texto: 'Incumplida', clase: 'border-vencida bg-vencida text-papel' },
  PAGO_REPORTADO: { texto: 'Por confirmar', clase: 'border-confirmar/50 text-confirmar' },
  PAGADA: { texto: 'Pagada', clase: 'border-aldia/40 text-aldia' },
}

export default function EstadoDeuda({ estado }) {
  const e = ESTADOS[estado] ?? { texto: estado ?? '—', clase: 'border-linea' }   // estado desconocido: se muestra tal cual
  return <span className={`inline-block whitespace-nowrap rounded-full border px-2.5 py-0.5 text-sm ${e.clase}`}>{e.texto}</span>
}