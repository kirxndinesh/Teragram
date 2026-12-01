import { readFileSync, existsSync } from 'node:fs'
import { resolve } from 'node:path'
import basicSsl from '@vitejs/plugin-basic-ssl'
import { defineConfig } from 'vite'

// Telegram API credentials come from the project's local.properties (never committed),
// the same file the Kotlin apps read (RULES.md §3).
function localProperties(): Record<string, string> {
  const file = resolve(import.meta.dirname, '../local.properties')
  if (!existsSync(file)) return {}
  const out: Record<string, string> = {}
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    const m = /^\s*([A-Za-z0-9_.]+)\s*=\s*(.*)\s*$/.exec(line)
    if (m && !line.trimStart().startsWith('#')) out[m[1]] = m[2]
  }
  return out
}

export default defineConfig(({ mode }) => {
  const props = localProperties()
  const apiId = /^\d+$/.test(props.TG_API_ID ?? '') ? Number(props.TG_API_ID) : 0
  const apiHash = /^[A-Za-z0-9]+$/.test(props.TG_API_HASH ?? '') ? props.TG_API_HASH : ''
  return {
    // `npm run dev:lan` serves HTTPS on your network: Service Workers (used for streaming)
    // only run in a secure context, and a phone on Wi-Fi isn't "localhost".
    plugins: mode === 'lan' ? [basicSsl()] : [],
    define: {
      __TG_API_ID__: JSON.stringify(apiId),
      __TG_API_HASH__: JSON.stringify(apiHash),
    },
    server: { port: 5173 },
    build: { target: 'es2022' },
    optimizeDeps: { exclude: ['@mtcute/wasm'] },
  }
})
