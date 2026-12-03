import { useState } from 'react'
import { api } from '../api.js'
import { useApi } from '../useApi.js'
import { dinero, fecha } from '../formato.js'
import { botonPrincipal, botonSecundario, campo, chip, marcoTabla } from '../estilos.js'
import EstadoDeuda from '../componentes/EstadoDeuda.jsx'
import Paginacion from '../componentes/Paginacion.jsx'
import Problema from '../componentes/Problema.jsx'
import Sello from '../componentes/Sello.jsx'

const FILTROS = [
  { valor: '', texto: 'Todas' },
  { valor: 'PAGO_REPORTADO', texto: 'Por confirmar' },
  { valor: 'VENCIDA', texto: 'Vencidas' },
  { valor: 'INCUMPLIDA', texto: 'Incumplidas' },
  { valor: 'PENDIENTE', texto: 'Pendientes' },
  { valor: 'PAGADA', texto: 'Pagadas' },
]

// diasParaVencer viene de ms-clientes (negativo = días de atraso)
function plazo(d) {
  if (d.estado === 'PAGADA') return d.fechaPago ? `pagada el ${fecha(d.fechaPago)}` : ''
  const n = d.diasParaVencer
  if (n > 1) return `en ${n} días`
  if (n === 1) return 'mañana'
  if (n === 0) return 'hoy'
  return n === -1 ? 'hace 1 día' : `hace ${-n} días`
}

export default function Deudas() {
  const [estado, setEstado] = useState('')
  const [pagina, setPagina] = useState(0)
  const [formAbierto, setFormAbierto] = useState(false)
  const deudas = useApi(`/api/deudas?estado=${estado}&page=${pagina}&size=15&sort=fechaVencimiento`)

  const lista = deudas.datos?.content

  return (
    <div>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <h1 className="text-3xl font-bold tracking-tight">Deudas</h1>
        <button className={botonPrincipal} onClick={() => setFormAbierto((a) => !a)}>
          {formAbierto ? 'Cerrar formulario' : 'Nueva deuda'}
        </button>
      </div>

      {formAbierto && <NuevaDeuda alGuardar={() => { setFormAbierto(false); deudas.recargar() }} />}

      {/* Filtro por estado: aria-pressed indica cuál está activo */}
      <div role="group" aria-label="Filtrar por estado" className="mt-6 flex flex-wrap gap-2">
        {FILTROS.map((f) => (
          <button
            key={f.valor}
            aria-pressed={estado === f.valor}
            onClick={() => { setEstado(f.valor); setPagina(0) }}
            className={chip(estado === f.valor)}
          >
            {f.texto}
          </button>
        ))}
      </div>

      <Problema error={deudas.error} />

      {lista && lista.length === 0 && (
        <p className="mt-6 text-tinta/70">No hay deudas con este estado.</p>
      )}

      {lista && lista.length > 0 && (
        <div className={marcoTabla}>
          <table className="w-full text-left">
            <thead className="border-b border-linea text-sm text-tinta/70">
              <tr>
                <th className="px-4 py-3 font-normal">Cliente</th>
                <th className="px-4 py-3 font-normal">Concepto</th>
                <th className="px-4 py-3 text-right font-normal">Monto</th>
                <th className="px-4 py-3 font-normal">Vence</th>
                <th className="px-4 py-3 font-normal">Estado</th>
                <th className="px-4 py-3"><span className="sr-only">Acciones</span></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-linea">
              {lista.map((d) => <FilaDeuda key={d.id} deuda={d} alCambiar={deudas.recargar} />)}
            </tbody>
          </table>
        </div>
      )}

      <Paginacion pagina={deudas.datos?.page} alCambiar={setPagina} />
    </div>
  )
}

function FilaDeuda({ deuda: d, alCambiar }) {
  const [modo, setModo] = useState('ver')   // ver | prorroga | estampado
  const [nuevaFecha, setNuevaFecha] = useState(d.fechaVencimiento)
  const [error, setError] = useState(null)

  async function enviar(accion) {
    setError(null)
    try {
      await accion()
      alCambiar()
    } catch (e) {
      setError(e.message)
    }
  }

  const marcarPagada = () => enviar(async () => {
    await api(`/api/deudas/${d.id}`, { method: 'PATCH', body: { estado: 'PAGADA' } })
    setModo('estampado')
    await new Promise((r) => setTimeout(r, 1400))   // deja ver el sello antes de recargar
  })

  const guardarProrroga = () => enviar(async () => {
    await api(`/api/deudas/${d.id}`, { method: 'PATCH', body: { fechaVencimiento: nuevaFecha } })
    setModo('ver')
  })

  const eliminar = () => {
    if (!window.confirm(`¿Eliminar la deuda «${d.concepto}» de ${d.clienteNombre}? Sus recordatorios se cancelarán.`)) return
    enviar(() => api(`/api/deudas/${d.id}`, { method: 'DELETE' }))
  }

  const pagada = d.estado === 'PAGADA'

  return (
    <>
      <tr>
        <td className="px-4 py-3 font-bold">{d.clienteNombre}</td>
        <td className="px-4 py-3">{d.concepto}</td>
        <td className="cifra px-4 py-3 text-right">{dinero(d.monto)}</td>
        <td className="px-4 py-3">
          <span className="cifra">{fecha(d.fechaVencimiento)}</span>
          <span className={'block text-sm ' + (d.diasParaVencer < 0 && !pagada ? 'text-vencida' : 'text-tinta/60')}>{plazo(d)}</span>
        </td>
        <td className="px-4 py-3">
          {pagada || modo === 'estampado'
            ? <Sello animado={modo === 'estampado'}>Pagado</Sello>
            : <EstadoDeuda estado={d.estado} />}
        </td>
        <td className="px-4 py-3">
          {!pagada && modo === 'ver' && (
            <div className="flex flex-wrap justify-end gap-x-4 gap-y-1 text-sm">
              <button className="font-bold text-sello hover:underline" onClick={marcarPagada}>
                {d.estado === 'PAGO_REPORTADO' ? 'Confirmar pago' : 'Marcar pagada'}
              </button>
              <button className="hover:underline" onClick={() => setModo('prorroga')}>Prórroga</button>
              <button className="text-tinta/60 hover:text-vencida" onClick={eliminar}>Eliminar</button>
            </div>
          )}
        </td>
      </tr>

      {(modo === 'prorroga' || error) && (
        <tr>
          <td colSpan={6} className="bg-black/20 px-4 py-3 text-sm">
            {modo === 'prorroga' && (
              <div className="flex flex-wrap items-center gap-3">
                <label htmlFor={`fecha-${d.id}`}>Nuevo vencimiento</label>
                <input id={`fecha-${d.id}`} type="date" value={nuevaFecha}
                       onChange={(e) => setNuevaFecha(e.target.value)} className={campo + ' w-auto'} />
                <button className={botonPrincipal} onClick={guardarProrroga}>Guardar prórroga</button>
                <button className={botonSecundario} onClick={() => setModo('ver')}>Cancelar</button>
              </div>
            )}
            {error && <p role="alert" className="mt-2 text-vencida">{error}</p>}
          </td>
        </tr>
      )}
    </>
  )
}

function NuevaDeuda({ alGuardar }) {
  const clientes = useApi('/api/clientes?size=200&sort=apellidos')
  const [datos, setDatos] = useState({ clienteId: '', concepto: '', monto: '', fechaVencimiento: '' })
  const [error, setError] = useState(null)
  const [guardando, setGuardando] = useState(false)

  const cambiar = (e) => setDatos({ ...datos, [e.target.name]: e.target.value })

  async function guardar(e) {
    e.preventDefault()
    setGuardando(true)
    setError(null)
    try {
      const { clienteId, ...deuda } = datos
      await api(`/api/clientes/${clienteId}/deudas`, { method: 'POST', body: { ...deuda, monto: Number(deuda.monto) } })
      alGuardar()   // ms-clientes publica deuda.creada → ms-recordatorios programa los avisos
    } catch (err) {
      setError(err.message)
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form onSubmit={guardar} className="mt-6 grid gap-4 rounded-2xl border border-linea bg-white/5 p-5 sm:grid-cols-2">
      <label className="text-sm">
        <span className="mb-1 block">Cliente <span className="text-vencida">*</span></span>
        <select name="clienteId" required value={datos.clienteId} onChange={cambiar} className={campo}>
          <option value="">Elige un cliente</option>
          {clientes.datos?.content.map((c) => (
            <option key={c.id} value={c.id}>{c.apellidos}, {c.nombres} (DNI {c.dni})</option>
          ))}
        </select>
      </label>
      <label className="text-sm">
        <span className="mb-1 block">Concepto <span className="text-vencida">*</span></span>
        <input name="concepto" required maxLength={150} value={datos.concepto} onChange={cambiar}
               className={campo} placeholder="Cuota 5" />
      </label>
      <label className="text-sm">
        <span className="mb-1 block">Monto en soles <span className="text-vencida">*</span></span>
        <input name="monto" type="number" required min="0.01" step="0.01" value={datos.monto}
               onChange={cambiar} className={campo + ' cifra'} />
      </label>
      <label className="text-sm">
        <span className="mb-1 block">Vence el <span className="text-vencida">*</span></span>
        <input name="fechaVencimiento" type="date" required value={datos.fechaVencimiento}
               onChange={cambiar} className={campo} />
      </label>
      {error && <p role="alert" className="text-vencida sm:col-span-2">{error}</p>}
      <div className="sm:col-span-2">
        <button className={botonPrincipal} disabled={guardando}>{guardando ? 'Guardando…' : 'Guardar deuda'}</button>
      </div>
    </form>
  )
}