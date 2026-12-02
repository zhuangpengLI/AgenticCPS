import { WriteApi, type WriteVO } from '@/api/ai/write'
import { AiWriteOptionEnum, AiWriteTypeEnum } from '@/views/ai/utils/constants'

export interface PromoAiWriteOptions {
  type?: AiWriteTypeEnum
  prompt: string
  originalContent?: string
  sceneParams?: WriteVO['sceneParams']
  onDelta?: (delta: string, fullText: string) => void
}

/**
 * 复用站内 AI 写作流式接口（/ai/write/generate-stream），
 * 用于商品详情推广工作台的社群改写、朋友圈种草、海报标题及短视频脚本/Prompt 生成。
 * 仅做内容创作，严格不触及任何资产或资金变更能力。
 */
export const usePromoAiWriter = () => {
  const message = useMessage()
  const generating = ref(false)
  let abortController: AbortController | undefined

  const stop = () => {
    abortController?.abort()
    abortController = undefined
    generating.value = false
  }

  const run = async (options: PromoAiWriteOptions): Promise<string> => {
    stop()
    abortController = new AbortController()
    generating.value = true
    let fullText = ''
    let failedMessage = ''

    const payload: WriteVO = {
      type: options.type ?? AiWriteTypeEnum.GENERAL,
      prompt: options.prompt,
      originalContent: options.originalContent || '',
      length: AiWriteOptionEnum.AUTO,
      format: AiWriteOptionEnum.AUTO,
      tone: AiWriteOptionEnum.AUTO,
      language: AiWriteOptionEnum.AUTO,
      sceneParams: options.sceneParams
    }

    try {
      await WriteApi.writeStream({
        data: payload,
        ctrl: abortController,
        onMessage: (res) => {
          if (!res?.data) return
          try {
            const parsed = JSON.parse(res.data)
            const { code, data, msg } = parsed
            if (code !== 0) {
              failedMessage = msg || 'AI 生成失败'
              stop()
              return
            }
            const delta = data?.content || ''
            if (delta) {
              fullText += delta
              options.onDelta?.(delta, fullText)
            }
          } catch {
            // ignore non-json heartbeat frames
          }
        },
        onClose: () => {
          generating.value = false
        },
        onError: (err) => {
          if (generating.value) {
            failedMessage = 'AI 生成服务暂时不可用，请检查默认对话模型配置'
          }
          stop()
          throw err
        }
      })
    } catch {
      // handled below
    } finally {
      generating.value = false
      abortController = undefined
    }

    if (failedMessage) {
      message.error(failedMessage)
      throw new Error(failedMessage)
    }
    return fullText.trim()
  }

  onBeforeUnmount(stop)

  return {
    generating,
    run,
    stop
  }
}
