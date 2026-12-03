import { useEffect, useState } from 'react'
import { api } from './api.js'

// Carga "ruta" y la vuelve a cargar cuando cambia o cuando se llama a recargar()
export function useApi(ruta) {
  const [resultado, setResultado] = useState({ datos: null, error: null, ruta: null })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let vigente = true   // si la ruta cambia antes de responder, se ignora la respuesta vieja
    api(ruta)
      .then((datos) => vigente && setResultado({ datos, error: null, ruta }))
      .catch((e) => vigente && setResultado({ datos: null, error: e.message, ruta }))
    return () => { vigente = false }
  }, [ruta, version])

  return {
    datos: resultado.datos,
    error: resultado.error,
    cargando: resultado.ruta !== ruta,
    recargar: () => setVersion((v) => v + 1),
  }
}