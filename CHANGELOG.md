# Changelog

本文件记录 FIST Kit v3 的用户可见变更。

格式基于 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/)，并遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

## [3.16.0] - 2026-12-29

### Changed

- `BaseRepository` 仅对自身声明的写方法开启事务。查询和 Wrapper 构造不再创建事务，查询仍可参与外层事务。升级时请为需要原子性的自定义写方法显式声明事务，需要一致快照的分页查询由调用方控制事务和隔离级别。
- 升级 MyBatis-Plus 至 `3.5.19`、Springdoc OpenAPI 至 `2.10.2`、OAuth2 OIDC SDK 至 `11.39.1`。

## [3.15.5] - 2026-12-15

### Added

- 新增 `AuthRequestSnapshot`，在认证事件发布时于请求线程快照客户端地址、请求行、请求头、参数、Cookie 等只读请求元数据，供异步事件监听器安全读取。

### Changed

- 制品默认发布通道调整为 Cloudsmith（`power4j/fist3-release`），Maven Central 与 GitHub Pages 静态仓（`power4j.github.io/maven-public`）作为手动触发的辅助与应急通道；下游仓库接入配置详见 `docs/public/develop/downstream-setup.md`。
- 升级 Guava（`33.8.0-jre`）、MyBatis-Plus（`3.5.18.1`）、MyBatis Spring（`3.0.6`）、Bucket4j（`8.23.0`）、Springdoc OpenAPI（`2.10.1`）、Swagger Core（`2.2.56`）、Bouncy Castle（`1.87`）、OAuth2 OIDC SDK（`11.39`）与 OkHttp（`4.12.1`）等依赖版本。

### Deprecated

- `AbstractAuthEvent.getRequest()` 标记为废弃，异步监听器应改用 `getRequestSnapshot()`；原始 `HttpServletRequest` 仅保留给请求线程内的同步监听器兼容使用。

## [3.15.4] - 2026-10-16

### Added

- `fist-jasypt-spring-boot-starter` 新增可选的 `fist.jasypt.master-key-source` 和 `master-key-value`，支持直接从配置提供主密钥，便于不同平台的实例共用配置；未指定来源时保留原有文件和环境属性加载逻辑。

### Changed

- `example-jasypt-basic` 默认使用 `raw` 主密钥，提供配套演示密文和密钥文件，可通过切换配置注释体验文件方式。
- 升级 Guava 至 `33.7.2-jre`，Spring Boot Admin 至 `3.5.11`。

## [3.15.2] - 2026-09-23

### Changed

- 升级 Apache Commons Collections、Guava、Bouncy Castle、Swagger Core、Springdoc OpenAPI 和 Bucket4j 依赖版本。

## [3.15.1] - 2026-08-19

### Fixed

- 修正 `fist-boot-crud-mybatis` 移动非叶节点时闭包关系未覆盖整棵子树的问题，并拒绝将节点移动到自身子树或不存在的父节点下。

## [3.15.0] - 2026-07-06

### Added

- 新增 `fist-jasypt-cli hmac-key-fingerprint` 命令，用于按应用完整性运维页面一致算法计算 HMAC 业务密钥指纹。
- 新增 `fist-trace-context` 和 `fist-trace-context-spring-boot-starter`，提供追踪上下文核心 API、默认 `correlation-id` / `system-code` item、Servlet 入口、RestClient 透传、异步恢复和 `@TraceSpan` 支持。
- 新增 `examples/fist-trace-context`，包含默认能力示例和自定义 item 示例。

### Changed

- `fist-boot-web-app` 不再默认注册旧 `HeaderMdcFilter`。原入口请求 ID 与 MDC 能力迁移到 `fist-trace-context-spring-boot-starter`，需要该能力的应用应引入 starter 并启用 `fist.trace-context.enabled=true`。
- `fist-support-web` 默认异常事件不再消费默认 `TraceInfoResolver`，改为从当前 `TraceContext` 构造 `TraceInfo`。
- `fist-cloud-rpc-feign` 使用 `TraceRelayHandler` 取代内部 `HeaderRelayHandler`。启用 `TraceContextRuntime` 后，Feign 通过现有 `RelayInterceptor` handler 链透传 trace header，认证 header 仍由 `UserRelayHandler` 处理。
- `fist-cloud-gateway` 的 `RequestIdGlobalFilter`、`MdcContextLifter` 和 `GlobalErrorAttributes` 改为使用统一 Reactor Context 快照协议；未启用 `TraceContextRuntime` 时保留旧 requestId 字符串回退。

### Removed

- 移除多个 Spring Boot starter 中冗余的 `spring.factories` 自动配置条目。Spring Boot 3 自动配置由 `AutoConfiguration.imports` 提供，对 Spring Boot 3 应用无功能影响。

### Deprecated

- `HeaderMdcFilter` 和 `TraceInfoResolver` 已标记为 deprecated，后续应迁移到 `fist-trace-context` 相关 API。

### Fixed

- 修正 `fist-trace-context-spring-boot-starter` 缺少 Spring Boot 3 `AutoConfiguration.imports` 导致无法被自动配置发现的问题。

## [3.14.0] - 2026-06-09

### Added

- 新增 `fist-jasypt` 国密配置加密模块组，包含 `fist-jasypt-core`、`fist-jasypt-spring-boot-starter` 和不发布 Maven 的 `fist-jasypt-cli`。
- 新增 `GMENC(...)` 配置密文 envelope，使用 SM3 派生、SM4-CBC/PKCS7 加密和 HMAC-SM3 完整性校验。
- 新增 Spring Boot starter，支持通过 `fist.jasypt` 启用自定义 `jasyptStringEncryptor`，并将默认密文边界映射到 Jasypt 属性。
- 新增 CLI 命令，用于生成随机密钥、加密、解密和查看主密钥指纹。
- 新增 CLI `help`、`--help`、`-h` 帮助入口。
- 新增 `example-jasypt-basic` 示例，演示主密钥文件和 `GMENC(...)` 配置读取。

### Fixed

- 修正 `fist.jasypt.cipher-prefix` 和 `fist.jasypt.cipher-suffix` 仅影响 Jasypt 属性、不影响实际加密器输出的问题。当前 core、Spring Boot starter 和 CLI 均支持相同的可配置密文边界。

## [3.13.1] - 2026-05-09

### Changed

- 将 `tile-crypto` 升级到 `1.8.2`，并调整 `fist-support-security` 的 Bouncy Castle Provider 传递依赖排除项。

## [3.13.0] - 2026-05-09

### Added

- 新增 `fist-sde` 首阶段模块，提供安全 envelope 编解码、签名输入规范化、基础加密签名扩展、Spring MVC Request Body 解密验签、Response Body 加密签名，以及 Spring Boot 3 自动配置入口。
- 新增 `fist-sde` secure envelope 跨语言协议规范文档，说明字段语义、payload 编码、签名输入、请求/响应示例和排查建议。
- 新增 `fist-sde` 首阶段 artifact 的 BOM 版本管理条目。
- 新增 `fist-sde-extra` 国密 SM4-GCM 加解密和 HMAC-SM3 签名实现。
- 新增 `fist-sde` 模块接入说明，覆盖服务端启用、默认算法、国密 Provider、必需 Bean、异常转换和首阶段边界。
- 新增 `fist-sde-extra` SM3 摘要适配实现。

### Changed

- 将 Bouncy Castle Provider 依赖从 `bcprov-jdk15to18` 切换为 `bcprov-jdk18on`，并排除 `tile-crypto` 传递带入的旧 Provider artifact。

### Fixed

- 修正 `fist-sde-web` 入站请求未校验 envelope 协议格式版本的问题，当前实现只接受 `version` 为 `1` 的请求。
- 修正 `fist-sde-extra` 测试级内存重放校验器，使其优先使用当前交换上下文的时间窗口。

### Removed

- 移除 `fist-sde-extra` 中不可用的 SM4 占位实现，保留可用的 `Sm4GcmCryptoHandler`。
