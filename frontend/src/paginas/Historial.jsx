import { useState } from 'react'
import { useApi } from '../useApi'
import { useNombres } from '../useNombres'
import { fechaHora } from '../formato'
import { campo, chip, marcoTabla } from '../estilos'
import Paginacion from '../componentes/Paginacion'
import Problema from '../componentes/Problema'

const CATEGORIAS = [['', 'Todo'], ['NOTIFICACION', 'Avisos'], ['RESPUESTA', 'Respuestas']]

// tipo técnico → frase que entiende el administrador
const QUE_PASO = {
  ENVIADO: 'Aviso entregado',
  FALLIDO: 'Aviso no entregado',
  YA_PAGUE: 'Reportó un pago',
  PRORROGA: 'Pidió prórroga',
  CONSULTA: 'Consultó sus deudas',
  TEXTO: 'Escribió un mensaje',
  VINCULACION: 'Vinculó su Telegram',
  COMPROBANTE: 'Envió su voucher',
  DESCONOCIDO: 'Respuesta sin tipo',
}

export default function Historial() {
  const [categoria, setCategoria] = useState('')
  const [desde, setDesde] = useState('')
  const [hasta, setHasta] = useState('')
  const [pagina, setPagina] = useState(0)
  const { cliente } = useNombres()

  // Solo se envían los filtros con valor (vacío = el backend usa sus valores por defecto)
  const params = new URLSearchParams({ page: pagina, size: 20 })
  if (categoria) params.set('categoria', categoria)
  if (desde) params.set('desde', desde)
  if (hasta) params.set('hasta', hasta)
  const { datos, error, cargando } = useApi(`/api/seguimiento/eventos?${params}`)

  // Cualquier cambio de filtro vuelve a la primera página
  const filtrar = setter => valor => { setter(valor); setPagina(0) }

  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Historial</h1>
        <p className="mt-1 max-w-prose text-tinta/70">Avisos enviados y respuestas de los clientes por Telegram, del más reciente al más antiguo.</p>
      </div>

      <div className="flex flex-wrap items-end gap-4">
        <div className="flex gap-2">
          {CATEGORIAS.map(([valor, texto]) => (
            <button key={valor} aria-pressed={categoria === valor} onClick={() => filtrar(setCategoria)(valor)}
              className={chip(categoria === valor)}>
              {texto}
            </button>
          ))}
        </div>
        <label className="text-sm">Desde
          <input type="date" className={campo} value={desde} onChange={e => filtrar(setDesde)(e.target.value)} />
        </label>
        <label className="text-sm">Hasta
          <input type="date" className={campo} value={hasta} onChange={e => filtrar(setHasta)(e.target.value)} />
        </label>
      </div>

      {/* desde > hasta → el backend responde 400 y aquí se ve su mensaje */}
      {error && <Problema error={error} />}
      {cargando && <p>Cargando…</p>}

      {datos && (datos.content.length === 0 ? (
        <p className="text-tinta/70">No hay movimientos en este rango.</p>
      ) : (
        <div className={marcoTabla}>
        <table className="w-full text-left [&_td]:px-4 [&_td]:py-3 [&_th]:px-4 [&_th]:py-3 [&_th]:font-normal">
          <thead className="border-b border-linea text-sm text-tinta/70">
            <tr><th>Fecha</th><th>Cliente</th><th>Qué pasó</th><th>Detalle</th></tr>
          </thead>
          <tbody className="divide-y divide-linea">
            {datos.content.map(e => (
              <tr key={e.id} className="align-top">
                <td className="cifra py-3 whitespace-nowrap">{fechaHora(e.fecha)}</td>
                <td>{cliente(e.clienteId)}</td>
                <td className={e.tipo === 'FALLIDO' ? 'text-vencida' : ''}>{QUE_PASO[e.tipo] ?? e.tipo}</td>
                <td className="max-w-md break-words text-tinta/80">{e.detalle ?? '—'}</td>
              </tr>
            ))}
          </tbody>
        </table>
        </div>
      ))}

      {datos && <Paginacion pagina={datos.page} alCambiar={setPagina} />}
    </section>
  )
}