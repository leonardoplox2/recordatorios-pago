import { NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { BellRing, History, LayoutDashboard, ReceiptText, Users } from 'lucide-react'
import Panel from './paginas/Panel.jsx'
import Clientes from './paginas/Clientes.jsx'
import Deudas from './paginas/Deudas.jsx'
import Avisos from './paginas/Avisos.jsx'
import Historial from './paginas/Historial.jsx'

const SECCIONES = [
  { ruta: '/', nombre: 'Panel', Icono: LayoutDashboard },
  { ruta: '/clientes', nombre: 'Clientes', Icono: Users },
  { ruta: '/deudas', nombre: 'Deudas', Icono: ReceiptText },
  { ruta: '/avisos', nombre: 'Avisos', Icono: BellRing },
  { ruta: '/historial', nombre: 'Historial', Icono: History },
]

export default function App() {
  const { pathname } = useLocation()   // cambia de valor al navegar → reinicia el fundido
  return (
    <div className="min-h-screen gap-6 p-4 md:flex md:p-6">
      {/* Barra lateral: panel de vidrio flotante (en celular queda arriba) */}
      <nav className="vidrio mb-4 py-3 md:sticky md:top-6 md:mb-0 md:w-56 md:shrink-0 md:self-start">
        <div className="flex items-center gap-3 px-5 py-3">
          {/* Marca: inicial en un cuadro violeta, como un sello pequeño */}
          <span aria-hidden="true" className="grid size-9 shrink-0 place-items-center rounded-xl bg-sello font-titulo font-bold text-white shadow-lg shadow-sello/30">R</span>
          <p className="font-titulo font-bold leading-tight">Recordatorios<span className="block text-sm font-normal text-tinta/60">de pago</span></p>
        </div>
        <ul className="flex gap-1 overflow-x-auto px-2 md:flex-col">
          {SECCIONES.map((s) => (
            <li key={s.ruta}>
              <NavLink
                to={s.ruta}
                end={s.ruta === '/'}
                className={({ isActive }) =>
                  'flex items-center gap-3 whitespace-nowrap rounded-xl px-4 py-2.5 transition-colors ' +
                  (isActive ? 'bg-white/15 font-bold text-white shadow-[inset_0_1px_0_rgb(255_255_255/0.1)]' : 'text-tinta/65 hover:bg-white/5 hover:text-white')
                }
              >
                {/* aria-hidden: el texto ya dice la sección; el ícono es solo visual */}
                <s.Icono size={18} strokeWidth={1.75} aria-hidden="true" />
                {s.nombre}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>

      {/* Contenido: otro panel de vidrio grande */}
      <main className="vidrio min-w-0 flex-1 p-5 md:p-8">
        <div key={pathname} className="pagina-entra">
        <Routes>
          <Route path="/" element={<Panel />} />
          <Route path="/clientes" element={<Clientes />} />
          <Route path="/deudas" element={<Deudas />} />
          <Route path="/avisos" element={<Avisos />} />
          <Route path="/historial" element={<Historial />} />
        </Routes>
        </div>
      </main>
    </div>
  )
}