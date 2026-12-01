import { telegram, type VideoItem } from './telegram'

/**
 * Page side of streaming. The Service Worker (public/sw.js) turns each Range request from the
 * <video> element into a `teragram-read` message with a port; we answer every `pull` on that port
 * with the next chunk from Telegram, starting at the requested byte.
 *
 * Telegram serves files in parts that may not cross a 1 MiB boundary, so downloads start on a
 * 512 KiB boundary with 512 KiB parts, and the bytes before the requested position are skipped.
 */
const PART = 512 * 1024
const registry = new Map<string, VideoItem>()

export async function initStreaming(): Promise<boolean> {
  if (!('serviceWorker' in navigator)) return false
  await navigator.serviceWorker.register('/sw.js', { scope: '/' })
  await navigator.serviceWorker.ready
  navigator.serviceWorker.addEventListener('message', (event: MessageEvent) => {
    const data = event.data as { type?: string; key: string; first: number; last: number }
    if (data?.type === 'teragram-read' && event.ports[0]) answer(event.ports[0], data.key, data.first, data.last)
  })
  // The first load after installing isn't controlled yet; streams need a controlled page.
  if (!navigator.serviceWorker.controller) {
    await new Promise<void>((resolve) => {
      navigator.serviceWorker.addEventListener('controllerchange', () => resolve(), { once: true })
      setTimeout(resolve, 3000)
    })
  }
  return navigator.serviceWorker.controller !== null
}

/** URL the <video> element plays. Size and type ride along so the worker needs no state. */
export function streamUrl(video: VideoItem): string {
  registry.set(video.key, video)
  const q = new URLSearchParams({ size: String(video.size), mime: video.mime })
  return `/stream/${encodeURIComponent(video.key)}?${q.toString()}`
}

function answer(port: MessagePort, key: string, first: number, last: number): void {
  const video = registry.get(key)
  if (!video) {
    port.postMessage({ error: 'Unknown file' })
    return
  }
  const abort = new AbortController()
  const start = first - (first % PART)
  let skip = first - start
  let remaining = last - first + 1
  const chunks = telegram().downloadAsIterable(video.location, {
    offset: start,
    partSize: PART / 1024,
    fileSize: video.size,
    abortSignal: abort.signal,
  })

  port.onmessage = async ({ data }: MessageEvent<{ type: string }>) => {
    if (data.type === 'cancel') {
      abort.abort()
      void chunks.return?.(undefined)
      port.close()
      return
    }
    if (data.type !== 'pull') return
    try {
      while (true) {
        if (remaining <= 0) return port.postMessage({ done: true })
        const next = await chunks.next()
        if (next.done) return port.postMessage({ done: true })
        let bytes = next.value
        if (skip > 0) {
          if (skip >= bytes.length) {
            skip -= bytes.length
            continue
          }
          bytes = bytes.subarray(skip)
          skip = 0
        }
        if (bytes.length > remaining) bytes = bytes.subarray(0, remaining)
        remaining -= bytes.length
        const copy = bytes.slice().buffer
        return port.postMessage({ chunk: copy }, [copy])
      }
    } catch (e) {
      if (!abort.signal.aborted) port.postMessage({ error: e instanceof Error ? e.message : String(e) })
    }
  }
}
