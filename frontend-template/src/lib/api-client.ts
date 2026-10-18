import axios, { AxiosError } from 'axios'

import type { components } from '@/lib/api/schema'

/** Types generated from the backend's OpenAPI spec (`pnpm api:pull && pnpm api:generate`). */
export type Schemas = components['schemas']
export type ApiError = Schemas['ApiError']
export type FieldViolation = Schemas['FieldViolation']

/** The backend's envelope: every endpoint returns `ApiResponse<T>`. */
interface ApiEnvelope {
  success: boolean
  data?: unknown
  error?: ApiError
  timestamp: string
}

/** Every failed call, whether the backend answered with an error or couldn't be reached. */
export class ApiRequestError extends Error {
  constructor(
    readonly error: ApiError,
    readonly status?: number,
  ) {
    super(error.message)
    this.name = 'ApiRequestError'
  }
}

/** The one frontend-only error code: the backend could not be reached. */
export const NETWORK_ERROR = 'NETWORK_ERROR'

function isEnvelope(body: unknown): body is ApiEnvelope {
  return typeof body === 'object' && body !== null && 'success' in body && 'timestamp' in body
}

/**
 * The shared axios instance. Responses are unwrapped, so `response.data` is the endpoint's payload, not the envelope.
 * Only TanStack Query hooks (features/<feature>/api/) call it.
 */
export const api = axios.create({ baseURL: import.meta.env.VITE_API_URL })

api.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') return response // file downloads skip the envelope
    const body: unknown = response.data
    if (!isEnvelope(body)) return response
    if (!body.success && body.error) throw new ApiRequestError(body.error, response.status)
    return { ...response, data: body.data }
  },
  (error: unknown) => {
    if (error instanceof AxiosError) {
      const body: unknown = error.response?.data
      if (isEnvelope(body) && body.error) {
        throw new ApiRequestError(body.error, error.response?.status)
      }
      throw new ApiRequestError(
        { code: NETWORK_ERROR, message: error.message, details: [] },
        error.response?.status,
      )
    }
    throw error
  },
)
