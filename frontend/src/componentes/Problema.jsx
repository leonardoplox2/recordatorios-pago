export default function Problema({ error }) {
  if (!error) return null
  return (
    <p role="alert" className="mt-4 rounded-md border border-vencida/40 bg-vencida/5 px-4 py-3 text-vencida">
      No se pudo cargar: {error}. Revisa que el gateway (puerto 8080) esté encendido.
    </p>
  )
}