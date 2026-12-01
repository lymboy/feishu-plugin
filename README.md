# 飞书项目插件学习资料与示例工程

这是一个面向飞书项目新手的学习资料和Java Spring Boot/React示例。它讨论的是**飞书项目（Lark Project）插件**，不是飞书App机器人或小程序开发。

第一次阅读建议按这个顺序：

1. [学习资料导航](docs/README.md)
2. [入门指南](docs/入门指南.md)：先理解空间、工作项、字段、流程、视图和插件构成。
3. [日常操作练习册](docs/飞书项目日常操作练习册.md)：在测试空间练习需求、缺陷、迭代与视图。
4. [插件创建与发布实操手册](docs/插件创建与发布实操手册.md)：按开放平台和Lark Project CLI完成创建、调试、上传与发布。
5. [Java服务端插件开发手册](docs/Java服务端插件开发手册.md)：理解Java SDK认证、OpenAPI、权限和部署。
6. [业务场景方案册](docs/业务场景方案册.md)：评审贡献度、工时和审批的业务规则。

## 示例工程从哪里开始

**如果你是第一次运行，只想确认服务能启动：**阅读[示例项目README第2部分](examples/feishu-project-plugin/README.md#2-本地启动后端先验证不依赖租户的一段)。不需要飞书项目凭证。

**如果你要把代码接入测试空间：**从[示例项目端到端README](examples/feishu-project-plugin/README.md)开始，先在开放平台创建测试插件和构成，再初始化CLI工程。

- [Spring Boot服务端代码](examples/feishu-project-plugin/src/main/java/com/example/feishuproject/FeishuProjectPluginApplication.java)
- [React客户端构成说明](examples/feishu-project-plugin/plugin-client/README.md)

## 示例能做什么

- Spring Boot服务可独立启动，`GET /api/health`提供健康检查。
- 后端使用官方飞书项目Java SDK实现用户授权码兑换，以及更新工作项描述字段的真实OpenAPI调用。
- React构成示例展示JSSDK取上下文、登录和贡献度预览。
- 工时和审批接口目前只做参数预览，不连接数据库，不写入飞书项目。

## 运行条件和限制

本地后端需要JDK 17+、Maven 3.8+和依赖仓库网络。真实登录与工作项写入需要你所在企业的Plugin ID、Plugin Secret、测试空间、平台接口权限和有效测试事项。插件页面加载还需要在开放平台创建插件/构成，并使用后台生成的Lark Project CLI命令初始化客户端工程。

构建和本地健康检查通过，不代表真实租户授权或插件发布已完成。请只在测试空间联调写接口，生产使用前补齐对象级权限检查、持久化、审计和共享会话存储。
