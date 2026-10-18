import { useTranslation } from 'react-i18next'

import type { ApiError } from '@/lib/api-client'

import errorsEn from './locales/en/errors.json'

type TranslatedErrorCode = keyof typeof errorsEn

function isTranslated(code: string): code is TranslatedErrorCode {
  return Object.hasOwn(errorsEn, code)
}

/**
 * Returns a function that turns a backend error into user-facing text: the translation of its code, or the backend's
 * English message when the code has no translation yet.
 */
export function useErrorText() {
  const { t } = useTranslation('errors')
  return (error: ApiError) => (isTranslated(error.code) ? t(error.code) : error.message)
}
