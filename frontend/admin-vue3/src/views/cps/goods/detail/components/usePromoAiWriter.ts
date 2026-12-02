import { ModelApi } from '@/api/ai/model/model'
import { WriteApi, type WriteVO } from '@/api/ai/write'
import { AiModelTypeEnum, AiWriteOptionEnum, AiWriteTypeEnum } from '@/views/ai/utils/constants'

export interface PromoAiWriteOptions {
  type?: AiWriteTypeEnum
  modelId?: number
  prompt: string
  originalContent?: string
  sceneParams?: WriteVO['sceneParams']
  onDelta?: (delta: string, fullText: string) => void
}

const DEFAULT_MODEL_ERROR_MESSAGE = 'AI 生成服务暂时不可用，请检查默认对话模型配置'

const resolveChatModelId = async (explicitModelId?: number): Promise<number> => {
  if (explicitModelId) {
    return explicitModelId
  }
  const models = await ModelApi.getModelSimpleList(AiModelTypeEnum.CHAT)
  const defaultModelId = models[0]?.id
  if (!defaultModelId) {
    throw new Error('未检测到已启用的对话模型，请先在「AI 大模型 → 模型管理」配置并启用对话模型')
  }
  return defaultModelId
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
    const currentController = new AbortController()
    abortController = currentController
    generating.value = true
    let fullText = ''
    let failedMessage = ''

    try {
      const modelId = await resolveChatModelId(options.modelId)
      if (currentController.signal.aborted) {
        return ''
      }

      const payload: WriteVO = {
        type: options.type ?? AiWriteTypeEnum.GENERAL,
        modelId,
        prompt: options.prompt,
        originalContent: options.originalContent || '',
        length: AiWriteOptionEnum.AUTO,
        format: AiWriteOptionEnum.AUTO,
        tone: AiWriteOptionEnum.AUTO,
        language: AiWriteOptionEnum.AUTO,
        sceneParams: options.sceneParams
      }

      await WriteApi.writeStream({
        data: payload,
        ctrl: currentController,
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
          if (generating.value && !failedMessage) {
            failedMessage =
              err instanceof Error && err.message ? err.message : DEFAULT_MODEL_ERROR_MESSAGE
          }
          stop()
          throw err
        }
      })
    } catch (err) {
      if (!failedMessage && !currentController.signal.aborted) {
        failedMessage =
          err instanceof Error && err.message ? err.message : DEFAULT_MODEL_ERROR_MESSAGE
      }
    } finally {
      generating.value = false
      if (abortController === currentController) {
        abortController = undefined
      }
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
