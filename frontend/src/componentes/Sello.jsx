export default function Sello({ children, animado = false }) {
  return <span className={'sello' + (animado ? ' sello-animado' : '')}>{children}</span>
}