// Saves the backend's OpenAPI spec to openapi/openapi.json; `pnpm api:generate` then rebuilds the types.
// OPENAPI_URL defaults to the backend running locally (backend repo: ./mvnw spring-boot:run).
import { writeFile } from 'node:fs/promises'

const url = process.env.OPENAPI_URL ?? 'http://localhost:8080/v3/api-docs'
const response = await fetch(url)
if (!response.ok) {
  console.error(`Could not fetch ${url}: HTTP ${response.status}. Is the backend running?`)
  process.exit(1)
}
const spec = await response.json()
await writeFile('openapi/openapi.json', JSON.stringify(spec, null, 2) + '\n')
console.log(`Saved openapi/openapi.json from ${url}`)
