/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** The backend's base URL as the browser sees it, e.g. http://localhost:8080 */
  readonly VITE_API_URL: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
