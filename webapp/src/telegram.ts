import { TelegramClient, tl, type Message, type FileLocation } from '@mtcute/web'

/** A playable video found in Saved Messages. */
export interface VideoItem {
  key: string
  messageId: number
  name: string
  size: number
  mime: string
  duration: number
  width: number
  height: number
  location: FileLocation
}

export const hasCredentials = __TG_API_ID__ > 0 && __TG_API_HASH__.length > 0

let client: TelegramClient | null = null

/** One client per tab. Its session lives in this browser's IndexedDB ("teragram-web"). */
export function telegram(): TelegramClient {
  client ??= new TelegramClient({
    apiId: __TG_API_ID__,
    apiHash: __TG_API_HASH__,
    storage: 'teragram-web',
    initConnectionOptions: { appVersion: '0.1.0-web-spike', deviceModel: 'Web browser' },
  })
  return client
}

/** Signed-in user's display name, or null when this browser has no signed-in session. */
export async function currentUser(): Promise<string | null> {
  try {
    const me = await telegram().getMe()
    return me.displayName
  } catch (e) {
    if (tl.RpcError.is(e) && (e.code === 401 || e.text.startsWith('AUTH_KEY'))) return null
    // Not signed in yet (no auth key in storage) surfaces as a 401 too; anything else is real.
    if (e instanceof Error && /auth|unauthor/i.test(e.message)) return null
    throw e
  }
}

const VIDEO_EXT = new Set(['mp4', 'm4v', 'mov', 'webm', 'mkv', 'avi', 'ts', 'm2ts', 'wmv', 'flv', 'mpg', 'mpeg', '3gp'])

function toVideo(m: Message): VideoItem | null {
  const media = m.media
  if (!media) return null
  if (media.type === 'video') {
    if (media.isRound || media.isAnimation) return null
    return {
      key: `${m.chat.id}:${m.id}`,
      messageId: m.id,
      name: media.fileName ?? `Video ${m.id}`,
      size: media.fileSize ?? 0,
      mime: media.mimeType || 'video/mp4',
      duration: media.duration,
      width: media.width,
      height: media.height,
      location: media,
    }
  }
  if (media.type === 'document') {
    const name = media.fileName ?? ''
    const ext = name.split('.').pop()?.toLowerCase() ?? ''
    if (!media.mimeType.startsWith('video/') && !VIDEO_EXT.has(ext)) return null
    return {
      key: `${m.chat.id}:${m.id}`,
      messageId: m.id,
      name: name || `File ${m.id}`,
      size: media.fileSize ?? 0,
      mime: media.mimeType || 'application/octet-stream',
      duration: 0,
      width: 0,
      height: 0,
      location: media,
    }
  }
  return null
}

/** Videos in Saved Messages: Telegram videos plus video files sent as documents (e.g. MKV). */
export async function savedMessagesVideos(limit = 100): Promise<VideoItem[]> {
  const tg = telegram()
  const [videos, docs] = await Promise.all([
    tg.searchMessages({ chatId: 'me', limit, filter: { _: 'inputMessagesFilterVideo' } }),
    tg.searchMessages({ chatId: 'me', limit, filter: { _: 'inputMessagesFilterDocument' } }),
  ])
  const byKey = new Map<string, VideoItem>()
  for (const m of [...videos, ...docs]) {
    const v = toVideo(m)
    if (v && v.size > 0) byKey.set(v.key, v)
  }
  return [...byKey.values()].sort((a, b) => b.messageId - a.messageId)
}

/** Plain-language message for a failed Telegram call. Never includes codes or passwords. */
export function friendlyError(e: unknown): string {
  if (tl.RpcError.is(e)) {
    const t = e.text
    if (t === 'PHONE_NUMBER_INVALID') return 'That phone number doesn’t look right. Include the country code, like +91…'
    if (t === 'PHONE_CODE_INVALID') return 'That code isn’t right. Check it and try again.'
    if (t === 'PHONE_CODE_EXPIRED') return 'That code has expired. Ask for a new one.'
    if (t === 'PASSWORD_HASH_INVALID') return 'That password isn’t right.'
    if (t === 'API_ID_INVALID') return 'This build’s Telegram API ID or hash is wrong. Check local.properties.'
    if (t.startsWith('FLOOD_WAIT')) return `Telegram asked us to wait before trying again${'seconds' in e ? ` (${String((e as { seconds: number }).seconds)} s)` : ''}.`
    return `Telegram said: ${t}`
  }
  return e instanceof Error ? e.message : String(e)
}
