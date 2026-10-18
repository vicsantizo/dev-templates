import { AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, describe, expect, it } from 'vitest'

import { api, ApiRequestError, NETWORK_ERROR } from './api-client'

const originalAdapter = api.defaults.adapter

function respondWith(status: number, data: unknown) {
  api.defaults.adapter = (config: InternalAxiosRequestConfig) => {
    const response: AxiosResponse = { data, status, statusText: '', headers: {}, config }
    if (status >= 400) {
      return Promise.reject(
        new AxiosError('Request failed', 'ERR_BAD_RESPONSE', config, null, response),
      )
    }
    return Promise.resolve(response)
  }
}

afterEach(() => {
  api.defaults.adapter = originalAdapter
})

describe('api client', () => {
  it('unwraps the envelope so callers get the payload', async () => {
    respondWith(200, { success: true, data: { id: '1' }, timestamp: '2026-10-17T10:00:00Z' })
    const response = await api.get('/api/examples/1')
    expect(response.data).toEqual({ id: '1' })
  })

  it('turns an error envelope into ApiRequestError with the backend code', async () => {
    respondWith(404, {
      success: false,
      error: { code: 'EXAMPLE_NOT_FOUND', message: 'The example does not exist.', details: [] },
      timestamp: '2026-10-17T10:00:00Z',
    })
    const error: unknown = await api.get('/api/examples/missing').catch((e: unknown) => e)
    expect(error).toBeInstanceOf(ApiRequestError)
    expect(error).toMatchObject({ status: 404, error: { code: 'EXAMPLE_NOT_FOUND' } })
  })

  it('reports an unreachable backend as NETWORK_ERROR', async () => {
    api.defaults.adapter = (config: InternalAxiosRequestConfig) =>
      Promise.reject(new AxiosError('Network Error', 'ERR_NETWORK', config))
    const error: unknown = await api.get('/api/examples').catch((e: unknown) => e)
    expect(error).toMatchObject({ error: { code: NETWORK_ERROR } })
  })
})
