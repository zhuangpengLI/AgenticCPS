# 折淘客（折京客）接入与全平台授权、PID 配置指南

> 本文以 AgenticCPS 当前代码实现（`backend/qiji-module-cps` 与 `frontend/admin-vue3`）为事实来源，面向运维与业务实施人员，完整说明如何注册并接入 **折淘客 / 折京客（`vendorCode = zhetaoke`）**、完成 7 大主流联盟平台的资质自核与授权配置、创建与规范配置 PID 推广位，并在「平台配置中心」完成检测与发布上线。

---

## 一、折淘客能力全景与架构说明

AgenticCPS 已原生实现折淘客 / 折京客（`zhetaoke`）全套聚合客户端及统一活动适配器，覆盖 **7 大平台**，可作为平台**主供应商**直接上线，也可与官方直连 / 大淘客 / 好单库组合作为**备用容灾供应商**：

| 平台名称 | `platformCode` | 客户端实现类 | 商品搜索 | 口令/链接解析 | 推广转链 | 订单同步 | 官方活动/转链 | 核心必填项（基础配置） |
| :--- | :---: | :--- | :---: | :---: | :---: | :---: | :---: | :--- |
| **淘宝联盟** | `taobao` | `ZtkTaobaoVendorClient` | ✅ 全网搜/分类/类目 | ✅ 淘口令/链接 | ✅ 商品ID/口令高佣 | ✅ 订单 + 维权退款 | ✅ 活动 + 线报 | `appKey` + `authToken(sid)` + 淘宝 PID |
| **京东联盟（折京客）** | `jd` | `ZtkJdVendorClient` | ✅ 折京客库/京粉 | ✅ 链接/SKU解析 | ✅ 自动匹配官方券 | ✅ 明细行 / 联盟统一 | ✅ 活动 + 线报 | `appKey` + `unionId`（可填 `authToken`）+ 推广位 |
| **拼多多（多多进宝）** | `pdd` | `ZtkPddVendorClient` | ✅ 关键词/类目 | ✅ 详/简版解析 | ✅ 高效转链 | ✅ 增量订单 | 线报归类 | `appKey` + `defaultAdzoneId(PID)` + `pddAppKey`/`pddAppSecret` |
| **抖音联盟** | `douyin` | `ZtkDouyinVendorClient` | ✅ 商品检索 | ✅ 抖口令解析 | ✅ 商品/活动转链 | ✅ 联盟统一（`san_pingtai_id=9`） | ✅ 抖音活动列表 | `appKey` + `authToken(sid)` |
| **唯品会联盟** | `vip` | `ZtkVipVendorClient` | ✅ 关键词搜索 | ✅ 详情V2解析 | ✅ OAuth转链 | ✅ OAuth订单 | 线报归类 | `appKey` + `authToken(sid)` |
| **美团联盟** | `meituan` | `ZtkMeituanVendorClient` | ✅ 到家/到店商品券 | — | ✅ H5/短链/小程序/团口令 | ✅ 美团订单 | ✅ 美团活动 | `appKey` + `authToken(sid)` |
| **饿了么（淘宝闪购）** | `eleme` | `ZtkElemeVendorClient` | —（仅活动） | — | ✅ 活动转链 | ✅ 联盟统一（`san_pingtai_id=8`） | ✅ 闪购活动 | `appKey` + `authToken(sid)` |

### 集群地址自动路由与鉴权特点

- **统一 `appkey` 鉴权**：折淘客/折京客接口统一注入 `appkey` 参数，**不需要 `appSecret` 签名**（`appSecret` 留空即可）。
- **多集群自动路由**：当 `apiBaseUrl` 留空或填写折淘客官方域名（默认 `https://api.zhetaoke.com:10001`）时，系统自动按接口路径路由：
  - 折淘客核心接口（转链、订单、活动、淘宝搜索）：`https://api.zhetaoke.com:10001`
  - 折京客京东商品库（搜索、分类、一级类目）：`http://api.zhetaoke.com:20000`
  - 若需将淘宝全网搜索切换至 `:10003` 或走自建代理，可在供应商扩展配置 `extraConfig` 中覆写 `searchApiBaseUrl` / `zjkApiBaseUrl` / `linkApiBaseUrl` / `orderApiBaseUrl` / `activityApiBaseUrl`。

---

## 二、第一步：注册折淘客并获取核心凭证

### 2.1 官方核心入口

| 入口名称 | 官方地址 | 用途 |
| :--- | :--- | :--- |
| **折淘客官网 / 注册登录** | https://www.zhetaoke.com/ | 注册账号、实名认证、查看会员与接口额度 |
| **折淘客开放平台控制台** | https://www.zhetaoke.com/user/open/open_default.html | 查看专属 `appkey`、管理各平台授权 `sid` 与回调配置 |
| **折淘客开放 API 文档中心** | https://www.zhetaoke.com/one/api3.aspx | 查阅淘宝、京东、拼多多、抖音、唯品会、美团、饿了么全量接口规范 |
| **折京客（京东专版）** | https://j.zhetaoke.com/user/extend/extend_lingquan_default.aspx | 京东选品库与折京客参数入口 |

### 2.2 获取 `appkey` 与 `sid`

1. 登录折淘客官网，进入 **「开放平台 / 会员中心」**，完成账号实名认证与基础套餐开通。
2. 复制系统分配的 **`appkey`**（后续填入 AgenticCPS 供应商配置的 **「应用标识」** 字段）。
3. 进入折淘客后台 **「授权管理 / 联盟中心」**，按需对淘宝、抖音、唯品会、美团、饿了么分别完成联盟账号授权，记录各平台生成的 **`sid`**（后续填入 AgenticCPS 对应平台的 **「授权令牌」** 字段）。

> **重要提醒**：
> - `sid` 是按联盟账号与平台绑定的，**不同平台请分别记录对应授权产生的 `sid`**，不要混填。
> - 淘宝、唯品会、抖音等 OAuth 授权通常存在有效期（如淘宝联盟授权常见为 **30 天**），请设置运维日历提前续签，避免到期导致转链或订单同步中断。

---

## 三、第二步：各大平台官方入口、平台自核与授权配置详解

### 3.1 各大平台官方入口与授权速查总表

| 平台 | 官方联盟后台（注册/自核/PID） | 官方开放平台（自建AppKey） | 折淘客侧授权方式 | 平台自核/备案重点 |
| :--- | :--- | :--- | :--- | :--- |
| **淘宝联盟** | https://pub.alimama.com/ | https://open.taobao.com/ | 折淘客后台「淘宝账号授权」生成 `sid` | 实名认证 + 媒体（网站/App/小程序/社群）备案；渠道/会员归因需对应权限 |
| **京东联盟** | https://union.jd.com/ | https://open.jd.com/ | 绑定京东 `unionId`（高级搜索/明细订单可选配 `jdAppKey`/`jdOrderKey`） | 实名认证 + 导购媒体备案；`unionId` 需与推广位归属同一账号 |
| **拼多多（多多进宝）** | https://jinbao.pinduoduo.com/ | https://open.pinduoduo.com/ | 配置 `pddAppKey` + `pddAppSecret` + 备案 PID | **强制媒体备案与 PID 备案**；未备案易报 `60001` 或扣佣 |
| **抖音联盟** | https://buyin.jinritemai.com/ | https://op.jinritemai.com/ （穿山甲：https://www.csjplatform.com/ ） | 折淘客后台「抖音联盟授权」生成抖音 `sid` | 达人/机构实名认证；官方直连需企业+软著，走折淘客可低门槛接入 |
| **唯品会联盟** | https://union.vip.com/ | https://vop.vip.com/ | 折淘客后台「唯品会 OAuth 授权」生成唯品会 `sid` | 实名注册唯享客/唯品联盟账号，无保证金门槛 |
| **美团联盟** | https://media.meituan.com/ | https://openapi.meituan.com/ | 折淘客后台「美团联盟授权」生成美团 `sid` | 严禁虚假导流/机刷，推广场景须与报备一致 |
| **饿了么（淘宝闪购）** | https://pub.alimama.com/ | https://open.taobao.com/ | 折淘客后台「淘宝/饿了么授权」生成 `sid` | 依托淘宝联盟媒体备案与合规风控体系 |

---

### 3.2 分平台实操：自核备案 → 授权获取 → PID 创建 → AgenticCPS 参数

#### 1. 淘宝联盟（`taobao`）

1. **平台自核与媒体备案**
   - 登录 [阿里妈妈·淘宝联盟](https://pub.alimama.com/)，完成支付宝/淘宝实名认证与新手考试（如提示）。
   - 进入 **「推广管理 → 媒体管理」**，按你的真实业务形态新增媒体（导购推广、网站、App 或小程序），如实填写备案信息并等待审核通过。
   - **合规自核要点**：严禁使用未备案渠道推广、严禁劫持/诱导点击；若需使用代理分佣（`relation_id`）或会员专属返利（`special_id`），需在淘宝联盟后台额外开通「渠道管理」或「会员运营」权限。
2. **创建推广位 PID**
   - 进入 **「推广管理 → 推广位管理 → 新建推广位」**，选择已审核通过的媒体并命名保存。
   - 复制生成的 **四段式 PID**，格式必须为：`mm_账号ID_站点ID_推广位ID`（例如：`mm_10343758606_3420100257_116286950253`）。
3. **折淘客授权获取 `sid`**
   - 登录 [折淘客开放平台](https://www.zhetaoke.com/user/open/open_default.html) → **「授权管理 → 淘宝账号授权」**，使用上述同一淘宝联盟账号扫码完成授权，获取 `sid`。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：淘宝授权 `sid`（**必填**）
   - **接口基础地址（`apiBaseUrl`）**：留空或填 `https://api.zhetaoke.com:10001`
   - **备用推广位（`defaultAdzoneId`）**：四段式 PID（`mm_xxx_xxx_xxx`），同时需在向导第 3 步「推广位」中设为运行时默认通用推广位
   - **可选扩展配置（`extraConfig`）**：
     ```json
     {
       "searchApiBaseUrl": "https://api.zhetaoke.com:10003",
       "enableXianbao": "false",
       "xianbaoGroupIds": ""
     }
     ```
     > 说明：淘宝全网搜索默认走 `:10001`，实测稳定；仅在需要切分搜索集群时才配置 `searchApiBaseUrl`。

---

#### 2. 京东联盟 / 折京客（`jd`）

1. **平台自核与媒体备案**
   - 登录 [京东联盟](https://union.jd.com/)，完成个人或企业实名认证。
   - 在首页右上角或「账户管理」中查看你的 **联盟 ID（`unionId`）**（纯数字，如 `2018437167`）。
   - 进入 **「推广管理 → 导购媒体管理 / 网站管理 / APP管理」**，按真实渠道提交备案信息并完成审核。
   - 如需调用京东联盟开放接口的**关键词搜索**或**明细行订单查询**，还需在 [京东开放平台 JOS](https://open.jd.com/) 申请对应应用获取 `jdAppKey`、`jdAppSecret`，并在京东联盟「API权限管理 / 授权key」生成订单查询授权 `key`（`jdOrderKey`）。
2. **创建推广位 PID**
   - 进入京东联盟 **「推广管理 → 推广位管理 → 创建推广位」**，绑定已审核通过的媒体后生成推广位 ID（`positionId`，纯数字）或三段式 PID（`unionId_siteId_positionId`）。
   - **注意**：`ZtkJdVendorClient` 转链接口传参为 `unionId` + `positionId`（取自推广位配置），请确保推广位归属当前 `unionId` 账号。
3. **折淘客 / 折京客绑定**
   - 登录 [折京客](https://j.zhetaoke.com/user/extend/extend_lingquan_default.aspx) 或折淘客后台，在京东参数设置中核对 `unionId` 与权限状态。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：填京东 **`unionId`**（也可填在 `extraConfig.unionId`，两者填一即可，系统优先读取 `extraConfig.unionId`）
   - **接口基础地址（`apiBaseUrl`）**：留空或填 `https://api.zhetaoke.com:10001`（折京客选品库接口会自动路由至 `http://api.zhetaoke.com:20000`）
   - **备用推广位（`defaultAdzoneId`）**：京东推广位 ID（`positionId`）
   - **扩展配置（`extraConfig`）**（按需填写）：
     ```json
     {
       "unionId": "2018437167",
       "zjkApiBaseUrl": "http://api.zhetaoke.com:20000",
       "chainType": "3",
       "searchMode": "zjk",
       "orderSource": "row",
       "jdAppKey": "你的京东开放平台AppKey（可选）",
       "jdAppSecret": "你的京东开放平台AppSecret（可选）",
       "jdOrderKey": "你的京东订单授权Key（可选）"
     }
     ```
     - `chainType`：`1`-长链、`2`-短链、`3`-长短链（默认 `3`）。
     - `searchMode`：默认走折京客选品库；填 `union` 或 `jd_open` 时改走京东联盟关键词/京粉搜索（需填 `jdAppKey`、`jdAppSecret`）。
     - `orderSource`：默认走京东明细行订单接口（`open_jing_union_openz_order_row_query.ashx`）；填 `lianmeng` 时改走折淘客联盟统一订单（`san_pingtai_id=5`）。

---

#### 3. 拼多多 / 多多进宝（`pdd`）

1. **平台自核与强制媒体备案（⚠️ 高频踩坑点）**
   - 登录 [多多进宝](https://jinbao.pinduoduo.com/) 完成实名认证。
   - **必须先完成推广媒体备案**：在多多进宝后台提交真实的推广渠道（社群、公众号、小程序、网站、App 等）。拼多多对未备案流量风控极严，未备案 PID 调接口常返回 `60001` 错误，或发生订单结算被判定违规扣佣。
   - 登录 [拼多多开放平台](https://open.pinduoduo.com/)（多多客应用），获取对应的 **`pddAppKey`**（`client_id`）与 **`pddAppSecret`**（`client_secret`），确保应用已开通多多进宝商品搜索、转链与订单查询权限。
2. **创建推广位 PID**
   - 在多多进宝后台 **「推广管理 → 推广位管理 → 新建推广位」** 创建推广位，格式为两段式数字（例如 `12345678_987654321`）。
   - 如果采用多账号或渠道归因，请确认该 PID 已完成官方授权备案绑定（`authority` 备案）。
3. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **备用推广位（`defaultAdzoneId`）**：拼多多推广位 PID（**必填**，Schema 强制校验）
   - **接口基础地址（`apiBaseUrl`）**：留空或填 `https://api.zhetaoke.com:10001`
   - **扩展配置（`extraConfig`）**（**核心必填**，`ZtkPddVendorClient` 搜索/类目/转链/订单均依赖此项）：
     ```json
     {
       "pddAppKey": "你的拼多多开放平台 client_id",
       "pddAppSecret": "你的拼多多开放平台 client_secret"
     }
     ```
   - **归因机制说明**：AgenticCPS 转链时会自动将 `externalId` 封装为 `custom_parameters={"uid":"...","sid":""}`，订单同步时自动从 `custom_parameters` 反解 `uid` 完成会员返利归因。

---

#### 4. 抖音联盟（`douyin`）

1. **平台自核与准入说明**
   - 抖音官方百应直连（[巨量百应](https://buyin.jinritemai.com/) / [抖店开放平台](https://op.jinritemai.com/)）要求企业法人主体、软件著作权与 ICP 备案，个人及初创团队门槛较高。
   - 通过 **折淘客抖音通道**，只需按折淘客指引完成抖音联盟账号/达人授权即可调用商品检索、抖口令解析、商品与活动转链以及统一订单同步。
2. **折淘客授权获取 `sid`**
   - 登录折淘客后台 → **「授权管理 → 抖音联盟授权」**，按页面指引完成抖音联盟账号授权，获取抖音专用 **`sid`**。
   - 连接测试会调用 `/api/open_douyin_activity_list.ashx` 验证 `appkey` 与抖音 `sid` 是否有效。
3. **推广位配置**
   - 抖音转链与归因核心依赖 `sid` 与透传参数 `external_info`。
   - 为满足 AgenticCPS「平台配置中心」第 3 步运行时默认推广位校验，需在「推广位」步骤新建一条 **通用（`GENERAL`）** 推广位（例如 ID 填 `douyin_default` 或你在折淘客/抖音侧对应的渠道标识）并设为默认。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：抖音授权 `sid`（**必填**）
   - **订单同步说明**：自动调用折淘客联盟统一订单接口（`open_lianmeng_orderList.ashx`，`san_pingtai_id=9`）。

---

#### 5. 唯品会联盟（`vip`）

1. **平台自核与入驻**
   - 登录 [唯品会联盟（唯享客）](https://union.vip.com/) 完成个人或企业实名认证（无保证金、无软著要求）。
   - 如需自研直连可同步了解 [唯品会开放平台 VOP](https://vop.vip.com/)；走折淘客则直接通过 OAuth 授权即可。
2. **折淘客授权获取 `sid`**
   - 登录折淘客后台 → **「授权管理 → 唯品会授权」**，使用唯享客账号完成 OAuth 授权，记录生成的唯品会 **`sid`**。
   - 连接测试会调用 `/api/vip_shouquaninfo.ashx` 校验该 `sid` 授权状态。
3. **推广位 / 渠道标识（`chanTag`）配置**
   - 在唯品会联盟创建推广位或定义渠道标识（`chanTag`），配置到 AgenticCPS 推广位并设为默认；转链时系统自动传入 `chanTag` 与会员归因字段 `statParam`。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：唯品会授权 `sid`（**必填**）

---

#### 6. 美团联盟（`meituan`）

1. **平台自核与风控要求**
   - 美团官方直连（[美团联盟媒体平台](https://media.meituan.com/) / [美团开放平台](https://openapi.meituan.com/)）需企业执照与媒体资质备案；通过折淘客美团通道可快速接入美团到家/到店商品券搜索、外卖红包/大促活动转链与订单同步。
   - **风控自核**：美团对诱导点击、刷单、异常归因打击严格，务必确保真实用户转化场景。
2. **折淘客授权获取 `sid`**
   - 登录折淘客后台 → **「授权管理 → 美团联盟授权」**，获取美团授权 **`sid`**。
3. **推广位与归因说明**
   - 美团转链通过 `sid` + `actId` + `customer_id` 完成归因。
   - **格式约束**：折淘客美团接口要求 `customer_id` **仅允许纯数字且最长 11 位**，AgenticCPS 已在底层自动清洗非数字字符并截断至 11 位。
   - 在 AgenticCPS 第 3 步「推广位」创建一条通用默认推广位（如 `meituan_default`）即可满足平台校验。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：美团授权 `sid`（**必填**）
   - **可选扩展配置（`extraConfig`）**：
     ```json
     {
       "linkType": "2",
       "platform": "1",
       "bizLine": "",
       "defaultActId": "",
       "miniCode": "",
       "longitude": "",
       "latitude": ""
     }
     ```

---

#### 7. 饿了么 / 淘宝闪购（`eleme`）

1. **平台自核与说明**
   - 饿了么 / 淘宝闪购属于阿里本地生活分销业务，依托 [阿里妈妈·淘宝联盟](https://pub.alimama.com/) 媒体备案与合规体系。
   - **能力边界**：折淘客饿了么客户端（`ZtkElemeVendorClient`）**仅提供官方活动拉取/转链与订单同步**（`san_pingtai_id=8`），不提供常规单品库搜索，请配合「活动广场」使用。
2. **折淘客授权获取 `sid`**
   - 在折淘客后台完成淘宝/饿了么联盟授权并获取 **`sid`**。
3. **推广位与转链模式**
   - **默认模式**：走 `/api/open_eleme_generateLink.ashx`，参数为 `sid` + `activity_id`（默认 `10144`）+ `customer_id`（同样限 11 位纯数字）。推广位配置一条通用默认推广位（如 `eleme_default` 或四段式淘宝 PID）。
   - **官方活动兼容模式**：若在 `extraConfig` 中配置 `{"linkMode": "official_activity"}`，则会调用 `/api/open_activitylink_get.ashx`，此时**必须配置四段式淘宝 PID（`mm_账号ID_站点ID_推广位ID`）**，系统会自动拆分提取 `site_id` 和 `adzone_id`。
4. **AgenticCPS 配置映射**
   - **应用标识（`appKey`）**：折淘客 `appkey`（**必填**）
   - **授权令牌（`authToken`）**：饿了么/淘宝授权 `sid`（**必填**）

---

## 四、第三步：AgenticCPS 后台五步接入与 PID 配置操作

推荐统一使用管理后台的 **「联盟配置 → 平台配置中心」** 五步向导完成配置与发布（不建议手工直接改库）。

### 步骤 1：平台信息

1. 进入 **「联盟配置 → 平台配置中心」**。
2. 已有平台点击对应行 **「配置」**；首次接入点击 **「接入新平台」**，选择平台编码（`taobao` / `jd` / `pdd` / `douyin` / `vip` / `meituan` / `eleme`）并填写平台名称。

### 步骤 2：API 供应商配置

1. 点击 **「添加供应商」**，在弹窗中：
   - **供应商编码**：选择 **「折淘客（`zhetaoke`）」**（系统自动填充供应商名称与聚合平台类型）。
   - **应用标识**：填写折淘客 `appkey`。
   - **授权令牌**：填写对应平台的授权 `sid`（京东可填 `unionId`）。
   - **接口基础地址**：留空即可（自动路由官方集群），或填 `https://api.zhetaoke.com:10001`。
   - **备用推广位**：建议填写该平台默认 PID（拼多多为必填）。
   - **优先级与启用**：开启「启用」开关；若同时接入了多个供应商（如官方 + 大淘客 + 好单库 + 折淘客），可在列表中点击 **「设为主供应商」** 决定首选通道，其余启用供应商自动作为兜底备用通道。
2. 保存弹窗后，可点击该行 **「测试」** 按钮单独校验折淘客连通性（不会修改草稿发布状态）。

> **扩展配置（`extraConfig`）说明**：拼多多必填的 `pddAppKey` / `pddAppSecret`、京东可选的 `unionId` / `jdAppKey` / `jdAppSecret` / `jdOrderKey` / `chainType`、以及实时线报参数 `enableXianbao` / `xianbaoGroupIds`，如果未在向导字段中展开，可在 **「联盟配置 → 平台对接中心（API 供应商管理）」** 中编辑该供应商的 `extraConfig` JSON 字段，或发布后补充保存。

### 步骤 3：推广位（PID）创建与规范配置

在「推广位」步骤点击 **「添加推广位」**（或使用 **「批量粘贴」** 快速导入），AgenticCPS 支持三类推广位并执行严格的归因校验（`CpsAdzoneAttributionValidator`）：

| 推广位类型 | UI 选项值 | 适用场景 | 必填与格式校验规则 |
| :--- | :---: | :--- | :--- |
| **通用推广位** | `通用 (GENERAL)` | 平台默认兜底推广、公共商品搜索、非专属转链 | **每个平台必须至少有 1 个已启用的通用推广位，且运行时默认推广位只能唯一指向其中 1 个** |
| **渠道推广位** | `渠道 (CHANNEL)` | 代理商/分销渠道绑定分佣 | 必填「关系 ID（`relationId`）」；**淘宝平台额外必填「渠道关系 ID（`externalRelationId`）」** |
| **会员推广位** | `会员 (MEMBER)` | 会员专属 PID 归因返利 | 必填「关系 ID（`relationId`）」；**淘宝平台额外要求**：① 推广位 ID 必须严格符合 `mm_数字_数字_数字` 格式；② 必填纯数字的「会员 Special ID（`externalSpecialId`）」 |

**各平台通用默认推广位 ID 填写规范速查**：

- **淘宝（`taobao`）**：四段式 `mm_账号ID_站点ID_推广位ID`（如 `mm_10343758606_3420100257_116286950253`）
- **京东（`jd`）**：京东联盟推广位 ID `positionId`（如 `3107726628`）或三段式 PID（与所用其他供应商兼容时注意核对）
- **拼多多（`pdd`）**：多多进宝两段式 PID（如 `12345678_987654321`）
- **唯品会（`vip`）**：唯品会联盟 `chanTag` / 推广位标识
- **抖音 / 美团 / 饿了么**：可填平台侧渠道位或占位默认标识（如 `douyin_default` / `meituan_default` / `eleme_default`；若饿了么启用 `official_activity` 模式则填淘宝四段式 PID）

> 添加完成后，务必确认目标通用推广位行显示绿色 **「默认」** 标签（如未标记，点击该行 **「设为默认」**）。

### 步骤 4：返利配置

1. 点击 **「添加返利规则」**，配置一条**平台默认返利规则**：
   - 不选择具体会员等级（留空即为平台默认）
   - 优先级填 `0`
   - 返利比例填 `0 ~ 100`（如 `50` 表示按联盟佣金的 50% 返利给会员）
   - 开启「启用」开关
2. 如需分等级差异化返利，可继续新增对应会员等级规则（平台接入工作台不允许配置个人返利规则）。

### 步骤 5：检测与启用

1. 进入 **「检测与启用」** 步骤，确认配置摘要显示「配置摘要完整，可以执行连接测试」。
2. 点击 **「连接测试」**：
   - 系统会先校验配置完整性，再逐一检测所有**已启用**的 API 供应商。
   - **多供应商容错规则**：若当前平台配置了多个已启用供应商（例如官方 + 大淘客 + 好单库 + 折淘客），**只要至少有 1 个供应商连接测试通过**，整体检测即判定通过（状态变为 `READY`），页面顶部提示「部分供应商连接成功，可继续发布并启用」，并解锁发布按钮；失败项仍会展示具体脱敏诊断信息供后续修复。
   - 若所有已启用供应商均测试失败，则状态为 `FAILED`，需根据提示修正后重新测试。
3. 检测通过后，点击：
   - **「发布并启用」**：将草稿原子写入运行时配置表并立即启用该平台对外提供服务；
   - **「发布但保持禁用」**：先发布运行时配置但暂不对前端/C 端开放流量，待后续在列表页点击「启用」。

---

## 五、第四步：活动广场与实时线报同步配置（可选）

`ZtkActivityVendorClient` 已接入 AgenticCPS 活动同步体系，支持：

1. **官方活动同步**：自动覆盖淘宝（`type=0`）、美团（`type=10`）、饿了么（`type=11`）、京东（`type=12`）与抖音官方活动列表（需配置抖音 `sid`），并在领券/推广时按平台实时转链。
2. **实时线报同步（默认关闭，按需开启）**：
   在淘宝折淘客供应商的 `extraConfig` 中加入以下字段即可开启 `/api/api_xianbao.ashx` 同步：
   ```json
   {
     "enableXianbao": "true",
     "xianbaoGroupType": "0",
     "xianbaoGroupIds": "群号1,群号2"
   }
   ```
   - `xianbaoGroupIds`：多个线报群号使用英文逗号分隔；配置了 `xianbaoGroupIds` 时即使不显式传 `enableXianbao` 也会自动开启。
   - 当折淘客返回 `status=301`（近 24 小时无新线报数据）时，系统会按合法空页处理，不会判定为故障。

---

## 六、第五步：上线前平台自核清单与常见报错排查

### 6.1 上线前自核检查清单（建议逐项勾选）

- [ ] **账号与媒体备案一致**：各联盟后台均已完成实名认证，且实际推广渠道（小程序/H5/App/社群）与备案信息一致，不存在跨渠道混用 PID。
- [ ] **凭证归属一致**：折淘客授权的 `sid`、京东 `unionId`、淘宝/拼多多 PID 均归属于同一联盟主账号，避免“A 账号的 `sid` 配 B 账号的 PID”导致掉单或报错。
- [ ] **授权续签机制**：淘宝/唯品会/抖音等有时效的授权已登记到期提醒（建议每 20~25 天巡检并续签一次）。
- [ ] **转链与订单同步闭环**：**必须使用折淘客转链接口生成的推广链接/口令完成真实下单测试**，折淘客订单接口才能准确同步到该笔订单；不要拿未转链的原商品链接测试订单同步。
- [ ] **归因字段验证**：下单测试后在订单同步记录中核对 `adzone_id`、`special_id`/`relation_id`（淘宝）、`subUnionId`（京东）、`custom_parameters.uid`（拼多多）、`customer_id`（美团/饿了么）是否回传成功，确保自动返利可准确归属会员。
- [ ] **多供应商兜底验证**：若某平台同时配置了官方 API 与折淘客，建议确认优先级顺序，并定期检查每个供应商的可用状态。

### 6.2 常见连接测试与运行报错排查表

AgenticCPS 对折淘客上游错误做了脱敏识别，遇到报错可按以下标准码快速定位：

| 错误码 | 后台提示文案 | 常见原因 | 处理建议 |
| :--- | :--- | :--- | :--- |
| `ZTK_APPKEY_INVALID` | 折淘客 appkey 未配置或无效 | `appKey` 填错、有多余空格，或账号未开通接口权限 | 登录折淘客开放平台重新核对并复制 `appkey` |
| `ZTK_AUTH_EXPIRED` | 折淘客对应联盟账号授权 SID 无效或已过期 | 未填写 `authToken`、填错平台 `sid`，或淘宝/唯品会/抖音授权已过期 | 进入折淘客「授权管理」重新授权对应平台并更新「授权令牌」 |
| `ZTK_PID_OR_UNION_INVALID` | 折淘客推广位 PID 或京东 unionId 配置异常 | 淘宝 PID 非四段式、PID 与 `sid` 不属同一账号，或京东 `unionId` 未授权 | 检查 PID 格式与归属账号；京东确认 `authToken`/`extraConfig.unionId` 与 `positionId` 匹配 |
| `ZTK_RATE_LIMITED` | 折淘客接口调用频率超限 | 短时间并发过高（如定时任务并发扫单） | 降低同步频次与并发，或在供应商配置中调低 `rateLimitPerMinute` |
| `ZTK_QUOTA_EXCEEDED` | 折淘客账号额度或服务套餐不足 | 折淘客账号余额/金币不足或会员套餐已到期 | 前往折淘客官网后台充值或续费对应接口套餐 |
| `ZTK_NO_PERMISSION` | 折淘客当前账号无权调用该接口 | 对应平台授权未开通或接口属高阶权限 | 核查折淘客后台该平台授权状态及会员等级权限 |
| `ZTK_UPSTREAM_REJECTED` | 折淘客上游接口拒绝请求 | 拼多多缺少 `pddAppKey`/`pddAppSecret`、PID 未备案（如 `60001`）或附加参数不合法 | 核对 `extraConfig` 必填项及对应联盟平台媒体备案状态 |
| `status=301`（非报错） | 无符合条件数据 / 近 24 小时无新数据 | 当前时间窗无新订单或无新线报 | 属折淘客正常空数据约定，系统已自动按空列表处理，无需干预 |

---

## 七、相关参考文档

- [AgenticCPS 支持平台与 API 供应商接入指南](./cps-platforms-and-vendors-guide.md)
- [大淘客、好单库、聚推客接入配置指南](./cps-vendor-onboarding-dataoke-haodanku-jutuike.md)
- [淘宝联盟官方 API 接入说明](./taobao-official-api-integration.md)
- [京东联盟官方 API 集成指南](./jd-official-api-integration.md)
- [美团联盟官方 API 接入指南](./meituan-official-api-integration.md)
- [抖音电商联盟官方 API 接入指南](./douyin-official-api-integration.md)
- [淘宝闪购官方 OpenAPI 接入指南](./taobao-shangou-official-api-integration.md)
