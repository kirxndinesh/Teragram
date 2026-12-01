// Teragram web test: streaming Service Worker.
//
// The <video> element requests /stream/<key>?size=…&mime=… with HTTP Range headers. This worker
// answers each request with a 206 whose body is pulled, chunk by chunk, from the page that owns
// the Telegram session. Each pull asks the page for the next chunk, so nothing downloads faster
// than the player reads, and a seek (the browser cancels the old request) stops the old download.
// It is the browser twin of the Kotlin LoopbackServer (docs/ARCHITECTURE.md §6).

self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))

self.addEventListener('fetch', (event) => {
  const url = new URL(event.request.url)
  if (url.origin !== self.location.origin || !url.pathname.startsWith('/stream/')) return
  event.respondWith(serve(event, url))
})

/** Parses one `bytes=` range against `size` (RFC 9110). Returns [first, last] or null. */
function parseRange(header, size) {
  if (!header) return [0, size - 1]
  const m = /^bytes=(\d*)-(\d*)/i.exec(header.trim())
  if (!m) return [0, size - 1]
  if (m[1] === '') {
    const n = Number(m[2])
    return n > 0 ? [Math.max(0, size - n), size - 1] : null
  }
  const first = Number(m[1])
  const last = m[2] === '' ? size - 1 : Math.min(Number(m[2]), size - 1)
  return first < size && last >= first ? [first, last] : null
}

const SAFE_MIME = /^[A-Za-z0-9!#$&^_.+-]{1,64}\/[A-Za-z0-9!#$&^_.+-]{1,64}$/

async function owner(event) {
  const byId = event.clientId ? await self.clients.get(event.clientId) : null
  if (byId) return byId
  const all = await self.clients.matchAll({ type: 'window' })
  return all[0] ?? null
}

async function serve(event, url) {
  const key = decodeURIComponent(url.pathname.slice('/stream/'.length))
  const size = Number(url.searchParams.get('size'))
  const rawMime = url.searchParams.get('mime') ?? ''
  const mime = SAFE_MIME.test(rawMime) ? rawMime : 'application/octet-stream'
  if (!key || !Number.isFinite(size) || size <= 0) return new Response(null, { status: 404 })

  const range = parseRange(event.request.headers.get('range'), size)
  if (!range) return new Response(null, { status: 416, headers: { 'Content-Range': `bytes */${size}` } })
  const [first, last] = range

  const client = await owner(event)
  if (!client) return new Response('Open Teragram in a tab first', { status: 503 })

  const channel = new MessageChannel()
  const port = channel.port1
  client.postMessage({ type: 'teragram-read', key, first, last }, [channel.port2])

  const body = new ReadableStream(
    {
      pull(controller) {
        return new Promise((resolve) => {
          port.onmessage = ({ data }) => {
            if (data.chunk) controller.enqueue(new Uint8Array(data.chunk))
            else if (data.done) controller.close()
            else if (data.error) controller.error(new Error(data.error))
            resolve()
          }
          port.postMessage({ type: 'pull' })
        })
      },
      cancel() {
        port.postMessage({ type: 'cancel' })
        port.close()
      },
    },
    { highWaterMark: 1 },
  )

  const partial = event.request.headers.has('range')
  const headers = {
    'Content-Type': mime,
    'Content-Length': String(last - first + 1),
    'Accept-Ranges': 'bytes',
    'Cache-Control': 'no-store',
  }
  if (partial) headers['Content-Range'] = `bytes ${first}-${last}/${size}`
  return new Response(body, { status: partial ? 206 : 200, headers })
}
