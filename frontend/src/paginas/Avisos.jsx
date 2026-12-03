import { useState } from 'react'
import { api } from '../api'
import { useApi } from '../useApi'
import { useNombres } from '../useNombres'
import { fechaHora } from '../formato'
import { botonSecundario, chip, marcoTabla } from '../estilos'
import Paginacion from '../componentes/Paginacion'
import Problema from '../componentes/Problema'

const FILTROS = [
  ['', 'Todos'], ['PROGRAMADO', 'Programados'], ['EN_PROCESO', 'En proceso'],
  ['ENVIADO', 'Enviados'], ['FALLIDO', 'Fallidos'], ['PAUSADO', 'Pausados'], ['CANCELADO', 'Cancelados'],
]

// estado → [texto, color]
const ESTADOS = {
  PROGRAMADO: ['Programado', 'text-tinta'],
  EN_PROCESO: ['Enviando', 'text-confirmar'],
  ENVIADO: ['Entregado', 'text-aldia'],
  FALLIDO: ['No entregado', 'text-vencida'],
  PAUSADO: ['Pausado', 'text-tinta/50'],
  CANCELADO: ['Cancelado', 'text-tinta/50'],
}

// diaRelativo: negativo = antes del vencimiento, 0 = ese día, positivo = después, null = manual
function momento(d) {
  if (d == null) return 'Manual'
  if (d === 0) return 'El día del vencimiento'
  const n = Math.abs(d)
  return `${n} ${n === 1 ? 'día' : 'días'} ${d < 0 ? 'antes' : 'después'}`
}

export default function Avisos() {
  const [estado, setEstado] = useState('')
  const [pagina, setPagina] = useState(0)
  const [errorAccion, setErrorAccion] = useState(null)
  const [enviando, setEnviando] = useState(false)   // evita doble clic (dos POST = dos avisos)
  const { cliente, deuda } = useNombres()

  // Programados: el más próximo primero. El resto: el más reciente primero
  const orden = estado === 'PROGRAMADO' ? 'asc' : 'desc'
  const filtro = estado ? `&estado=${estado}` : ''
  const { datos, error, cargando, recargar } =
    useApi(`/api/recordatorios?page=${pagina}&size=15&sort=fechaProgramada,${orden}${filtro}`)

  // Ejecuta una acción y recarga la lista; si falla, muestra el error
  async function hacer(peticion) {
    setErrorAccion(null)
    setEnviando(true)
    try { await peticion(); recargar() } catch (e) { setErrorAccion(e.message) } finally { setEnviando(false) }
  }
  const cambiarEstado = (id, nuevo) => hacer(() => api(`/api/recordatorios/${id}`, { method: 'PATCH', body: { estado: nuevo } }))
  const reenviar = deudaId => hacer(() => api('/api/recordatorios', { method: 'POST', body: { deudaId } }))

  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Avisos</h1>
        <p className="mt-1 max-w-prose text-tinta/70">Recordatorios programados para cada deuda y el resultado de su envío.</p>
      </div>

      <div className="flex flex-wrap gap-2">
        {FILTROS.map(([valor, texto]) => (
          <button key={valor} aria-pressed={estado === valor}
            onClick={() => { setEstado(valor); setPagina(0) }}
            className={chip(estado === valor)}>
            {texto}
          </button>
        ))}
      </div>

      {errorAccion && <Problema error={errorAccion} />}
      {error && <Problema error={error} />}
      {cargando && <p>Cargando…</p>}

      {datos && (datos.content.length === 0 ? (
        <p className="text-tinta/70">No hay avisos con este filtro.</p>
      ) : (
        <div className={marcoTabla}>
        <table className="w-full text-left [&_td]:px-4 [&_td]:py-3 [&_th]:px-4 [&_th]:py-3 [&_th]:font-normal">
          <thead className="border-b border-linea text-sm text-tinta/70">
            <tr><th>Cuándo</th><th>Cliente</th><th>Deuda</th><th>Momento</th><th>Riesgo</th><th>Estado</th><th></th></tr>
          </thead>
          <tbody className="divide-y divide-linea">
            {datos.content.map(r => {
              const [texto, color] = ESTADOS[r.estado] ?? [r.estado, '']
              return (
                <tr key={r.id} className="align-top">
                  <td className="cifra whitespace-nowrap">{fechaHora(r.fechaProgramada)}</td>
                  <td>{cliente(r.clienteId)}</td>
                  <td>{deuda(r.deudaId)}</td>
                  <td>{momento(r.diaRelativo)}</td>
                  <td>{r.nivelRiesgo ?? '—'}</td>
                  <td className={color}>
                    {texto}
                    {r.error && <span className="block text-sm text-tinta/60">{r.error}</span>}
                  </td>
                  <td className="whitespace-nowrap text-right">
                    {r.estado === 'PROGRAMADO' && <button className={botonSecundario} disabled={enviando} onClick={() => cambiarEstado(r.id, 'CANCELADO')}>Cancelar</button>}
                    {r.estado === 'CANCELADO' && <button className={botonSecundario} disabled={enviando} onClick={() => cambiarEstado(r.id, 'PROGRAMADO')}>Reactivar</button>}
                    {r.estado === 'FALLIDO' && <button className={botonSecundario} disabled={enviando} onClick={() => reenviar(r.deudaId)}>Reenviar ahora</button>}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
        </div>
      ))}

      {datos && <Paginacion pagina={datos.page} alCambiar={setPagina} />}
    </section>
  )
}