import { useTranslation } from 'react-i18next'

import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { useErrorText } from '@/i18n/errors'
import { ApiRequestError } from '@/lib/api-client'

import { useDeleteExample, useExamples } from '../api/queries'
import { CreateExampleForm } from './CreateExampleForm'

interface ExamplesPageProps {
  /** Zero-based page, owned by the route's search params (?page=). */
  page: number
  onPageChange: (page: number) => void
}

export function ExamplesPage({ page, onPageChange }: ExamplesPageProps) {
  const { t } = useTranslation('example')
  const errorText = useErrorText()
  const examples = useExamples(page)
  const deleteExample = useDeleteExample()

  return (
    <div className="grid gap-6 md:grid-cols-[1fr_2fr]">
      <Card>
        <CardHeader>
          <CardTitle>{t('form.title')}</CardTitle>
        </CardHeader>
        <CardContent>
          <CreateExampleForm />
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>{t('title')}</CardTitle>
        </CardHeader>
        <CardContent className="grid gap-4">
          {examples.error instanceof ApiRequestError && (
            <p role="alert" className="text-sm text-destructive">
              {errorText(examples.error.error)}
            </p>
          )}

          {examples.data?.items.length === 0 && (
            <p className="text-sm text-muted-foreground">{t('empty')}</p>
          )}

          <ul className="grid gap-2">
            {examples.data?.items.map((example) => (
              <li
                key={example.id}
                className="flex items-start justify-between gap-4 rounded-md border p-3"
              >
                <div className="grid gap-1">
                  <span className="font-medium">{example.name}</span>
                  {example.description && (
                    <span className="text-sm text-muted-foreground">{example.description}</span>
                  )}
                  <span className="text-xs text-muted-foreground">
                    {t('createdAt', { date: new Date(example.createdAt) })}
                  </span>
                </div>
                <Button
                  variant="outline"
                  size="sm"
                  disabled={deleteExample.isPending}
                  onClick={() => {
                    deleteExample.mutate(example.id)
                  }}
                >
                  {t('delete')}
                </Button>
              </li>
            ))}
          </ul>

          {examples.data && examples.data.totalPages > 1 && (
            <div className="flex items-center justify-between gap-2 text-sm">
              <Button
                variant="outline"
                size="sm"
                disabled={page === 0}
                onClick={() => {
                  onPageChange(page - 1)
                }}
              >
                {t('pagination.previous')}
              </Button>
              <span className="text-muted-foreground">
                {t('pagination.summary', {
                  page: page + 1,
                  pages: examples.data.totalPages,
                  count: examples.data.totalItems,
                })}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={page + 1 >= examples.data.totalPages}
                onClick={() => {
                  onPageChange(page + 1)
                }}
              >
                {t('pagination.next')}
              </Button>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
