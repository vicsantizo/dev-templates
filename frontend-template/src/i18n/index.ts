import i18n from 'i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import resourcesToBackend from 'i18next-resources-to-backend'
import { initReactI18next } from 'react-i18next'

import { supportedLanguages } from './languages'

type Translations = Record<string, unknown>
type Loader = () => Promise<{ default: Translations }>

// Shared namespaces: src/i18n/locales/<language>/<namespace>.json (common, errors)
const sharedLocales = import.meta.glob<{ default: Translations }>('./locales/*/*.json')
// One namespace per feature, named after its folder: src/features/<feature>/locales/<language>.json
const featureLocales = import.meta.glob<{ default: Translations }>('../features/*/locales/*.json')

/** Loads a namespace on first use, so each page downloads only its own translations. */
async function loadNamespace(language: string, namespace: string): Promise<Translations> {
  const loader: Loader | undefined =
    sharedLocales[`./locales/${language}/${namespace}.json`] ??
    featureLocales[`../features/${namespace}/locales/${language}.json`]
  if (!loader) throw new Error(`No translations for ${language}/${namespace}`)
  return (await loader()).default
}

void i18n
  .use(LanguageDetector)
  .use(resourcesToBackend(loadNamespace))
  .use(initReactI18next)
  .init({
    supportedLngs: supportedLanguages,
    fallbackLng: 'en',
    load: 'languageOnly', // es-ES and es-MX both use es
    ns: ['common', 'errors'],
    defaultNS: 'common',
    interpolation: { escapeValue: false }, // React already escapes
    detection: {
      order: ['localStorage', 'navigator'],
      lookupLocalStorage: 'language',
      caches: ['localStorage'],
    },
  })

i18n.on('languageChanged', (language) => {
  document.documentElement.lang = language
})

export default i18n
