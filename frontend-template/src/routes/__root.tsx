import type { QueryClient } from '@tanstack/react-query'
import { createRootRouteWithContext, Link, Outlet } from '@tanstack/react-router'
import { Suspense } from 'react'
import { useTranslation } from 'react-i18next'

import { LanguageSwitcher } from '@/components/LanguageSwitcher'

export interface RouterContext {
  queryClient: QueryClient
}

export const Route = createRootRouteWithContext<RouterContext>()({
  component: RootLayout,
  notFoundComponent: NotFound,
})

function RootLayout() {
  return (
    // Translations load on demand; Suspense shows the fallback until a page's namespace has arrived.
    <Suspense fallback={<Loading />}>
      <Shell />
    </Suspense>
  )
}

function Shell() {
  const { t } = useTranslation()
  const linkClass = 'text-muted-foreground hover:text-foreground [&.active]:text-foreground'

  return (
    <div className="min-h-screen">
      <header className="border-b">
        <nav className="mx-auto flex max-w-5xl items-center gap-6 px-4 py-3">
          <span className="font-semibold">{t('app.name')}</span>
          <Link to="/" className={linkClass} activeOptions={{ exact: true }}>
            {t('nav.home')}
          </Link>
          {/* init:example:begin */}
          <Link to="/examples" className={linkClass}>
            {t('nav.examples')}
          </Link>
          {/* init:example:end */}
          <div className="ml-auto">
            <LanguageSwitcher />
          </div>
        </nav>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
        <Suspense fallback={<Loading />}>
          <Outlet />
        </Suspense>
      </main>
    </div>
  )
}

function Loading() {
  // Shown before any translation has loaded, so it can't be translated itself.
  return <div aria-busy="true" className="p-8" />
}

function NotFound() {
  const { t } = useTranslation()
  return <p className="text-muted-foreground">{t('notFound')}</p>
}
