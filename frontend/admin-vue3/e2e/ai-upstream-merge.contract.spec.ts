import { expect, test } from '@playwright/test'
import * as constants from '../src/views/ai/utils/constants'
import { filterAiModelsByPlatform, normalizeAiPlatform } from '../src/api/ai/platform'
import { getImageModelCapability, isImagePlatform } from '../src/views/ai/image/constants/imageCapabilities'
import { getVideoModelCapability, isVideoModelOfType } from '../src/views/ai/utils/video'
import { buildSpeechModels } from '../src/views/ai/utils/speech'

test('AI model types keep music and evaluation separate', () => {
  expect(constants.AiModelTypeEnum).toMatchObject({ MUSIC: 7, OCR: 8, ASR: 9, EVALUATION: 10 })
})

test('music polling follows the backend five-state lifecycle', () => {
  expect(constants.AiMusicStatusEnum).toEqual({
    PENDING: 10,
    IN_PROGRESS: 20,
    SAVING: 30,
    SUCCESS: 40,
    FAIL: 50
  })
  const isRunning = constants.isAiMusicRunning
  expect([10, 20, 30, 40, 50, undefined].map((status) => isRunning(status))).toEqual([
    true, true, true, false, false, false
  ])
})

test('legacy persisted platform codes resolve to the same media capabilities', () => {
  const normalize = normalizeAiPlatform
  for (const [legacy, current] of [
    ['TongYi', 'ALIBABA'], ['YiYan', 'BAIDU'], ['DouBao', 'BYTEDANCE'],
    ['HunYuan', 'TENCENT'], ['StableDiffusion', 'STABILITYAI'],
    ['OpenAI', 'OPENAI'], ['MiniMax', 'MINIMAX'], ['Suno', 'SUNO']
  ]) {
    expect(normalize(legacy)).toBe(current)
    expect(normalize(current)).toBe(current)
  }
  expect(normalize('custom-provider')).toBe('custom-provider')
})

test('model filtering accepts legacy or canonical codes without mutating persisted values', () => {
  const models = [
    { id: 1, platform: 'TongYi' },
    { id: 2, platform: 'ALIBABA' },
    { id: 3, platform: 'OpenAI' }
  ]
  expect(filterAiModelsByPlatform(models, 'ALIBABA').map((item) => item.id)).toEqual([1, 2])
  expect(filterAiModelsByPlatform(models, 'TongYi').map((item) => item.id)).toEqual([1, 2])
  expect(models[0].platform).toBe('TongYi')
})

test('image, speech and video capabilities remain available to existing platform rows', () => {
  expect(isImagePlatform('Midjourney')).toBe(true)
  expect(getImageModelCapability('TongYi', 'wanx2.1-t2i-turbo')).toEqual(
    getImageModelCapability('ALIBABA', 'wanx2.1-t2i-turbo')
  )
  expect(getVideoModelCapability('DouBao', 'doubao-seedance-2-0', 'text')).toEqual(
    getVideoModelCapability('BYTEDANCE', 'doubao-seedance-2-0', 'text')
  )
  expect(isVideoModelOfType(constants.AiVideoTypeEnum.AVATAR, 'DouBao', 'jimeng_realman')).toBe(true)
  const speech = buildSpeechModels([{ id: 1, name: 'TTS', model: 'qwen-tts', platform: 'TongYi' } as any])
  expect(speech[0]).toMatchObject({ id: 1, platform: 'TongYi', formats: ['wav'] })
})
