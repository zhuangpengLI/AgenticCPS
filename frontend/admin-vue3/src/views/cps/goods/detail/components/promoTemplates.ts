import type { CpsGoodsSquareGoodsVO, CpsGoodsSquareLinkRespVO } from '@/api/cps/goodsSquare'
import { getCurrentUserId, getTenantId } from '@/utils/auth'

export interface PromoMaterialImage {
  id: string
  label: string
  url: string
  source: 'goods' | 'ai' | 'upload'
  presetLabel?: string
  createdAt?: number
}

export interface CommunityTemplateItem {
  id: string
  name: string
  channel: 'wechat' | 'qq' | 'custom'
  template: string
  isSystem?: boolean
}

export interface MomentsPresetItem {
  id: string
  name: string
  tag: string
  bodyTemplate: string
  commentTemplate: string
}

export type ShortVideoStyleCode =
  | 'oral_sell'
  | 'pain_point'
  | 'unboxing'
  | 'plot_twist'
  | 'feed_convert'

export type ShortVideoDuration = 15 | 30 | 60

export interface ShortVideoStyleOption {
  value: ShortVideoStyleCode
  label: string
  desc: string
  badge: string
}

export interface ImageOptimizePreset {
  code: string
  label: string
  badge: string
  desc: string
  negativePrompt: string
  buildPrompt: (goods?: CpsGoodsSquareGoodsVO) => string
}

export interface ShortVideoGeneratedBundle {
  oralScript: string
  videoPrompt: string
  dramaIdea: string
}

export const PLACEHOLDER_TOKENS: Array<{ token: string; label: string }> = [
  { token: '{商品标题}', label: '商品标题' },
  { token: '{短标题}', label: '精简标题' },
  { token: '{原价}', label: '原价' },
  { token: '{券后价}', label: '券后价' },
  { token: '{优惠券}', label: '优惠券' },
  { token: '{卖点}', label: '核心卖点' },
  { token: '{店铺}', label: '店铺名' },
  { token: '{月销量}', label: '月销量' },
  { token: '{淘口令}', label: '淘口令' },
  { token: '{短链}', label: '推广短链' },
  { token: '{下单引导}', label: '下单引导' }
]

export const SYSTEM_COMMUNITY_TEMPLATES: CommunityTemplateItem[] = [
  {
    id: 'sys_wechat_official',
    name: '官方微信模板',
    channel: 'wechat',
    isSystem: true,
    template: [
      '🔥【{短标题}】',
      '🏷️ 原价 {原价}，领 {优惠券} 券，券后仅 {券后价}！',
      '✨ {卖点}',
      '📊 店铺：{店铺}｜月销 {月销量}',
      '👇 {下单引导}',
      '🔑 复制口令打开App：{淘口令}',
      '🔗 直达领券：{短链}'
    ].join('\n')
  },
  {
    id: 'sys_qq_official',
    name: '官方 QQ 模板',
    channel: 'qq',
    isSystem: true,
    template: [
      '【好物速报】{商品标题}',
      '券后到手：{券后价}（原价 {原价} / 立省 {优惠券}）',
      '推荐理由：{卖点}',
      '领券直达：{短链}',
      '口令备选：{淘口令}'
    ].join('\n')
  },
  {
    id: 'sys_wechat_flash',
    name: '社群快报模板',
    channel: 'wechat',
    isSystem: true,
    template: [
      '💥 限时神价！{短标题}',
      '💰 券后 {券后价}（立减 {优惠券}）',
      '✅ {卖点}',
      '👉 {淘口令}',
      '手慢无，领券直接拍：{短链}'
    ].join('\n')
  }
]

export const MOMENTS_PRESETS: MomentsPresetItem[] = [
  {
    id: 'moments_real_exp',
    name: '真实体验种草',
    tag: '高互动',
    bodyTemplate: [
      '最近挖到的宝藏好物，真的用一次就回不去了👇',
      '【{短标题}】',
      '{卖点}',
      '平时都要 {原价}，今天居然蹲到了 {优惠券} 内部券，算下来 {券后价} 到手！',
      '同款已经放在评论区，需要的姐妹直接冲～'
    ].join('\n'),
    commentTemplate: '👇 领券入口放这里（防折叠）：\n口令：{淘口令}\n直达：{短链}'
  },
  {
    id: 'moments_price_drop',
    name: '好价捡漏速报',
    tag: '强转化',
    bodyTemplate: [
      '今日份薅羊毛汇报！这波价格真的闭眼入🔥',
      '{短标题}｜券后只要 {券后价}（原价 {原价}）',
      '店铺口碑很稳（{店铺}，月销 {月销量}），趁券还在赶紧囤！',
      '领券方式在第一条评论 👇'
    ].join('\n'),
    commentTemplate: '领 {优惠券} 内部券直达：{短链}\n复制口令直接领：{淘口令}'
  },
  {
    id: 'moments_minimal',
    name: '生活感极简分享',
    tag: '防屏蔽',
    bodyTemplate: [
      '被问爆的 {短标题}，今天终于有活动价了✨',
      '{卖点}',
      '到手 {券后价}，比平时省了 {优惠券}，评论区自取链接～'
    ].join('\n'),
    commentTemplate: '自取口令：{淘口令}\n备用链接：{短链}'
  }
]

export const SHORT_VIDEO_STYLE_OPTIONS: ShortVideoStyleOption[] = [
  {
    value: 'oral_sell',
    label: '口播带货',
    badge: '高信任',
    desc: '真人出镜/画外音直击卖点，强价格锚点 + 紧迫 CTA'
  },
  {
    value: 'pain_point',
    label: '痛点种草',
    badge: '易爆款',
    desc: '前 3 秒抛出日常痛点对比，自然引出商品解决方案'
  },
  {
    value: 'unboxing',
    label: '开箱测评',
    badge: '强细节',
    desc: '近景开箱质感展示、细节特写与真实使用体验背书'
  },
  {
    value: 'plot_twist',
    label: '剧情反转',
    badge: '高完播',
    desc: '生活化轻量冲突 + 反转种草，提升前 5 秒停留与转发'
  },
  {
    value: 'feed_convert',
    label: '信息流强转化',
    badge: '适合投流',
    desc: '快节奏直给价格利益点、视觉冲击与明确下单指令'
  }
]

export const SHORT_VIDEO_DURATIONS: ShortVideoDuration[] = [15, 30, 60]

export const IMAGE_OPTIMIZE_PRESETS: ImageOptimizePreset[] = [
  {
    code: 'main_retouch',
    label: '电商主图精修',
    badge: '去杂背景',
    desc: '保留商品主体结构与品牌识别，去除杂乱背景并融合高级商业棚拍光影',
    negativePrompt: '模糊, 变形, 低画质, 水印, 多余文字, 错乱logo, 过曝, 杂乱背景',
    buildPrompt: (goods) =>
      `商业电商主图精修：完整保留参考图中商品「${goods?.title || '核心商品'}」的外观、材质、配色与细节一致性；去除杂乱背景，置于干净高级的极简商业摄影台面，柔光箱立体布光与柔和自然投影，高质感商业静物摄影，8K 超清细节，画面留白适合电商展示。`
  },
  {
    code: 'hd_enhance',
    label: '高清画质增强',
    badge: '细节锐化',
    desc: '保持原构图不变，强化材质纹理、边缘锐度与通透色彩，消除压缩噪点',
    negativePrompt: '噪点, 压缩伪影, 涂抹感, 偏色, 变形, 重影, 水印',
    buildPrompt: (goods) =>
      `高清商业画质增强与细节锐化：严格忠实于参考图中的商品「${goods?.title || '商品主体'}」原构图与造型，去除图片模糊与压缩噪点，显著增强表面材质纹理、金属/织物/包装细节锐度，色彩还原自然通透，商业广告级超清画质。`
  },
  {
    code: 'detail_atmosphere',
    label: '详情页卖点氛围图',
    badge: '场景种草',
    desc: '围绕商品核心卖点打造真实生活化使用场景与氛围光效，提升种草转化',
    negativePrompt: '塑料感, 假透视, 乱码文字, 水印, 人物畸形, 低分辨率',
    buildPrompt: (goods) =>
      `电商详情页卖点氛围场景图：以参考图商品「${goods?.title || '精选商品'}」为视觉中心，围绕卖点「${goods?.sellingPoint || '高品质高性价比'}」构建温暖精致的真实使用生活场景，自然窗光与浅景深虚化，电影级色调，突出品质感与购买欲，无任何文字水印。`
  },
  {
    code: 'promo_background',
    label: '营销活动背景重绘',
    badge: '大促氛围',
    desc: '重绘高冲击力电商大促背景与立体展台，适配社群主图与活动海报封面',
    negativePrompt: '乱码文字, 低质贴图, 主体变形, 脏乱背景, 过暗',
    buildPrompt: (goods) =>
      `电商大促营销主图背景重绘：严格保持参考图商品「${goods?.title || '爆款商品'}」主体完整清晰，置于立体几何展台中央，搭配充满活力的暖红橙金色电商大促光效背景、悬浮柔光粒子与高级反光材质，视觉聚焦中心商品，干净无文字便于后期叠加价格标签。`
  }
]

const getScopeSuffix = () => `t${getTenantId() || 0}:u${getCurrentUserId() || 0}`

const customTemplatesStorageKey = () => `cps:promo-custom-templates:${getScopeSuffix()}`

const goodsAiImagesStorageKey = (platformCode?: string, goodsId?: string) =>
  `cps:promo-ai-images:${getScopeSuffix()}:${platformCode || 'unknown'}:${goodsId || 'unknown'}`

export const loadCustomCommunityTemplates = (): CommunityTemplateItem[] => {
  try {
    const raw = localStorage.getItem(customTemplatesStorageKey())
    if (!raw) return []
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed)) return []
    return parsed.filter(
      (item): item is CommunityTemplateItem =>
        Boolean(item && typeof item.id === 'string' && typeof item.name === 'string' && typeof item.template === 'string')
    )
  } catch {
    return []
  }
}

export const saveCustomCommunityTemplates = (list: CommunityTemplateItem[]) => {
  try {
    localStorage.setItem(customTemplatesStorageKey(), JSON.stringify(list))
  } catch {
    // ignore storage quota errors
  }
}

export const loadGoodsAiMaterialImages = (
  platformCode?: string,
  goodsId?: string
): PromoMaterialImage[] => {
  if (!goodsId) return []
  try {
    const raw = localStorage.getItem(goodsAiImagesStorageKey(platformCode, goodsId))
    if (!raw) return []
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed)) return []
    return parsed.filter(
      (item): item is PromoMaterialImage =>
        Boolean(item && typeof item.url === 'string' && typeof item.label === 'string')
    )
  } catch {
    return []
  }
}

export const saveGoodsAiMaterialImages = (
  platformCode: string | undefined,
  goodsId: string | undefined,
  images: PromoMaterialImage[]
) => {
  if (!goodsId) return
  try {
    const onlySaved = images.filter((item) => item.source !== 'goods').slice(0, 20)
    localStorage.setItem(goodsAiImagesStorageKey(platformCode, goodsId), JSON.stringify(onlySaved))
  } catch {
    // ignore
  }
}

export const formatPromoMoney = (value?: number) => {
  if (value === undefined || value === null || Number.isNaN(Number(value))) return '-'
  const num = Number(value)
  return `¥${Number.isInteger(num) ? num : num.toFixed(2)}`
}

export const formatPromoCount = (value?: number) => {
  if (!value) return '热销中'
  return value >= 10000 ? `${(value / 10000).toFixed(1)}万+` : `${value}+`
}

export const getShortGoodsTitle = (title?: string, maxLen = 28) => {
  if (!title) return '精选好物'
  const clean = title.trim()
  return clean.length > maxLen ? `${clean.slice(0, maxLen)}...` : clean
}

export const renderPromoTemplate = (
  template: string,
  goods?: CpsGoodsSquareGoodsVO,
  linkResult?: CpsGoodsSquareLinkRespVO
): string => {
  if (!template) return ''
  const couponPrice = goods?.couponPrice
  const hasCoupon = couponPrice !== undefined && couponPrice !== null && Number(couponPrice) > 0
  const shortUrl = linkResult?.shortUrl || linkResult?.mobileUrl || linkResult?.longUrl || '{短链（点击底部一键转链自动替换）}'
  const longUrl = linkResult?.longUrl || linkResult?.mobileUrl || shortUrl
  const tpwd = linkResult?.tpwd || '{淘口令（点击底部一键转链自动替换）}'
  const orderGuide = linkResult?.tpwd
    ? '长按复制下方口令，打开对应购物 App 即可领券下单'
    : '点击下方链接或复制口令即可领券下单'

  const replacements: Record<string, string> = {
    '{商品标题}': goods?.title || '精选商品',
    '{短标题}': getShortGoodsTitle(goods?.title),
    '{原价}': formatPromoMoney(goods?.originalPrice),
    '{券后价}': formatPromoMoney(goods?.actualPrice),
    '{优惠券}': hasCoupon ? formatPromoMoney(couponPrice) : '限时直降',
    '{佣金率}': goods?.commissionRate !== undefined ? `${Number(goods.commissionRate).toFixed(2)}%` : '-',
    '{预估佣金}': formatPromoMoney(goods?.commissionAmount),
    '{月销量}': formatPromoCount(goods?.monthSales),
    '{卖点}': goods?.sellingPoint?.trim() || `${goods?.categoryName || '高口碑'}热卖爆款，性价比拉满`,
    '{店铺}': goods?.shopName || goods?.brandName || '官方优选店',
    '{平台}': goods?.platformCode || '电商平台',
    '{淘口令}': tpwd,
    '{短链}': shortUrl,
    '{长链}': longUrl,
    '{下单引导}': orderGuide
  }

  let output = template
  Object.entries(replacements).forEach(([token, value]) => {
    output = output.split(token).join(value)
  })
  return output
}

export const buildGoodsSummaryText = (goods?: CpsGoodsSquareGoodsVO) => {
  if (!goods) return ''
  const parts = [
    `商品标题：${goods.title}`,
    `平台：${goods.platformCode}`,
    `券后价：${formatPromoMoney(goods.actualPrice)}`,
    `原价：${formatPromoMoney(goods.originalPrice)}`,
    goods.couponPrice ? `优惠券：${formatPromoMoney(goods.couponPrice)}` : '',
    goods.monthSales ? `月销量：${formatPromoCount(goods.monthSales)}` : '',
    goods.shopName ? `店铺：${goods.shopName}` : '',
    goods.categoryName ? `类目：${goods.categoryName}` : '',
    goods.sellingPoint ? `核心卖点：${goods.sellingPoint}` : ''
  ].filter(Boolean)
  return parts.join('\n')
}

export const buildShortVideoDraftBundle = (
  goods: CpsGoodsSquareGoodsVO | undefined,
  style: ShortVideoStyleCode,
  duration: ShortVideoDuration
): ShortVideoGeneratedBundle => {
  const title = getShortGoodsTitle(goods?.title, 26)
  const fullTitle = goods?.title || '精选好物'
  const actualPrice = formatPromoMoney(goods?.actualPrice)
  const originalPrice = formatPromoMoney(goods?.originalPrice)
  const coupon = goods?.couponPrice ? formatPromoMoney(goods.couponPrice) : '限时福利'
  const sellingPoint = goods?.sellingPoint?.trim() || '质感在线、实用高频、性价比突出'
  const shop = goods?.shopName || goods?.brandName || '口碑好店'
  const sales = formatPromoCount(goods?.monthSales)

  const styleMeta =
    SHORT_VIDEO_STYLE_OPTIONS.find((item) => item.value === style) || SHORT_VIDEO_STYLE_OPTIONS[0]

  const hookByStyle: Record<ShortVideoStyleCode, string> = {
    oral_sell: `别再花冤枉钱原价买了！今天刷到这波「${title}」活动价，券后只要 ${actualPrice}！`,
    pain_point: `是不是每次买同类产品都踩坑，不是贵就是不好用？今天给你看个月销 ${sales} 的真实解法！`,
    unboxing: `刚拆开「${title}」就被这质感拿捏了，${actualPrice} 的价位能做到这个细节真的离谱！`,
    plot_twist: `本来以为 ${actualPrice} 买不到好货，结果收到「${title}」直接打脸，同事看完当场要链接！`,
    feed_convert: `紧急通知！原价 ${originalPrice} 的「${title}」，现在领 ${coupon} 券立减，到手仅 ${actualPrice}！`
  }

  const midPace =
    duration === 15
      ? [
          `【0-3s 黄金钩子】${hookByStyle[style]}`,
          `【3-9s 核心卖点+特写】画面展示商品主体与细节：${sellingPoint}。来自 ${shop}，已热销 ${sales}。`,
          `【9-13s 价格锚点】日常原价 ${originalPrice}，今天隐藏券直降 ${coupon}，到手只要 ${actualPrice}！`,
          `【13-15s 强 CTA】左下角/评论区直接领券下单，趁活动还在赶紧锁单！`
        ]
      : duration === 30
        ? [
            `【0-3s 黄金钩子】${hookByStyle[style]}`,
            `【3-10s 场景痛点与开箱】手持展示「${title}」实拍质感，快速对比常见低质款问题，突出第一眼高级感。`,
            `【10-20s 核心卖点拆解】重点演示 2-3 个使用瞬间：${sellingPoint}，配合特写镜头与字幕强化记忆点。`,
            `【20-26s 价格对比与背书】${shop} 正品保障、月销 ${sales}；日常价 ${originalPrice}，今天叠加 ${coupon} 优惠券，券后仅 ${actualPrice}！`,
            `【26-30s 收口 CTA】库存和券随时结束，点下方链接/看评论区领券，闭眼冲不踩雷！`
          ]
        : [
            `【0-3s 黄金钩子】${hookByStyle[style]}`,
            `【3-12s 痛点共鸣】还原高频使用困扰，建立观众代入感，引出「${title}」。`,
            `【12-28s 沉浸开箱与细节实测】360° 展示外观、材质、核心结构与使用过程，自然融入卖点：${sellingPoint}。`,
            `【28-44s 对比实证与口碑】展示使用前后变化，强调 ${shop} 品质背书及月销 ${sales} 真实好评。`,
            `【44-54s 福利价格炸点】对比原价 ${originalPrice}，拆解领 ${coupon} 内部券后的 ${actualPrice} 抄底价。`,
            `【54-60s 紧迫收口 CTA】提醒优惠券限量，引导点击购物车/复制评论区口令立即下单。`
          ]

  const oralScript = [
    `# 短视频带货脚本（${styleMeta.label} · ${duration}秒 · 9:16 竖屏）`,
    `商品：${fullTitle}`,
    '',
    ...midPace,
    '',
    '【画面花字建议】',
    `- 顶部角标：限时立减 ${coupon}`,
    `- 核心利益条：原价 ${originalPrice} → 券后 ${actualPrice}`,
    '- BGM 节奏：轻快卡点电商种草风，钩子处加清脆提示音效'
  ].join('\n')

  const cameraByStyle: Record<ShortVideoStyleCode, string> = {
    oral_sell: '中近景微推镜头接产品45度环绕特写，结尾定格高光展示',
    pain_point: '手持第一视角自然跟拍，对比切镜后缓慢推进聚焦商品细节',
    unboxing: '俯拍开箱运镜接微距滑轨横移，突出材质光泽与精致做工',
    plot_twist: '生活化中景快速切近景特写，节奏明快带情绪反差',
    feed_convert: '快节奏卡点推拉镜头 + 商品旋转高光展示，视觉冲击强'
  }

  const cameraEnByStyle: Record<ShortVideoStyleCode, string> = {
    oral_sell: 'medium close-up slow push-in transitioning into a crisp 45-degree hero product orbit',
    pain_point: 'natural first-person handheld tracking shot cutting cleanly into a stabilized macro product reveal',
    unboxing: 'top-down unboxing motion followed by silky macro slider pan highlighting premium surface textures',
    plot_twist: 'dynamic lifestyle medium shot cutting briskly into a glossy hero close-up with crisp pacing',
    feed_convert: 'high-energy commercial speed-ramp zoom and rotating studio hero showcase'
  }

  const videoPrompt = [
    `【中文提示词】9:16 竖屏商业电商种草短视频（${duration}s，${styleMeta.label}风格）。主体严格保持参考图商品「${title}」的外观、颜色、结构与材质高度一致；置于明亮高级的现代生活/商业影棚桌面，展现「${sellingPoint}」的使用质感。运镜：${cameraByStyle[style]}。光影：自然柔光搭配温暖轮廓高光，浅景深虚化背景，胶片商业广告质感，动作流畅无畸变，无乱码文字与水印。`,
    '',
    `[English Prompt] Vertical 9:16 commercial e-commerce showcase video (${duration}s, ${styleMeta.label} pacing). Keep the hero product "${title}" strictly consistent with the reference image in shape, color, material, and packaging details. Set in a clean sunlit modern lifestyle studio highlighting "${sellingPoint}". Camera: ${cameraEnByStyle[style]}. Lighting: soft diffused key light with warm rim highlights, shallow depth of field, crisp 4K commercial texture, smooth physically accurate motion, no distorted text or watermarks.`
  ].join('\n')

  const dramaIdea = [
    `【9:16 竖屏带货短视频分镜策划｜${styleMeta.label}｜${duration}秒】`,
    `核心商品：${fullTitle}`,
    `价格利益：原价 ${originalPrice}，领 ${coupon} 券后 ${actualPrice}（${shop}，月销 ${sales}）`,
    `核心卖点：${sellingPoint}`,
    '',
    '分镜与脚本大纲：',
    ...midPace,
    '',
    '视觉与画面一致性要求：',
    `始终围绕参考商品主体展开，采用 ${cameraByStyle[style]}，高级商业棚拍与真实生活光影结合。`
  ].join('\n')

  return { oralScript, videoPrompt, dramaIdea }
}

export const buildCommunityReferenceSamples = (
  goods?: CpsGoodsSquareGoodsVO
): Array<{ id: string; tag: string; title: string; content: string }> => {
  const shortTitle = getShortGoodsTitle(goods?.title, 22)
  const actual = formatPromoMoney(goods?.actualPrice)
  const original = formatPromoMoney(goods?.originalPrice)
  const coupon = goods?.couponPrice ? formatPromoMoney(goods.couponPrice) : '隐藏福利'
  const selling = goods?.sellingPoint?.trim() || '口碑一直很稳，实用度很高'
  const sales = formatPromoCount(goods?.monthSales)

  return [
    {
      id: 'ref_comm_1',
      tag: '爆款线报',
      title: '高转化紧迫感线报',
      content: [
        `🚨 群友速蹲！【${shortTitle}】破价了！`,
        `平时 ${original}，今天内部券直降 ${coupon}，券后只要 ${actual}🔥`,
        `✅ ${selling}（已热销 ${sales}）`,
        '🔑 复制口令直接领：{淘口令}',
        '🔗 备选直达：{短链}'
      ].join('\n')
    },
    {
      id: 'ref_comm_2',
      tag: '走心推荐',
      title: '群主亲测推荐体',
      content: [
        `今天给大家挑了个实用款👉【${shortTitle}】`,
        `主要看中：${selling}。`,
        `帮大家谈到了 ${coupon} 专属券，券后 ${actual} 到手，性价比很顶！`,
        '需要的直接拍：{短链}',
        '口令：{淘口令}'
      ].join('\n')
    },
    {
      id: 'ref_comm_3',
      tag: '极简直推',
      title: '快节奏免打扰短文案',
      content: [
        `【${shortTitle}】券后 ${actual}（原价 ${original}）`,
        `亮点：${selling}`,
        '领券口令：{淘口令}｜直达：{短链}'
      ].join('\n')
    }
  ]
}
