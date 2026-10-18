import 'i18next'

// init:example:begin
import type example from '@/features/example/locales/en.json'

// init:example:end
import type common from './locales/en/common.json'
import type errors from './locales/en/errors.json'

/**
 * Typed translation keys: English is the source of truth, so a missing or misspelled key fails `pnpm typecheck`.
 * Add each new feature namespace here.
 */
declare module 'i18next' {
  interface CustomTypeOptions {
    defaultNS: 'common'
    resources: {
      common: typeof common
      errors: typeof errors
      // init:example:begin
      example: typeof example
      // init:example:end
    }
  }
}
