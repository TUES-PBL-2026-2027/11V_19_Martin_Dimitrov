/** The heading of a page and the title of the browser tab. */
export function PageTitle({ children }: { children: string }) {
  return (
    <>
      <title>{`${children} - Notiflow`}</title>
      <h1>{children}</h1>
    </>
  )
}
