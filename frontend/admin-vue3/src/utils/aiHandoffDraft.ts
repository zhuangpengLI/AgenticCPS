export type AiHandoffScene =
  | 'cps_community'
  | 'cps_moments'
  | 'cps_poster'
  | 'cps_short_video'
  | 'cps_image_optimize'

export interface AiHandoffGoodsSummary {
  goodsId: string
  platformCode: string
  vendorCode?: string
  title: string
  actualPrice?: number
  originalPrice?: number
  couponPrice?: number
  commissionRate?: number
  commissionAmount?: number
  monthSales?: number
  shopName?: string
  sellingPoint?: string
  mainPic?: string
}

export interface AiChatHandoffDraft {
  target: 'chat'
  scene: AiHandoffScene
  sceneLabel: string
  prompt: string
  goodsSummary?: AiHandoffGoodsSummary
  attachmentUrls?: string[]
  autoSend?: boolean
}

export interface AiVideoHandoffDraft {
  target: 'video'
  scene: 'cps_short_video'
  prompt: string
  referenceImageUrl?: string
  ratio?: string
  duration?: number
  preferredMode?: 'image' | 'reference' | 'text'
  goodsTitle?: string
}

export interface AiImageHandoffDraft {
  target: 'image'
  scene: 'cps_image_optimize' | 'cps_poster'
  prompt: string
  negativePrompt?: string
  referenceImageUrls?: string[]
  presetCode?: string
  presetLabel?: string
  goodsTitle?: string
}

export interface AiDramaHandoffDraft {
  target: 'drama'
  scene: 'cps_short_video'
  name: string
  description?: string
  idea: string
  composeAspectRatio?: string
  goodsTitle?: string
}

export type AiHandoffDraftPayload =
  | AiChatHandoffDraft
  | AiVideoHandoffDraft
  | AiImageHandoffDraft
  | AiDramaHandoffDraft

interface StoredAiHandoffDraft {
  payload: AiHandoffDraftPayload
  createdAt: number
}

const DRAFT_KEY_PREFIX = 'cps:ai-handoff-draft:'
const DRAFT_TTL_MS = 2 * 60 * 60 * 1000
const MAX_STORED_DRAFTS = 30

const pruneExpiredDrafts = () => {
  try {
    const entries: Array<{ key: string; createdAt: number }> = []
    const now = Date.now()
    for (let i = 0; i < sessionStorage.length; i++) {
      const key = sessionStorage.key(i)
      if (!key || !key.startsWith(DRAFT_KEY_PREFIX)) continue
      try {
        const parsed = JSON.parse(sessionStorage.getItem(key) || '') as StoredAiHandoffDraft
        if (!parsed?.createdAt || now - parsed.createdAt > DRAFT_TTL_MS) {
          sessionStorage.removeItem(key)
        } else {
          entries.push({ key, createdAt: parsed.createdAt })
        }
      } catch {
        sessionStorage.removeItem(key)
      }
    }
    if (entries.length >= MAX_STORED_DRAFTS) {
      entries
        .sort((a, b) => a.createdAt - b.createdAt)
        .slice(0, entries.length - MAX_STORED_DRAFTS + 1)
        .forEach((item) => sessionStorage.removeItem(item.key))
    }
  } catch {
    // ignore storage errors in restricted environments
  }
}

export const saveAiHandoffDraft = (payload: AiHandoffDraftPayload): string => {
  pruneExpiredDrafts()
  const key = `${payload.target}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
  const record: StoredAiHandoffDraft = {
    payload,
    createdAt: Date.now()
  }
  try {
    sessionStorage.setItem(`${DRAFT_KEY_PREFIX}${key}`, JSON.stringify(record))
  } catch {
    // ignore quota error
  }
  return key
}

export const readAiHandoffDraft = <T extends AiHandoffDraftPayload = AiHandoffDraftPayload>(
  draftKey?: string | null,
  expectedTarget?: T['target']
): T | null => {
  if (!draftKey) return null
  try {
    const raw = sessionStorage.getItem(`${DRAFT_KEY_PREFIX}${draftKey}`)
    if (!raw) return null
    const parsed = JSON.parse(raw) as StoredAiHandoffDraft
    if (!parsed?.payload || !parsed.createdAt || Date.now() - parsed.createdAt > DRAFT_TTL_MS) {
      sessionStorage.removeItem(`${DRAFT_KEY_PREFIX}${draftKey}`)
      return null
    }
    if (expectedTarget && parsed.payload.target !== expectedTarget) {
      return null
    }
    return parsed.payload as T
  } catch {
    return null
  }
}

export const removeAiHandoffDraft = (draftKey?: string | null) => {
  if (!draftKey) return
  try {
    sessionStorage.removeItem(`${DRAFT_KEY_PREFIX}${draftKey}`)
  } catch {
    // ignore
  }
}

export const extractRouteQueryString = (value: unknown): string | undefined => {
  if (Array.isArray(value)) {
    return typeof value[0] === 'string' ? value[0] : undefined
  }
  return typeof value === 'string' ? value : undefined
}
