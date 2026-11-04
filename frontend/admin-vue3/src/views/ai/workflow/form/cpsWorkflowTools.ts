/**
 * AI 工作流 CPS 及系统业务工具定义与中文元数据
 */

export interface CpsWorkflowToolItem {
  name: string
  title: string
  description: string
  category: 'search' | 'promotion' | 'recommend' | 'finance' | 'cpx'
  icon: string
  defaultParameters?: Array<{
    name: string
    dataType: string
    description?: string
  }>
}

// 常用 SVG 图标
export const SVG_ICONS = {
  search: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M18.031 16.6168L22.3137 20.8995L20.8995 22.3137L16.6168 18.031C15.0769 19.263 13.124 20 11 20C6.032 20 2 15.968 2 11C2 6.032 6.032 2 11 2C15.968 2 20 6.032 20 11C20 13.124 19.263 15.0769 18.031 16.6168ZM16.0247 15.8748C17.2475 14.6146 18 12.8956 18 11C18 7.1325 14.8675 4 11 4C7.1325 4 4 7.1325 4 11C4 14.8675 7.1325 18 11 18C12.8956 18 14.6146 17.2475 15.8748 16.0247L16.0247 15.8748Z"></path></svg>',
  compare: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M12 1L21.5 6.5V8.5L12 14L2.5 8.5V6.5L12 1ZM4.72 7L12 11.23L19.28 7L12 2.77L4.72 7ZM2 10.5L12 16.28L22 10.5V12.72L12 18.5L2 12.72V10.5ZM2 15L12 20.78L22 15V17.22L12 23L2 17.22V15Z"></path></svg>',
  link: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M18.364 15.536L16.95 14.122L18.364 12.707C19.926 11.145 19.926 8.608 18.364 7.046C16.802 5.484 14.265 5.484 12.703 7.046L11.288 8.46L9.874 7.046L11.288 5.632C13.632 3.289 17.435 3.289 19.778 5.632C22.121 7.975 22.121 11.778 19.778 14.122L18.364 15.536ZM12.712 15.54L14.126 16.954L12.712 18.368C10.368 20.711 6.565 20.711 4.222 18.368C1.879 16.025 1.879 12.222 4.222 9.878L5.636 8.464L7.05 9.878L5.636 11.293C4.074 12.855 4.074 15.392 5.636 16.954C7.198 18.516 9.735 18.516 11.298 16.954L12.712 15.54ZM8.464 14.122L14.121 8.464L15.536 9.879L9.879 15.536L8.464 14.122Z"></path></svg>',
  order: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M3 3H21C21.5523 3 22 3.44772 22 4V20C22 20.5523 21.5523 21 21 21H3C2.44772 21 2 20.5523 2 20V4C2 3.44772 2.44772 3 3 3ZM4 5V19H20V5H4ZM6 7H18V9H6V7ZM6 11H18V13H6V11ZM6 15H14V17H6V15Z"></path></svg>',
  wallet: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M22 6H20V4C20 2.89543 19.1046 2 18 2H4C2.89543 2 2 2.89543 2 4V20C2 21.1046 2.89543 22 4 22H18C19.1046 22 20 21.1046 20 20V18H22C22.5523 18 23 17.5523 23 17V7C23 6.44772 22.5523 6 22 6ZM18 20H4V4H18V6H12C11.4477 6 11 6.44772 11 7V17C11 17.5523 11.4477 18 12 18H18V20ZM21 16H13V8H21V16ZM16 13C16.5523 13 17 12.5523 17 12C17 11.4477 16.5523 11 16 11C15.4477 11 15 11.4477 15 12C15 12.5523 15.4477 13 16 13Z"></path></svg>',
  magic: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M12 2L14.2 7.8L20 10L14.2 12.2L12 18L9.8 12.2L4 10L9.8 7.8L12 2ZM19 16L20.1 18.9L23 20L20.1 21.1L19 24L17.9 21.1L15 20L17.9 18.9L19 16ZM5 16L6.1 18.9L9 20L6.1 21.1L5 24L3.9 21.1L1 20L3.9 18.9L5 16Z"></path></svg>',
  chart: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M3 3H5V19H21V21H3V3ZM7 10H10V17H7V10ZM12 6H15V17H12V6ZM17 13H20V17H17V13Z"></path></svg>',
  task: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M19 3H14.82C14.4 1.84 13.3 1 12 1C10.7 1 9.6 1.84 9.18 3H5C3.9 3 3 3.9 3 5V19C3 20.1 3.9 21 5 21H19C20.1 21 21 20.1 21 19V5C21 3.9 20.1 3 19 3ZM12 3C12.55 3 13 3.45 13 4C13 4.55 12.55 5 12 5C11.45 5 11 4.55 11 4C11 3.45 11.45 3 12 3ZM10 17L5 12L6.41 10.59L10 14.17L17.59 6.58L19 8L10 17Z"></path></svg>'
}

export const CPS_WORKFLOW_TOOLS: CpsWorkflowToolItem[] = [
  {
    name: 'cps_search_goods',
    title: '商品搜索',
    description: '多平台商品搜索，返回商品标题、价格、券后价、优惠券、佣金与销量',
    category: 'search',
    icon: SVG_ICONS.search,
    defaultParameters: [
      { name: 'keyword', dataType: 'String', description: '搜索关键词' },
      { name: 'platform', dataType: 'String', description: '平台(tb/jd/pdd/vip)' },
      { name: 'pageNo', dataType: 'Number', description: '页码' },
      { name: 'pageSize', dataType: 'Number', description: '每页数量' }
    ]
  },
  {
    name: 'cps_compare_prices',
    title: '全网比价',
    description: '跨平台商品比价，按券后价、到手净价和佣金对比推荐最优商品',
    category: 'search',
    icon: SVG_ICONS.compare,
    defaultParameters: [
      { name: 'keyword', dataType: 'String', description: '比价商品关键词' }
    ]
  },
  {
    name: 'cps_generate_link',
    title: '生成推广链接',
    description: '为指定商品生成 CPS 推广转链、短链、淘口令及预估返利',
    category: 'promotion',
    icon: SVG_ICONS.link,
    defaultParameters: [
      { name: 'goodsId', dataType: 'String', description: '商品ID' },
      { name: 'platform', dataType: 'String', description: '所属平台' },
      { name: 'itemUrl', dataType: 'String', description: '原始商品链接' }
    ]
  },
  {
    name: 'cps_query_orders',
    title: '订单查询',
    description: '查询当前可信会员名下的 CPS 订单及返利结算状态',
    category: 'finance',
    icon: SVG_ICONS.order,
    defaultParameters: [
      { name: 'pageNo', dataType: 'Number', description: '页码' },
      { name: 'pageSize', dataType: 'Number', description: '每页数量' }
    ]
  },
  {
    name: 'cps_get_rebate_summary',
    title: '返利汇总',
    description: '查询当前会员名下的返利账户概览、待结算返利和结算记录',
    category: 'finance',
    icon: SVG_ICONS.wallet,
    defaultParameters: [
      { name: 'days', dataType: 'Number', description: '查询天数(默认30)' }
    ]
  },
  {
    name: 'cps_recommend_by_scene',
    title: '场景化推荐',
    description: '按 AIoT 或自然语言场景需求推荐高匹配度的 CPS 商品',
    category: 'recommend',
    icon: SVG_ICONS.magic,
    defaultParameters: [
      { name: 'scene', dataType: 'String', description: '场景描述或需求' },
      { name: 'limit', dataType: 'Number', description: '推荐数量' }
    ]
  },
  {
    name: 'cps_purchase_decision',
    title: '购买决策分析',
    description: '基于候选商品和证据给出多维度比对与购买决策建议',
    category: 'recommend',
    icon: SVG_ICONS.magic,
    defaultParameters: [
      { name: 'goodsId', dataType: 'String', description: '商品ID' },
      { name: 'platform', dataType: 'String', description: '平台' }
    ]
  },
  {
    name: 'cps_promotion_strategy_advice',
    title: '推广策略建议',
    description: '结合目标人群、渠道、价格和归因约束生成 CPS 推广策略',
    category: 'promotion',
    icon: SVG_ICONS.magic
  },
  {
    name: 'cps_explain_rebate',
    title: '返利规则解释',
    description: '解释 CPS 返利计算规则、优先级与冻结结算流程',
    category: 'finance',
    icon: SVG_ICONS.wallet
  },
  {
    name: 'cps_list_selection_themes',
    title: '选品专题列表',
    description: '查询运营已发布的精选选品专题列表',
    category: 'recommend',
    icon: SVG_ICONS.chart
  },
  {
    name: 'cps_recommend_from_selection_theme',
    title: '选品专题推荐',
    description: '从已发布的选品专题中推荐高佣金、高转化商品',
    category: 'recommend',
    icon: SVG_ICONS.magic,
    defaultParameters: [
      { name: 'themeId', dataType: 'Number', description: '专题ID' },
      { name: 'limit', dataType: 'Number', description: '推荐数量' }
    ]
  },
  {
    name: 'cps_get_rebate_balance',
    title: '返利余额查询',
    description: '查询当前会员可兑换/可提现的返利余额',
    category: 'finance',
    icon: SVG_ICONS.wallet
  },
  {
    name: 'cps_create_token_exchange',
    title: '创建返利兑换',
    description: '创建当前会员的 CPS 返利兑换 Token 订单',
    category: 'finance',
    icon: SVG_ICONS.wallet,
    defaultParameters: [
      { name: 'exchangeAmountCents', dataType: 'Number', description: '兑换返利金额(分)' }
    ]
  },
  {
    name: 'cps_query_exchange_status',
    title: '兑换状态查询',
    description: '查询返利兑换 Token 订单的执行与补偿状态',
    category: 'finance',
    icon: SVG_ICONS.wallet,
    defaultParameters: [
      { name: 'exchangeOrderId', dataType: 'Number', description: '兑换订单ID' }
    ]
  },
  {
    name: 'cps_find_resonance_goods',
    title: '共振选品',
    description: '聚合综合搜索、销量、高佣、热销候选规则评分推荐',
    category: 'search',
    icon: SVG_ICONS.search,
    defaultParameters: [
      { name: 'keyword', dataType: 'String', description: '关键词' }
    ]
  },
  {
    name: 'cps_find_alternatives',
    title: '替代商品推荐',
    description: '为商品寻找价格相近、销量可靠且佣金更优的替代候选',
    category: 'search',
    icon: SVG_ICONS.compare,
    defaultParameters: [
      { name: 'keyword', dataType: 'String', description: '商品或类目' }
    ]
  },
  {
    name: 'cps_analyze_goods_detail',
    title: '商品画像分析',
    description: '分析候选商品价格带、优惠券、佣金与平台覆盖画像',
    category: 'search',
    icon: SVG_ICONS.chart
  },
  {
    name: 'cps_analyze_order_profile',
    title: '订单画像分析',
    description: '分析会员最近成交画像、GMV、返利分布与热销品',
    category: 'finance',
    icon: SVG_ICONS.chart
  },
  {
    name: 'cps_analyze_order_trend',
    title: '订单趋势分析',
    description: '分析会员 CPS 订单成交与返利的时间趋势',
    category: 'finance',
    icon: SVG_ICONS.chart
  },
  {
    name: 'cpx_list_tasks',
    title: 'CPX任务列表',
    description: '查询已发布的 CPX/CPS 活动与拉新推广任务',
    category: 'cpx',
    icon: SVG_ICONS.task
  },
  {
    name: 'cpx_get_task_detail',
    title: 'CPX任务详情',
    description: '查询指定 CPX 任务规则与奖励明细',
    category: 'cpx',
    icon: SVG_ICONS.task,
    defaultParameters: [
      { name: 'taskId', dataType: 'Number', description: '任务ID' }
    ]
  },
  {
    name: 'cpx_generate_tracking_link',
    title: 'CPX追踪链接',
    description: '生成带归因跟踪参数的 CPX 推广链接',
    category: 'cpx',
    icon: SVG_ICONS.link,
    defaultParameters: [
      { name: 'taskId', dataType: 'Number', description: '任务ID' }
    ]
  },
  {
    name: 'cpx_query_conversions',
    title: 'CPX转化查询',
    description: '查询当前会员名下的 CPX 转化与佣金结算明细',
    category: 'cpx',
    icon: SVG_ICONS.task
  },
  {
    name: 'cpx_recommend_tasks_by_scene',
    title: 'CPX场景推荐',
    description: '按场景需求推荐最适合推广的 CPX 任务',
    category: 'cpx',
    icon: SVG_ICONS.magic
  },
  {
    name: 'cpx_search_articles',
    title: 'CPX文章搜索',
    description: '搜索 CPX 种草带货文章与营销素材',
    category: 'cpx',
    icon: SVG_ICONS.search,
    defaultParameters: [
      { name: 'keyword', dataType: 'String', description: '搜索关键词' }
    ]
  }
]

/**
 * 已知常用系统与扩展业务工具中文翻译字典
 */
export const KNOWN_TOOL_META: Record<
  string,
  { title: string; description: string; icon?: string }
> = {
  // CPS 资产与兑换
  cps_create_token_exchange: {
    title: '创建返利兑换',
    description: '创建当前会员的 CPS 返利兑换 Token 订单',
    icon: SVG_ICONS.wallet
  },
  cps_query_exchange_status: {
    title: '兑换状态查询',
    description: '查询返利兑换 Token 订单的执行与补偿状态',
    icon: SVG_ICONS.wallet
  },
  cps_get_rebate_balance: {
    title: '返利余额查询',
    description: '查询当前会员可兑换/可提现的返利余额',
    icon: SVG_ICONS.wallet
  },

  // MCP 文件系统工具
  mcp_filesystem_read_file: {
    title: '读取文件内容',
    description: '通过文件系统 MCP 工具读取本地文件内容',
    icon: SVG_ICONS.task
  },
  mcp_filesystem_write_file: {
    title: '写入文件内容',
    description: '通过文件系统 MCP 工具向本地文件写入内容',
    icon: SVG_ICONS.task
  },
  mcp_filesystem_list_directory: {
    title: '列出目录内容',
    description: '列出指定目录下的所有文件和文件夹列表',
    icon: SVG_ICONS.order
  },
  mcp_filesystem_create_directory: {
    title: '创建文件目录',
    description: '在指定路径创建新目录',
    icon: SVG_ICONS.order
  },
  mcp_filesystem_move_file: {
    title: '移动重命名文件',
    description: '移动或重命名指定文件路径',
    icon: SVG_ICONS.task
  },
  mcp_filesystem_search_files: {
    title: '搜索目录文件',
    description: '在指定目录下搜索匹配的文件',
    icon: SVG_ICONS.search
  },
  mcp_filesystem_get_file_info: {
    title: '获取文件信息',
    description: '获取指定文件的大小、修改时间等元数据',
    icon: SVG_ICONS.task
  },
  mcp_filesystem_list_allowed_directories: {
    title: '查看允许目录',
    description: '获取文件系统允许访问的根目录列表',
    icon: SVG_ICONS.order
  },

  // 人员管理工具 (PersonService)
  ps_get_person_by_id: {
    title: '人员信息查询',
    description: '根据人员编号 ID 获取人员详细档案',
    icon: SVG_ICONS.order
  },
  ps_create_person: {
    title: '创建人员档案',
    description: '新增一条人员档案信息记录',
    icon: SVG_ICONS.task
  },
  ps_get_all_persons: {
    title: '查询所有人员',
    description: '获取系统所有人员列表档案',
    icon: SVG_ICONS.order
  },
  ps_update_person: {
    title: '更新人员信息',
    description: '更新指定人员的档案信息',
    icon: SVG_ICONS.task
  },
  ps_delete_person: {
    title: '删除人员档案',
    description: '删除指定编号的人员记录',
    icon: SVG_ICONS.task
  },
  ps_get_person_by_email: {
    title: '按邮箱查人员',
    description: '通过电子邮箱地址查询对应人员档案',
    icon: SVG_ICONS.search
  },
  ps_get_persons_by_job_title: {
    title: '按职位查人员',
    description: '通过工作职位筛选对应的人员列表',
    icon: SVG_ICONS.search
  },
  ps_get_persons_by_age_range: {
    title: '按年龄查人员',
    description: '通过年龄范围区间筛选人员列表',
    icon: SVG_ICONS.search
  },

  // 基础系统与示例工具
  user_profile_query: {
    title: '用户信息查询',
    description: '根据用户编号查询系统管理员或会员详细个人资料',
    icon: SVG_ICONS.order
  },
  weather_query: {
    title: '查询城市天气',
    description: '查询指定城市的实时天气与气温情况',
    icon: SVG_ICONS.magic
  },
  directory_list: {
    title: '列出目录文件',
    description: '列出服务器指定目录下的文件与子目录列表',
    icon: SVG_ICONS.order
  }
}

/**
 * 解析任意工具的中文标题与描述说明
 */
export const resolveToolMeta = (name: string, rawDescription?: string) => {
  // 1. 已知字典匹配
  if (KNOWN_TOOL_META[name]) {
    return {
      title: KNOWN_TOOL_META[name].title,
      description: KNOWN_TOOL_META[name].description,
      icon: KNOWN_TOOL_META[name].icon || SVG_ICONS.task
    }
  }

  // 2. CPS 预设工具匹配
  const cpsTool = CPS_WORKFLOW_TOOLS.find((t) => t.name === name)
  if (cpsTool) {
    return {
      title: cpsTool.title,
      description: cpsTool.description,
      icon: cpsTool.icon
    }
  }

  // 3. 动态从 description 提取中文说明
  let title = name
  let desc = rawDescription || '业务工具'

  if (rawDescription && /[\u4e00-\u9fa5]/.test(rawDescription)) {
    const cleanDesc = rawDescription.replace(/^(工具：|功能：|接口：|说明：)/, '').trim()
    const phrase = cleanDesc.split(/[，,。；;\s]/)[0]
    if (phrase && phrase.length >= 2 && phrase.length <= 10) {
      title = phrase
    } else if (cleanDesc.length <= 8) {
      title = cleanDesc
    }
    desc = cleanDesc
  }

  return {
    title,
    description: desc,
    icon: SVG_ICONS.task
  }
}

/**
 * 转换为 Tinyflow provider.internal 所需的下拉选项格式
 */
export const getCpsInternalToolOptions = () => {
  return CPS_WORKFLOW_TOOLS.map((t) => ({
    value: t.name,
    label: `${t.title} [${t.name}] - ${t.description}`
  }))
}

/**
 * 转换为 Tinyflow 侧边栏业务工具列表项
 */
export const getCpsWorkflowToolbarItems = () => {
  return CPS_WORKFLOW_TOOLS.map((t) => ({
    icon: t.icon,
    title: t.title,
    type: 'internalNode',
    description: t.description,
    extra: {
      method: t.name,
      parameters: (t.defaultParameters || []).map((p, idx) => ({
        id: `param_${idx + 1}`,
        name: p.name,
        dataType: p.dataType,
        refType: 'INPUT'
      })),
      outputDefs: [
        {
          id: 'out_result',
          name: 'result',
          dataType: 'Object'
        }
      ]
    }
  }))
}
