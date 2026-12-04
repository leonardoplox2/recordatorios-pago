import { useState } from 'react'
import { api } from '../api.js'
import { useApi } from '../useApi.js'
import { dinero, fechaHora } from '../formato.js'
import { botonPrincipal, botonSecundario, campo, marcoTabla } from '../estilos.js'
import Problema from '../componentes/Problema.jsx'
import Paginacion from '../componentes/Paginacion.jsx'
import AnalisisIA from '../componentes/AnalisisIA.jsx'

const SITUACION = {
  AL_DIA: { texto: 'Al día', clase: 'text-aldia' },
  CON_DEUDA: { texto: 'Con deuda', clase: 'text-tinta' },
  MOROSO: { texto: 'Moroso', clase: 'font-bold text-vencida' },
}

export default function Clientes() {
  const [busqueda, setBusqueda] = useState('')   // lo que se va escribiendo
  const [q, setQ] = useState('')                 // lo que se busca (al pulsar Buscar)
  const [pagina, setPagina] = useState(0)
  const [formAbierto, setFormAbierto] = useState(false)

  const clientes = useApi(`/api/clientes?q=${encodeURIComponent(q)}&page=${pagina}&size=15&sort=apellidos`)
  const telegram = useApi('/api/telegram/estado')   // para armar el enlace t.me/<bot>

  function buscar(e) {
    e.preventDefault()
    setPagina(0)
    setQ(busqueda.trim())
  }

  const lista = clientes.datos?.content

  return (
    <div>
      <div className="flex flex-wrap items-end justify-between gap-4">
        <h1 className="text-3xl font-bold tracking-tight">Clientes</h1>
        <button className={botonPrincipal} onClick={() => setFormAbierto((a) => !a)}>
          {formAbierto ? 'Cerrar formulario' : 'Nuevo cliente'}
        </button>
      </div>

      {formAbierto && (
        <NuevoCliente alGuardar={() => { setFormAbierto(false); clientes.recargar() }} />
      )}

      <form onSubmit={buscar} role="search" className="mt-6 flex max-w-md gap-2">
        <label htmlFor="buscar" className="sr-only">Buscar cliente</label>
        <input id="buscar" className={campo} placeholder="Nombre, apellido o DNI"
               value={busqueda} onChange={(e) => setBusqueda(e.target.value)} />
        <button className={botonSecundario}>Buscar</button>
      </form>

      <Problema error={clientes.error} />

      {lista && lista.length === 0 && (
        <p className="mt-6 text-tinta/70">
          {q ? `Ningún cliente coincide con «${q}».` : 'Aún no hay clientes. Registra el primero con «Nuevo cliente».'}
        </p>
      )}

      {lista && lista.length > 0 && (
        <div className={marcoTabla}>
          <table className="w-full text-left">
            <thead className="border-b border-linea text-sm text-tinta/70">
              <tr>
                <th className="px-4 py-3 font-normal">Cliente</th>
                <th className="px-4 py-3 font-normal">DNI</th>
                <th className="px-4 py-3 font-normal">Teléfono</th>
                <th className="px-4 py-3 font-normal">Situación</th>
                <th className="px-4 py-3 text-right font-normal">Debe</th>
                <th className="px-4 py-3 font-normal">Telegram</th>
                <th className="px-4 py-3"><span className="sr-only">Acciones</span></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-linea">
              {lista.map((c) => (
                <FilaCliente key={c.id} cliente={c} bot={telegram.datos?.botUsername} alCambiar={clientes.recargar} />
              ))}
            </tbody>
          </table>
        </div>
      )}

      <Paginacion pagina={clientes.datos?.page} alCambiar={setPagina} />
    </div>
  )
}

function FilaCliente({ cliente: c, bot, alCambiar }) {
  const [codigo, setCodigo] = useState(null)   // { codigo, expiraEn }
  const [error, setError] = useState(null)
  const [copiado, setCopiado] = useState(false)
  const [verIa, setVerIa] = useState(false)   // panel "Análisis IA" desplegado
  const situacion = SITUACION[c.estadoPago] ?? { texto: c.estadoPago ?? '—', clase: '' }   // estado nuevo o vacío: no romper la tabla

  async function vincular() {
    setError(null)
    try {
      setCodigo(await api(`/api/clientes/${c.id}/codigo-vinculacion`, { method: 'POST' }))
    } catch (e) {
      setError(e.message)
    }
  }

  async function eliminar() {
    if (!window.confirm(`¿Eliminar a ${c.nombres} ${c.apellidos}? Esta acción no se puede deshacer.`)) return
    setError(null)
    try {
      await api(`/api/clientes/${c.id}`, { method: 'DELETE' })
      alCambiar()
    } catch (e) {
      setError(e.message)   // 409 si tiene deudas sin pagar
    }
  }

  const enlace = codigo && bot ? `https://t.me/${bot}?start=${codigo.codigo}` : null

  async function copiar() {
    await navigator.clipboard.writeText(enlace)
    setCopiado(true)
  }

  return (
    <>
      <tr>
        <td className="px-4 py-3 font-bold">{c.apellidos}, {c.nombres}</td>
        <td className="cifra px-4 py-3">{c.dni}</td>
        <td className="px-4 py-3">{c.telefono ?? '—'}</td>
        <td className={`px-4 py-3 ${situacion.clase}`}>{situacion.texto}</td>
        <td className="cifra px-4 py-3 text-right">{dinero(c.montoPendiente)}</td>
        <td className="px-4 py-3">
          {c.telegramVinculado
            ? <span className="text-aldia">Vinculado</span>
            : <button className="text-sello underline underline-offset-2 hover:no-underline" onClick={vincular}>Vincular</button>}
        </td>
        <td className="whitespace-nowrap px-4 py-3 text-right">
          <button className="mr-4 text-sm font-bold text-sello hover:underline" aria-expanded={verIa} onClick={() => setVerIa((v) => !v)}>
            {verIa ? 'Ocultar análisis' : 'Análisis IA'}
          </button>
          <button className="text-sm text-tinta/60 hover:text-vencida" onClick={eliminar}>Eliminar</button>
        </td>
      </tr>

      {(codigo || error) && (
        <tr>
          <td colSpan={7} className="bg-black/20 px-4 py-3 text-sm">
            {error && <p role="alert" className="text-vencida">{error}</p>}
            {codigo && enlace && (
              <div className="flex flex-wrap items-center gap-3">
                <span>Envía este enlace al cliente. Sirve una sola vez, hasta el {fechaHora(codigo.expiraEn)}:</span>
                <code className="rounded bg-black/30 px-2 py-1">{enlace}</code>
                <button className={botonSecundario} onClick={copiar}>{copiado ? 'Copiado' : 'Copiar enlace'}</button>
              </div>
            )}
            {codigo && !enlace && (
              <p>
                Código de vinculación: <b className="cifra">{codigo.codigo}</b> (vale hasta el {fechaHora(codigo.expiraEn)}).
                El cliente debe enviar <code>/start {codigo.codigo}</code> al bot.
              </p>
            )}
          </td>
        </tr>
      )}

      {verIa && (
        <tr>
          <td colSpan={7} className="bg-black/20 px-4 py-5">
            <AnalisisIA cliente={c} />
          </td>
        </tr>
      )}
    </>
  )
}

const VACIO = { nombres: '', apellidos: '', dni: '', telefono: '', email: '', direccion: '' }

const CAMPOS = [
  { nombre: 'nombres', etiqueta: 'Nombres', requerido: true },
  { nombre: 'apellidos', etiqueta: 'Apellidos', requerido: true },
  { nombre: 'dni', etiqueta: 'DNI', requerido: true, patron: '\\d{8}', max: 8 },
  { nombre: 'telefono', etiqueta: 'Teléfono' },
  { nombre: 'email', etiqueta: 'Correo', tipo: 'email' },
  { nombre: 'direccion', etiqueta: 'Dirección' },
]

function NuevoCliente({ alGuardar }) {
  const [datos, setDatos] = useState(VACIO)
  const [error, setError] = useState(null)
  const [guardando, setGuardando] = useState(false)

  const cambiar = (e) => setDatos({ ...datos, [e.target.name]: e.target.value })

  async function guardar(e) {
    e.preventDefault()
    setGuardando(true)
    setError(null)
    try {
      await api('/api/clientes', { method: 'POST', body: datos })
      alGuardar()
    } catch (err) {
      setError(err.message)   // p. ej. 409 "DNI ya registrado" o 400 con el campo que falló
    } finally {
      setGuardando(false)
    }
  }

  return (
    <form onSubmit={guardar} className="mt-6 grid gap-4 rounded-2xl border border-linea bg-white/5 p-5 sm:grid-cols-2 lg:grid-cols-3">
      {CAMPOS.map((f) => (
        <label key={f.nombre} className="text-sm">
          <span className="mb-1 block">
            {f.etiqueta}{f.requerido && <span className="text-vencida"> *</span>}
          </span>
          <input name={f.nombre} value={datos[f.nombre]} onChange={cambiar} className={campo}
                 required={f.requerido} type={f.tipo ?? 'text'} pattern={f.patron} maxLength={f.max}
                 inputMode={f.nombre === 'dni' ? 'numeric' : undefined} />
        </label>
      ))}
      {error && <p role="alert" className="text-vencida sm:col-span-2 lg:col-span-3">{error}</p>}
      <div className="sm:col-span-2 lg:col-span-3">
        <button className={botonPrincipal} disabled={guardando}>{guardando ? 'Guardando…' : 'Guardar cliente'}</button>
      </div>
    </form>
  )
}