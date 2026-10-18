import '@testing-library/jest-dom/vitest'

import { cleanup } from '@testing-library/react'
import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import { afterEach } from 'vitest'

// init:example:begin
import example from '@/features/example/locales/en.json'
// init:example:end
import common from '@/i18n/locales/en/common.json'
import errors from '@/i18n/locales/en/errors.json'

// Tests get English translations synchronously, without lazy loading or language detection.
// Add each feature's en.json here, like the example below.
const en: Record<string, object> = { common, errors }
// init:example:begin
en.example = example
// init:example:end

void i18n.use(initReactI18next).init({
  lng: 'en',
  ns: Object.keys(en),
  defaultNS: 'common',
  resources: { en },
  interpolation: { escapeValue: false },
  react: { useSuspense: false },
})

afterEach(() => {
  cleanup()
})
