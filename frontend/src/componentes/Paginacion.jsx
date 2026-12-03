import { botonSecundario } from '../estilos.js'

// "pagina" es el objeto page de Spring: { number, totalPages, ... }
export default function Paginacion({ pagina, alCambiar }) {
  if (!pagina || pagina.totalPages <= 1) return null
  return (
    <nav aria-label="Páginas" className="mt-4 flex items-center gap-3 text-sm">
      <button className={botonSecundario} disabled={pagina.number === 0} onClick={() => alCambiar(pagina.number - 1)}>
        Anterior
      </button>
      <span>Página {pagina.number + 1} de {pagina.totalPages}</span>
      <button className={botonSecundario} disabled={pagina.number + 1 >= pagina.totalPages} onClick={() => alCambiar(pagina.number + 1)}>
        Siguiente
      </button>
    </nav>
  )
}