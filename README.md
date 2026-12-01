# 飞书项目插件学习资料与示例工程

这是飞书项目（Lark Project）的插件学习资料和Java Spring Boot/React示例。它不介绍飞书App机器人或小程序。

## 第一次使用

1. 打开[关键术语与第一次操作](docs/00-关键术语与第一次操作.md)，先认识插件、构成、ResourceId和工作项。
2. 按[示例项目操作手册](examples/feishu-project-plugin/README.md)运行后端并创建测试插件。
3. 跟着[第一次插件联调逐步演练](docs/第一次插件联调逐步演练.md)，验证前端加载、JSSDK登录、预览接口和测试写入。
4. 查[服务器、域名、CORS和事件回调说明](docs/服务器域名与事件回调配置.md)，判断你的功能是否需要后端和事件回调。
5. 再按[文档目录](docs/README.md)学习工作项管理、客户端、Java SDK和业务场景。

## 仓库里有这些内容

- `docs/00-关键术语与第一次操作.md`：从词汇解释到在测试空间看到一个构成。
- `docs/第一次插件联调逐步演练.md`：按检查点完成本地前后端联调及测试事项更新。
- `docs/服务器域名与事件回调配置.md`：区分后端API域名、CORS和平台事件回调。
- `docs/入门指南.md`、`docs/飞书项目日常操作练习册.md`：产品与团队操作。
- `docs/插件创建与发布实操手册.md`、`docs/Java服务端插件开发手册.md`：CLI、SDK、测试、发布和服务端设计。
- `docs/业务场景方案册.md`：贡献度、工时、审批方案。
- `examples/feishu-project-plugin/README.md`：与当前示例代码逐项对应的启动和联调手册。
- `examples/feishu-project-plugin/plugin-client/README.md`：React构成源码接入CLI工程的操作说明。

## 当前示例能做什么

- Spring Boot后端可在本地启动，提供`GET /api/health`。
- 使用飞书项目官方Java SDK实现JSSDK授权码兑换用户插件凭证。
- 使用SDK更新测试工作项的描述字段。
- React构成展示贡献度预览UI并调用后端预览接口。
- 工时和审批接口目前只回显预览数据，不保存数据、不创建真实审批。

## 开始联调前需要准备

真实登录和OpenAPI写入需要你所在租户的Plugin ID、Plugin Secret、测试空间、对应接口权限和有效测试事项。React构成需先在开放平台创建插件与构成，再用平台生成的Lark Project CLI命令初始化完整客户端工程。

只有插件需要平台主动推送事件时，才要开发事件回调端点。当前示例没有实现事件回调。构建成功和本地健康检查通过，不代表真实租户授权、插件发布或事件配置已完成。
