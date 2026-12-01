import { tl } from '@mtcute/web'
import { initStreaming, streamUrl } from './stream'
import { currentUser, friendlyError, hasCredentials, savedMessagesVideos, telegram, type VideoItem } from './telegram'

/*
 * PHASE 0 WEB SPIKE UI (D-017, D-018): plain on purpose. It proves Telegram sign-in and video
 * streaming in a browser. Replaced once the design system exists. All Telegram-provided text is
 * inserted with textContent, never as HTML.
 */

const app = document.getElementById('app')!

type Child = Node | string | null | false
function h<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  props: Partial<HTMLElementTagNameMap[K]> & { class?: string } = {},
  ...children: Child[]
): HTMLElementTagNameMap[K] {
  const el = document.createElement(tag)
  const { class: cls, ...rest } = props
  if (cls) el.className = cls
  Object.assign(el, rest)
  for (const c of children) if (c) el.append(c)
  return el
}

function show(...nodes: Child[]): void {
  app.replaceChildren(...nodes.filter((n): n is Node | string => !!n))
}

function errorLine(): HTMLParagraphElement {
  return h('p', { class: 'error', role: 'alert' })
}

function formatBytes(n: number): string {
  const units = ['B', 'KB', 'MB', 'GB', 'TB']
  let v = n
  let u = 0
  while (v >= 1024 && u < units.length - 1) {
    v /= 1024
    u++
  }
  return u === 0 ? `${n} B` : `${v >= 100 ? Math.round(v) : Math.round(v * 10) / 10} ${units[u]}`
}

function formatDuration(s: number): string {
  if (!s) return ''
  const hh = Math.floor(s / 3600)
  const mm = Math.floor((s % 3600) / 60)
  const ss = String(Math.floor(s % 60)).padStart(2, '0')
  return hh ? `${hh}:${String(mm).padStart(2, '0')}:${ss}` : `${mm}:${ss}`
}

// ---------- Sign-in ----------

/** Resolves the 2FA password when the user submits the password form. */
function passwordPrompt(hint = ''): Promise<string> {
  return new Promise((resolve) => {
    const err = errorLine()
    const input = h('input', { type: 'password', autocomplete: 'current-password', required: true, id: 'pw' })
    const form = h(
      'form',
      { class: 'card' },
      h('h1', {}, 'Two-step verification'),
      h('p', {}, 'Enter your Telegram cloud password.'),
      h('label', { htmlFor: 'pw' }, 'Password'),
      input,
      hint ? h('p', { class: 'muted' }, `Hint: ${hint}`) : null,
      err,
      h('button', { type: 'submit' }, 'Unlock'),
    )
    form.onsubmit = (e) => {
      e.preventDefault()
      if (input.value) resolve(input.value)
    }
    show(form)
    input.focus()
  })
}

async function qrSignIn(): Promise<void> {
  const abort = new AbortController()
  const img = h('div', { class: 'qr', role: 'img', ariaLabel: 'QR code for Telegram sign-in' })
  const err = errorLine()
  const usePhone = h('button', { type: 'button', class: 'link' }, 'Use a phone number instead')
  usePhone.onclick = () => {
    abort.abort()
    void phoneSignIn()
  }
  show(
    h(
      'section',
      { class: 'card' },
      h('h1', {}, 'Scan with your phone'),
      h('p', {}, 'On your phone, open Telegram > Settings > Devices > Link Desktop Device, then point it at this code.'),
      img,
      err,
      h('p', { class: 'muted' }, 'The code refreshes by itself.'),
      usePhone,
    ),
  )
  try {
    await telegram().signInQr({
      abortSignal: abort.signal,
      onUrlUpdated: (url) => drawQr(img, url),
      password: async () => passwordPrompt(),
    })
    await home()
  } catch (e) {
    if (!abort.signal.aborted) err.textContent = friendlyError(e)
  }
}

/** Draws the QR with a small dependency-free encoder loaded on demand. */
async function drawQr(target: HTMLElement, url: string): Promise<void> {
  const { renderQrSvg } = await import('./qr')
  target.replaceChildren(renderQrSvg(url))
}

async function phoneSignIn(): Promise<void> {
  const err = errorLine()
  const input = h('input', { type: 'tel', autocomplete: 'tel', placeholder: '+91 98765 43210', id: 'phone', required: true })
  const qr = h('button', { type: 'button', class: 'link' }, 'Sign in with a QR code instead')
  qr.onclick = () => void qrSignIn()
  const form = h(
    'form',
    { class: 'card' },
    h('h1', {}, 'Sign in to Telegram'),
    h('p', {}, 'Use the phone number of your Telegram account.'),
    h('label', { htmlFor: 'phone' }, 'Phone number'),
    input,
    err,
    h('button', { type: 'submit' }, 'Continue'),
    qr,
  )
  form.onsubmit = async (e) => {
    e.preventDefault()
    const phone = input.value.replace(/[^\d+]/g, '')
    try {
      const sent = await telegram().sendCode({ phone })
      if ('phoneCodeHash' in sent) await codeStep(phone, sent.phoneCodeHash, sent.length)
      else await home()
    } catch (x) {
      err.textContent = friendlyError(x)
    }
  }
  show(form)
  input.focus()
}

async function codeStep(phone: string, phoneCodeHash: string, length: number): Promise<void> {
  const err = errorLine()
  const input = h('input', { inputMode: 'numeric', autocomplete: 'one-time-code', id: 'code', required: true })
  const form = h(
    'form',
    { class: 'card' },
    h('h1', {}, 'Enter the code'),
    h('p', {}, 'Telegram sent you a login code (usually in the Telegram app on another device).'),
    h('label', { htmlFor: 'code' }, 'Code'),
    input,
    err,
    h('button', { type: 'submit' }, 'Sign in'),
  )
  form.onsubmit = async (e) => {
    e.preventDefault()
    const code = input.value.replace(/\D/g, '')
    if (code.length < Math.max(length, 4)) return
    try {
      await telegram().signIn({ phone, phoneCodeHash, phoneCode: code })
      await home()
    } catch (x) {
      if (tl.RpcError.is(x, 'SESSION_PASSWORD_NEEDED')) return passwordLoop()
      err.textContent = friendlyError(x)
    }
  }
  show(form)
  input.focus()
}

async function passwordLoop(): Promise<void> {
  for (;;) {
    const pw = await passwordPrompt()
    try {
      await telegram().checkPassword(pw)
      return home()
    } catch (x) {
      if (!tl.RpcError.is(x, 'PASSWORD_HASH_INVALID')) {
        show(h('section', { class: 'card' }, h('p', { class: 'error' }, friendlyError(x))))
        return
      }
    }
  }
}

// ---------- Home: Saved Messages videos ----------

let streamingReady = false

async function home(): Promise<void> {
  const name = (await currentUser()) ?? ''
  const list = h('ul', { class: 'videos' })
  const status = h('p', { class: 'muted' }, 'Loading Saved Messages…')
  const refresh = h('button', { type: 'button', class: 'secondary' }, 'Refresh')
  const signOut = h('button', { type: 'button', class: 'secondary' }, 'Sign out')
  refresh.onclick = () => void load()
  signOut.onclick = async () => {
    await telegram().logOut().catch(() => undefined)
    location.reload()
  }
  show(
    h(
      'header',
      { class: 'bar' },
      h('div', {}, h('h1', {}, 'Saved Messages videos'), h('p', { class: 'muted' }, `Signed in as ${name} · web spike`)),
      h('div', { class: 'actions' }, refresh, signOut),
    ),
    streamingReady ? null : h('p', { class: 'error' }, 'Streaming needs a Service Worker, which this browser blocked. Use localhost or HTTPS.'),
    status,
    list,
  )

  async function load(): Promise<void> {
    status.textContent = 'Loading Saved Messages…'
    list.replaceChildren()
    try {
      const videos = await savedMessagesVideos()
      status.textContent = videos.length ? `${videos.length} videos` : 'No videos in Saved Messages yet. Forward a large video there, then press Refresh.'
      for (const v of videos) {
        const facts = [formatBytes(v.size), formatDuration(v.duration), v.width ? `${v.width}×${v.height}` : ''].filter(Boolean).join(' · ')
        const button = h('button', { type: 'button', class: 'row' }, h('span', { class: 'name' }, v.name), h('span', { class: 'muted' }, facts))
        button.onclick = () => play(v)
        list.append(h('li', {}, button))
      }
    } catch (x) {
      status.textContent = friendlyError(x)
    }
  }
  await load()
}

// ---------- Player ----------

function play(v: VideoItem): void {
  const video = h('video', { controls: true, autoplay: true, playsInline: true, preload: 'auto' })
  const log = h('ol', { class: 'log', ariaLabel: 'Seek timings' })
  const back = h('button', { type: 'button', class: 'secondary' }, '← Back')
  const jump = (seconds: number, label: string) => {
    const b = h('button', { type: 'button', class: 'secondary' }, label)
    b.onclick = () => {
      const target = seconds < 0 ? video.duration + seconds : video.currentTime + seconds
      video.currentTime = Math.max(0, Math.min(target, (video.duration || target) - 1))
    }
    return b
  }
  back.onclick = () => {
    video.pause()
    video.removeAttribute('src')
    video.load()
    void home()
  }

  let waitingSince = performance.now()
  let label = 'first frame'
  const record = (text: string) => {
    console.info(`[seek-matrix] ${text} (${v.name})`)
    log.prepend(h('li', {}, text))
  }
  video.addEventListener('seeking', () => {
    waitingSince = performance.now()
    label = `seek to ${Math.round(video.currentTime)} s`
  })
  video.addEventListener('playing', () => {
    if (waitingSince) record(`${label}: ${Math.round(performance.now() - waitingSince)} ms`)
    waitingSince = 0
  })
  video.addEventListener('error', () => {
    const code = video.error?.code
    record(
      code === MediaError.MEDIA_ERR_SRC_NOT_SUPPORTED || code === MediaError.MEDIA_ERR_DECODE
        ? 'This browser can’t play this file’s format (common for MKV/HEVC). The desktop and Android apps can.'
        : `Playback error ${code ?? ''}`,
    )
  })

  show(
    h('header', { class: 'bar' }, back, h('h1', { class: 'title' }, v.name)),
    video,
    h('div', { class: 'actions' }, jump(-10, '−10 s'), jump(10, '+10 s'), jump(600, '+10 min'), jump(-30, 'Last 30 s')),
    h('h2', {}, 'Timings'),
    log,
  )
  video.src = streamUrl(v)
}

// ---------- Start ----------

async function start(): Promise<void> {
  if (!hasCredentials) {
    show(
      h(
        'section',
        { class: 'card' },
        h('h1', {}, 'Telegram API credentials are missing'),
        h('p', {}, 'Add TG_API_ID and TG_API_HASH to local.properties in the project folder, then restart the dev server.'),
      ),
    )
    return
  }
  show(h('p', { class: 'muted' }, 'Connecting to Telegram…'))
  try {
    streamingReady = await initStreaming()
  } catch {
    streamingReady = false
  }
  try {
    const user = await currentUser()
    if (user !== null) await home()
    else await qrSignIn()
  } catch (x) {
    show(h('section', { class: 'card' }, h('p', { class: 'error' }, friendlyError(x))))
  }
}

void start()
