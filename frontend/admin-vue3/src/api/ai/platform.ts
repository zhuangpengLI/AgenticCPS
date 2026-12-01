/** Canonical UI identifiers; stored platform values are never rewritten by this adapter. */
const platformAliases: Record<string, string> = {
  TONGYI: 'ALIBABA', TONG_YI: 'ALIBABA', ALIBABA: 'ALIBABA',
  YIYAN: 'BAIDU', YI_YAN: 'BAIDU', BAIDU: 'BAIDU',
  DEEPSEEK: 'DEEPSEEK', DEEP_SEEK: 'DEEPSEEK',
  ZHIPU: 'ZHIPU', ZHI_PU: 'ZHIPU',
  XINGHUO: 'IFLYTEK', XING_HUO: 'IFLYTEK', IFLYTEK: 'IFLYTEK',
  DOUBAO: 'BYTEDANCE', DOU_BAO: 'BYTEDANCE', BYTEDANCE: 'BYTEDANCE',
  HUNYUAN: 'TENCENT', HUN_YUAN: 'TENCENT', TENCENT: 'TENCENT',
  SILICONFLOW: 'SILICONFLOW', SILICON_FLOW: 'SILICONFLOW',
  MINIMAX: 'MINIMAX', MINI_MAX: 'MINIMAX',
  STABLEDIFFUSION: 'STABILITYAI', STABLE_DIFFUSION: 'STABILITYAI', STABILITYAI: 'STABILITYAI',
  OPENAI: 'OPENAI', MIDJOURNEY: 'MIDJOURNEY', SUNO: 'SUNO', OLLAMA: 'OLLAMA',
  KLING: 'KLING', GEMINI: 'GEMINI'
}

export const normalizeAiPlatform = (platform?: string): string =>
  platform ? platformAliases[platform.toUpperCase()] || platform : ''

/** Match both persisted legacy values and current values without changing request authority. */
export const filterAiModelsByPlatform = <T extends { platform: string }>(models: T[], platform?: string): T[] =>
  platform
    ? models.filter((model) => normalizeAiPlatform(model.platform) === normalizeAiPlatform(platform))
    : models

