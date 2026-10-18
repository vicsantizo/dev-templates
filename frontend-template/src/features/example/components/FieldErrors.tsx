import { useTranslation } from 'react-i18next'

import { isFormMessage } from '../schemas'

/** Shows a field's errors: translation keys from the Zod schema are translated, server messages shown as sent. */
export function FieldErrors({ id, errors }: { id: string; errors: unknown[] }) {
  const { t } = useTranslation('example')
  const messages = errors
    .map((error) =>
      typeof error === 'object' && error !== null && 'message' in error ? error.message : error,
    )
    .filter((message): message is string => typeof message === 'string')
  const unique = [...new Set(messages)]
  if (unique.length === 0) return null

  return (
    <p id={id} role="alert" className="text-sm text-destructive">
      {unique.map((message) => (isFormMessage(message) ? t(message) : message)).join(' ')}
    </p>
  )
}
