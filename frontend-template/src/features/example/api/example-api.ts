import { api, type Schemas } from '@/lib/api-client'

// Types come from the backend's OpenAPI spec; regenerate with `pnpm api:pull && pnpm api:generate`.
export type Example = Schemas['ExampleResponse']
export type ExamplePage = Schemas['PageResponseExampleResponse']
export type CreateExampleRequest = Schemas['CreateExampleRequest']

/** Plain API calls. Components use the hooks in queries.ts, never these directly. */
export const exampleApi = {
  list: async (page: number, size: number): Promise<ExamplePage> => {
    const response = await api.get<ExamplePage>('/api/examples', { params: { page, size } })
    return response.data
  },

  create: async (body: CreateExampleRequest): Promise<Example> => {
    const response = await api.post<Example>('/api/examples', body)
    return response.data
  },

  remove: async (id: string): Promise<void> => {
    await api.delete(`/api/examples/${encodeURIComponent(id)}`)
  },
}
