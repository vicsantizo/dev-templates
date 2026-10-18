import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'

import { exampleApi } from './example-api'

export const PAGE_SIZE = 10

export const exampleKeys = {
  all: ['examples'] as const,
  list: (page: number) => [...exampleKeys.all, 'list', page] as const,
}

export function useExamples(page: number) {
  return useQuery({
    queryKey: exampleKeys.list(page),
    queryFn: () => exampleApi.list(page, PAGE_SIZE),
    placeholderData: keepPreviousData, // keep the current page visible while the next one loads
  })
}

export function useCreateExample() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: exampleApi.create,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: exampleKeys.all }),
  })
}

export function useDeleteExample() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: exampleApi.remove,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: exampleKeys.all }),
  })
}
