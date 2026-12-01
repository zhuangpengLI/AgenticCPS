**严肃声明：现在、未来都不会有商业版本，所有代码全部开源!！**

**「我喜欢写代码，乐此不疲」**  
**「我喜欢做开源，以此为乐」**

我 🐶 在上海艰苦奋斗，早中晚在 top3 大厂认真搬砖，夜里为开源做贡献。

如果这个项目让你有所收获，记得 Star 关注哦，这对我是非常不错的鼓励与支持。

## 本项目开发与验证

- 使用 Node.js 22 或更新版本运行 `npm test`，执行商城主线合并的行为回归测试，无需额外测试依赖。
- H5 编译与发行继续使用 HBuilderX，工程不引入独立 uni-app CLI 依赖；现有部署打包入口为 `backend/script/docker/build-package.ps1 -Mobile`。
- 微信小程序体验版可通过 `SHOPRO_TRIAL_BASE_URL` 指定接口地址。未设置时沿用 `SHOPRO_BASE_URL`；本地开发仍使用 `SHOPRO_DEV_BASE_URL`，生产 H5 保留同源 API、`/h5/` 链接和原有 ASR 配置。
- `vue` 为显式 npm 依赖，应用编译与运行时使用 HBuilderX 配套的 DCloud Vue。不能仅依据 package.json 的版本使用更高版本专属 API。

## 🐶 新手必读

* 演示地址：<https://doc.iocoder.cn/mall-preview/>
* 启动文档：<https://doc.iocoder.cn/quick-start/>
* 视频教程：<https://doc.iocoder.cn/video/>

## 🐯 商城简介

**AgenticCPS商城**，基于 [AgenticCPS开发平台](https://github.com/YunaiV/ruoyi-vue-pro) 构建，以开发者为中心，打造中国第一流的 Java 开源商城系统，全部开源，个人与企业可 100% 免费使用。

> 有任何问题，或者想要的功能，可以在 Issues 中提给艿艿。
>
> 😜 给项目点点 Star 吧，这对我们真的很重要！

![功能图](/.image/common/mall-feature.png)

* 基于 uni-app + Vue3 开发，支持微信小程序、微信公众号、H5 移动端，未来会支持支付宝小程序、抖音小程序等
* 支持 SaaS 多租户，可满足商品、订单、支付、会员、优惠券、秒杀、拼团、砍价、分销、积分等多种经营需求

## 🔥 后端架构

支持 Spring Boot、Spring Cloud 两种架构：

① Spring Boot 单体架构：<https://doc.iocoder.cn>

![架构图](/.image/common/ruoyi-vue-pro-architecture.png)

② Spring Cloud 微服务架构：<https://cloud.iocoder.cn>

![架构图](/.image/common/yudao-cloud-architecture.png)

## 🐱 移动端预览

![移动端预览](/.image/common/mall-preview.png)

## 🐶 管理端预览

![店铺装修](/.image/mall/店铺装修.png)

![会员详情](/.image/mall/会员详情.png)

![商品详情](/.image/mall/商品详情.png)

![订单详情](/.image/mall/订单详情.png)

![营销中心](/.image/mall/营销中心.png)

