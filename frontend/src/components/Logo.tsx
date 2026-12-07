export function Logo({ size = 36 }: { size?: number }) {
  return (
    <span className="logo">
      <img src="/logo.svg" alt="" width={size} height={size} />
      <span className="logo__name">Wikiverse</span>
    </span>
  )
}
