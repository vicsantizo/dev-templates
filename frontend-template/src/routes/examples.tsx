import { createFileRoute } from '@tanstack/react-router'
import { z } from 'zod'

import { ExamplesPage } from '@/features/example'

// URL state lives in the router: ?page=2 is validated here and survives reloads and sharing.
const searchSchema = z.object({
  page: z.number().int().min(0).default(0).catch(0),
})

export const Route = createFileRoute('/examples')({
  validateSearch: searchSchema,
  component: ExamplesRoute,
})

// Routes stay thin: they read URL state and hand it to the feature.
function ExamplesRoute() {
  const { page } = Route.useSearch()
  const navigate = Route.useNavigate()
  return (
    <ExamplesPage
      page={page}
      onPageChange={(next) => {
        void navigate({ search: { page: next } })
      }}
    />
  )
}
