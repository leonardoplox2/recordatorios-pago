import { useMemo } from 'react'
import { useApi } from './useApi'

// Carga clientes y deudas una vez y arma mapas id → texto
export function useNombres() {
  const clientes = useApi('/api/clientes?size=500')
  const deudas = useApi('/api/deudas?size=500')

  return useMemo(() => {
    const c = new Map((clientes.datos?.content ?? []).map(x => [x.id, `${x.nombres} ${x.apellidos}`]))
    const d = new Map((deudas.datos?.content ?? []).map(x => [x.id, x.concepto]))
    return {
      cliente: id => c.get(id) ?? (id ? `Cliente ${id}` : '—'),   // si se borró, al menos el id
      deuda: id => d.get(id) ?? (id ? `Deuda ${id}` : '—'),
    }
  }, [clientes.datos, deudas.datos])
}