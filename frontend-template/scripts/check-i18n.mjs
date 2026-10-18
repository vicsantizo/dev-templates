// Fails when a translation key exists in one language and not in the other (`pnpm i18n:check`, run in CI).
// Compares every shared namespace (src/i18n/locales/<lang>/*.json) and every feature (src/features/*/locales/<lang>.json).
import { readdir, readFile } from 'node:fs/promises'
import { join } from 'node:path'

const languages = ['en', 'es']

function keys(object, prefix = '') {
  return Object.entries(object).flatMap(([key, value]) =>
    value !== null && typeof value === 'object'
      ? keys(value, `${prefix}${key}.`)
      : [`${prefix}${key}`],
  )
}

async function load(file) {
  return keys(JSON.parse(await readFile(file, 'utf8')))
}

const groups = []
for (const namespace of await readdir('src/i18n/locales/en')) {
  groups.push({
    name: `i18n/${namespace}`,
    files: languages.map((l) => join('src/i18n/locales', l, namespace)),
  })
}
const features = await readdir('src/features', { withFileTypes: true }).catch(() => [])
for (const feature of features.filter((entry) => entry.isDirectory()).map((entry) => entry.name)) {
  groups.push({
    name: `features/${feature}`,
    files: languages.map((l) => join('src/features', feature, 'locales', `${l}.json`)),
  })
}

let problems = 0
for (const group of groups) {
  const sets = await Promise.all(
    group.files.map(async (file) => new Set(await load(file).catch(() => []))),
  )
  const all = new Set(sets.flatMap((set) => [...set]))
  for (const key of all) {
    sets.forEach((set, index) => {
      if (!set.has(key)) {
        console.error(`${group.name}: "${key}" is missing in ${languages[index]}`)
        problems++
      }
    })
  }
}

if (problems > 0) {
  console.error(`\n${problems} missing translation(s).`)
  process.exit(1)
}
console.log(`Translations complete for ${languages.join(', ')} (${groups.length} namespaces).`)
