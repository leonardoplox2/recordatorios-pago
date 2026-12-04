import { useState } from 'react'
import { Sparkles } from 'lucide-react'
import { api } from '../api.js'
import { useApi } from '../useApi.js'
import { botonSecundario } from '../estilos.js'

const COLOR_NIVEL = { BAJO: 'text-aldia', MEDIO: 'text-confirmar', ALTO: 'text-vencida' }
const TONO = { AMABLE: 'amable', CORDIAL: 'cordial', FIRME: 'firme' }

// [-3, 0, 3] → "−3, 0 y +3"
function listaDias(dias) {
  const t = dias.map((d) => (d > 0 ? `+${d}` : d < 0 ? `−${-d}` : '0'))
  return t.length > 1 ? `${t.slice(0, -1).join(', ')} y ${t.at(-1)}` : t.join('')
}

// Muestra lo que decide la IA para un cliente: riesgo, por qué, estrategia y un mensaje de ejemplo
export default function AnalisisIA({ cliente }) {
  const estrategia = useApi(`/api/ia/estrategias/${cliente.id}`)
  const deudas = useApi(`/api/clientes/${cliente.id}/deudas`)
  const [mensaje, setMensaje] = useState(null)
  const [redactando, setRedactando] = useState(false)
  const [error, setError] = useState(null)

  async function verMensaje() {
    // Usa la primera deuda pendiente del cliente; si no tiene, una de ejemplo
    const lista = Array.isArray(deudas.datos) ? deudas.datos : (deudas.datos?.content ?? [])
    const d = lista.find((x) => x.estado !== 'PAGADA')
    const enUnaSemana = new Date(Date.now() + 7 * 864e5).toISOString().slice(0, 10)
    setRedactando(true)
    setError(null)
    try {
      setMensaje(await api('/api/ia/mensajes', {
        method: 'POST',
        body: {
          clienteNombre: cliente.nombres,   // solo el nombre de pila: a la IA no van DNI ni teléfono
          concepto: d?.concepto ?? 'Cuota de ejemplo',
          monto: d?.monto ?? 100,
          fechaVencimiento: d?.fechaVencimiento ?? enUnaSemana,
          nivel: estrategia.datos?.nivel,
        },
      }))
    } catch (e) {
      setError(e.message)
    } finally {
      setRedactando(false)
    }
  }

  if (estrategia.error) return <p role="alert" className="text-vencida">{estrategia.error}</p>
  if (!estrategia.datos) return <p className="text-tinta/60">La IA está analizando al cliente…</p>

  const e = estrategia.datos
  return (
    <div className="grid gap-6 md:grid-cols-2">
      <section>
        <h3 className="flex flex-wrap items-center gap-2 text-lg font-bold">
          <Sparkles size={18} className="text-sello" aria-hidden="true" />
          Riesgo <span className={COLOR_NIVEL[e.nivel]}>{e.nivel}</span>
          <span className="cifra text-sm font-normal text-tinta/60">puntaje {e.puntaje} de 100</span>
        </h3>
        {/* Barra del puntaje: 0 = paga siempre a tiempo, 100 = riesgo máximo */}
        <div className="mt-2 h-1.5 overflow-hidden rounded-full bg-white/10" aria-hidden="true">
          <div className="h-full rounded-full bg-sello" style={{ width: `${e.puntaje}%` }} />
        </div>

        <p className="mt-4 text-sm text-tinta/60">Por qué</p>
        <ul className="mt-1 space-y-1">
          {(e.explicacion ?? []).map((x) => <li key={x}>• {x}</li>)}
        </ul>

        <p className="mt-4 text-sm text-tinta/60">Estrategia recomendada</p>
        <p className="mt-1">
          {e.diasRelativos.length} avisos ({listaDias(e.diasRelativos)} días respecto al vencimiento)
          a las {String(e.horaEnvio).slice(0, 5)}, con tono {TONO[e.tono] ?? e.tono}.
        </p>
      </section>

      <section>
        <button className={botonSecundario} onClick={verMensaje} disabled={redactando || !deudas.datos && !deudas.error}>
          {redactando ? 'La IA está redactando…' : mensaje ? 'Redactar otro' : 'Ver mensaje de ejemplo'}
        </button>
        {error && <p role="alert" className="mt-2 text-vencida">{error}</p>}
        {mensaje && (
          <figure className="mt-3 rounded-2xl border border-linea bg-black/20 p-4">
            <blockquote className="whitespace-pre-line">{mensaje.texto}</blockquote>
            <figcaption className={`mt-3 text-sm ${mensaje.generadoPorIa ? 'text-aldia' : 'text-confirmar'}`}>
              {mensaje.generadoPorIa ? 'Redactado por la IA (Ollama, qwen2.5)' : 'Plantilla de respaldo: la IA no respondió'}
            </figcaption>
          </figure>
        )}
      </section>
    </div>
  )
}
