import { useState } from 'react'
import { CircleCheckBig, Send, TriangleAlert, Wallet } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, Cell, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api, BASE } from '../api.js'
import { useApi } from '../useApi.js'
import { dinero, fecha, fechaHora } from '../formato.js'
import Problema from '../componentes/Problema.jsx'
import Sello from '../componentes/Sello.jsx'

export default function Panel() {
  const porConfirmar = useApi('/api/deudas?estado=PAGO_REPORTADO&size=50&sort=fechaVencimiento')
  const deudas = useApi('/api/deudas/resumen')
  const envios = useApi('/api/seguimiento/resumen')

  // Al confirmar o rechazar un pago, cambian la lista y las cifras
  const alResolver = () => {
    porConfirmar.recargar()
    deudas.recargar()
  }

  const lista = porConfirmar.datos?.content

  return (
    <div className="space-y-10">
      <section>
        <h1 className="text-3xl font-bold tracking-tight">Pagos por confirmar</h1>
        <p className="mt-1 max-w-prose text-tinta/70">
          Clientes que pulsaron «Ya pagué» en Telegram. Revisa su voucher y que el dinero llegó, y confirma el pago.
        </p>
        <Problema error={porConfirmar.error} />
        {lista && lista.length === 0 && (
          <p className="mt-4 rounded-2xl border border-dashed border-linea px-4 py-6 text-tinta/70">
            No hay pagos por confirmar. Cuando un cliente reporte un pago, aparecerá aquí.
          </p>
        )}
        {lista && lista.length > 0 && (
          <ul className="mt-4 divide-y divide-linea rounded-2xl border border-linea bg-white/5">
            {lista.map((d) => <PagoPorConfirmar key={d.id} deuda={d} alResolver={alResolver} />)}
          </ul>
        )}
      </section>

      <Cifras deudas={deudas} envios={envios} />

      <div className="grid gap-10 lg:grid-cols-2">
        <GraficoDeudas resumen={deudas.datos} />
        <GraficoAvisos resumen={envios.datos} />
      </div>
    </div>
  )
}

function PagoPorConfirmar({ deuda, alResolver }) {
  const [estado, setEstado] = useState('listo')   // listo | enviando | confirmado
  const [error, setError] = useState(null)
  const [verVoucher, setVerVoucher] = useState(false)

  // PAGADA = el admin confirma · PENDIENTE = el dinero no llegó (vuelven los recordatorios)
  async function cambiar(nuevoEstado) {
    setEstado('enviando')
    setError(null)
    try {
      await api(`/api/deudas/${deuda.id}`, { method: 'PATCH', body: { estado: nuevoEstado } })
      if (nuevoEstado === 'PAGADA') {
        setEstado('confirmado')
        setTimeout(alResolver, 1400)   // deja ver el sello antes de quitar la fila
      } else {
        alResolver()
      }
    } catch (e) {
      setError(e.message)
      setEstado('listo')
    }
  }

  return (
    <li className="flex flex-wrap items-center gap-x-6 gap-y-3 px-4 py-4">
      <div className="min-w-48 flex-1">
        <p className="font-bold">{deuda.clienteNombre}</p>
        <p className="text-sm text-tinta/70">{deuda.concepto}, vence el {fecha(deuda.fechaVencimiento)}</p>
      </div>
      <p className="cifra text-lg font-bold">{dinero(deuda.monto)}</p>

      {deuda.comprobanteId ? (
        <button
          onClick={() => setVerVoucher((v) => !v)}
          aria-expanded={verVoucher}
          className="rounded-xl border border-linea bg-white/5 px-4 py-2 hover:bg-white/10"
        >
          {verVoucher ? 'Ocultar voucher' : 'Ver voucher'}
        </button>
      ) : (
        <p className="text-sm text-tinta/60">Sin voucher todavía</p>
      )}

      {estado === 'confirmado' ? (
        <Sello animado>Pagado</Sello>
      ) : (
        <div className="flex gap-2">
          <button
            onClick={() => cambiar('PAGADA')}
            disabled={estado === 'enviando'}
            className="rounded-xl bg-sello px-4 py-2 font-bold text-white shadow-lg shadow-sello/30 hover:bg-sello/85 disabled:opacity-60"
          >
            Confirmar pago
          </button>
          <button
            onClick={() => cambiar('PENDIENTE')}
            disabled={estado === 'enviando'}
            className="rounded-xl border border-linea bg-white/5 px-4 py-2 hover:bg-white/10 disabled:opacity-60"
          >
            No recibido
          </button>
        </div>
      )}
      {error && <p role="alert" className="w-full text-sm text-vencida">{error}</p>}
      {verVoucher && <Voucher deuda={deuda} />}
    </li>
  )
}

// El voucher se pide a ms-telegram, que lo descarga de Telegram en el momento.
// Si no es una imagen (PDF), <img> falla y se ofrece abrirlo en otra pestaña.
function Voucher({ deuda }) {
  const url = `${BASE}/api/telegram/comprobantes/${deuda.id}`
  const [falla, setFalla] = useState(false)
  return (
    <div className="w-full">
      {!falla && (
        <a href={url} target="_blank" rel="noreferrer" title="Abrir en tamaño completo">
          <img
            src={url}
            alt={`Voucher de ${deuda.clienteNombre} por ${deuda.concepto}`}
            onError={() => setFalla(true)}
            className="max-h-96 rounded-xl border border-linea bg-black/20 object-contain"
          />
        </a>
      )}
      <p className="mt-2 text-sm text-tinta/70">
        {falla ? 'No se puede mostrar aquí (puede ser un PDF). ' : `Enviado el ${fechaHora(deuda.comprobanteEn)}. `}
        <a href={url} target="_blank" rel="noreferrer" className="underline hover:text-tinta">
          Abrir voucher
        </a>
      </p>
    </div>
  )
}

function Cifras({ deudas, envios }) {
  const d = deudas.datos
  const e = envios.datos
  const cifras = [
    // color: tono del ícono, igual al significado del dato (mora = naranja, cobrado = verde)
    { nombre: 'Por cobrar', valor: d && dinero(d.montoPorCobrar), Icono: Wallet, color: 'text-sello bg-sello/15' },
    { nombre: 'Cobrado', valor: d && dinero(d.montoCobrado), Icono: CircleCheckBig, color: 'text-aldia bg-aldia/15' },
    { nombre: 'Deudas en mora', valor: d && d.vencidas + d.incumplidas, Icono: TriangleAlert, color: 'text-vencida bg-vencida/15' },
    { nombre: 'Avisos entregados en 30 días', valor: e && (e.enviados + e.fallidos === 0 ? 'Sin envíos' : `${e.tasaExito} %`), Icono: Send, color: 'text-sky-300 bg-sky-400/15' },
  ]
  return (
    <section aria-label="Cifras">
      <Problema error={deudas.error ?? envios.error} />
      <dl className="grid grid-cols-2 gap-4 md:grid-cols-4">
        {cifras.map((c) => (
          <div key={c.nombre} className="vidrio p-5">
            <dt className="text-sm text-tinta/70">
              {/* el ícono va dentro de <dt>: en una <dl> solo valen dt y dd */}
              <span aria-hidden="true" className={`mb-3 grid size-9 place-items-center rounded-xl ${c.color}`}>
                <c.Icono size={18} strokeWidth={2} />
              </span>
              {c.nombre}
            </dt>
            <dd className="cifra mt-1 font-titulo text-2xl font-bold">{c.valor ?? '…'}</dd>
          </div>
        ))}
      </dl>
    </section>
  )
}

function GraficoDeudas({ resumen }) {
  if (!resumen) return null
  const datos = [
    { nombre: 'Pendientes', n: resumen.pendientes, color: '#93A4C8' },
    { nombre: 'Vencidas', n: resumen.vencidas, color: '#FB923C' },
    { nombre: 'Incumplidas', n: resumen.incumplidas, color: '#F43F5E' },
    { nombre: 'Por confirmar', n: resumen.pagoReportado, color: '#FACC15' },
    { nombre: 'Pagadas', n: resumen.pagadas, color: '#4ADE80' },
  ]
  return (
    <figure>
      <figcaption className="font-titulo text-lg font-bold">Deudas por estado</figcaption>
      <div className="mt-3 h-64">
        <ResponsiveContainer>
          <BarChart data={datos} margin={{ left: -20, right: 8 }}>
            <CartesianGrid vertical={false} stroke="rgb(255 255 255 / 0.08)" />
            <XAxis dataKey="nombre" tick={{ fontSize: 12, fill: '#AEB6CC' }} stroke="rgb(255 255 255 / 0.15)" />
            <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#AEB6CC' }} stroke="rgb(255 255 255 / 0.15)" />
            <Tooltip formatter={(v) => [v, 'Deudas']} cursor={{ fill: 'rgb(255 255 255 / 0.05)' }} contentStyle={TOOLTIP} />
            <Bar dataKey="n" radius={[4, 4, 0, 0]}>
              {datos.map((d) => <Cell key={d.nombre} fill={d.color} />)}
            </Bar>
          </BarChart>
        </ResponsiveContainer>
      </div>
    </figure>
  )
}

// Globo del gráfico en vidrio oscuro
const TOOLTIP = { background: 'rgb(13 18 34 / 0.85)', border: '1px solid rgb(255 255 255 / 0.12)', borderRadius: 12, color: '#E7EBF5' }

// "2026-12-02" → "02/12"
const diaMes = (iso) => new Date(iso + 'T00:00').toLocaleDateString('es-PE', { day: '2-digit', month: '2-digit' })

function GraficoAvisos({ resumen }) {
  if (!resumen) return null
  const datos = resumen.porDia.map((d) => ({ ...d, dia: diaMes(d.fecha) }))
  return (
    <figure>
      <figcaption className="font-titulo text-lg font-bold">Avisos por día</figcaption>
      {datos.length === 0 ? (
        <p className="mt-3 text-tinta/70">Todavía no se ha enviado ningún aviso en los últimos 30 días.</p>
      ) : (
        <div className="mt-3 h-64">
          <ResponsiveContainer>
            <BarChart data={datos} margin={{ left: -20, right: 8 }}>
              <CartesianGrid vertical={false} stroke="rgb(255 255 255 / 0.08)" />
              <XAxis dataKey="dia" tick={{ fontSize: 12, fill: '#AEB6CC' }} stroke="rgb(255 255 255 / 0.15)" />
              <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#AEB6CC' }} stroke="rgb(255 255 255 / 0.15)" />
              <Tooltip cursor={{ fill: 'rgb(255 255 255 / 0.05)' }} contentStyle={TOOLTIP} />
              <Legend />
              <Bar dataKey="enviados" name="Entregados" stackId="avisos" fill="#4ADE80" />
              <Bar dataKey="fallidos" name="Fallidos" stackId="avisos" fill="#FB923C" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </figure>
  )
}