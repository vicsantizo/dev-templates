import { useForm } from '@tanstack/react-form'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { useErrorText } from '@/i18n/errors'
import { type ApiError, ApiRequestError } from '@/lib/api-client'

import { useCreateExample } from '../api/queries'
import { type CreateExampleValues, createExampleSchema } from '../schemas'
import { FieldErrors } from './FieldErrors'

const fields = ['name', 'description'] as const satisfies readonly (keyof CreateExampleValues)[]

function isField(name: string): name is (typeof fields)[number] {
  return (fields as readonly string[]).includes(name)
}

export function CreateExampleForm() {
  const { t } = useTranslation('example')
  const errorText = useErrorText()
  const createExample = useCreateExample()
  const [serverError, setServerError] = useState<ApiError | null>(null)

  const form = useForm({
    defaultValues: { name: '', description: '' } satisfies CreateExampleValues,
    validators: { onChange: createExampleSchema, onSubmit: createExampleSchema },
    onSubmit: async ({ value, formApi }) => {
      setServerError(null)
      try {
        await createExample.mutateAsync({
          name: value.name.trim(),
          description: value.description || undefined,
        })
        formApi.reset()
      } catch (error) {
        if (!(error instanceof ApiRequestError)) throw error
        setServerError(error.error)
        // VALIDATION_ERROR details point at fields: show each message under its field.
        for (const detail of error.error.details) {
          if (isField(detail.field)) {
            formApi.setFieldMeta(detail.field, (meta) => ({
              ...meta,
              errorMap: { ...meta.errorMap, onServer: detail.message },
            }))
          }
        }
      }
    },
  })

  return (
    <form
      noValidate
      className="grid gap-4"
      onSubmit={(event) => {
        event.preventDefault()
        void form.handleSubmit()
      }}
    >
      <form.Field name="name">
        {(field) => (
          <div className="grid gap-2">
            <Label htmlFor={field.name}>{t('form.name')}</Label>
            <Input
              id={field.name}
              name={field.name}
              value={field.state.value}
              onBlur={field.handleBlur}
              onChange={(event) => {
                field.handleChange(event.target.value)
              }}
              aria-invalid={field.state.meta.errors.length > 0}
              aria-describedby={`${field.name}-errors`}
            />
            <FieldErrors id={`${field.name}-errors`} errors={field.state.meta.errors} />
          </div>
        )}
      </form.Field>

      <form.Field name="description">
        {(field) => (
          <div className="grid gap-2">
            <Label htmlFor={field.name}>{t('form.description')}</Label>
            <Input
              id={field.name}
              name={field.name}
              value={field.state.value}
              onBlur={field.handleBlur}
              onChange={(event) => {
                field.handleChange(event.target.value)
              }}
              aria-invalid={field.state.meta.errors.length > 0}
              aria-describedby={`${field.name}-errors`}
            />
            <FieldErrors id={`${field.name}-errors`} errors={field.state.meta.errors} />
          </div>
        )}
      </form.Field>

      {serverError && (
        <p role="alert" className="text-sm text-destructive">
          {errorText(serverError)}
        </p>
      )}

      <form.Subscribe selector={(state) => state.isSubmitting}>
        {(isSubmitting) => (
          <Button type="submit" disabled={isSubmitting} className="justify-self-start">
            {isSubmitting ? t('form.submitting') : t('form.submit')}
          </Button>
        )}
      </form.Subscribe>
    </form>
  )
}
