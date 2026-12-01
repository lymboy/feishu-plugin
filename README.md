# 飞书项目插件学习资料与示例工程

这是飞书项目（Lark Project）的插件学习资料和Java Spring Boot/React示例。它不介绍飞书App机器人或小程序。

## 先把工时、审批和贡献度跑起来

只需要 JDK 17+、Maven 3.8+ 和浏览器。在仓库根目录执行：

```bash
cd examples/feishu-project-plugin
mvn -DskipTests package
java -jar target/feishu-project-plugin-0.1.0.jar --spring.profiles.active=team-lab
```

打开 `http://127.0.0.1:8080/lab`，以填报人登记 90 分钟并提交，再切换审核人批准。干净数据库中会得到 **1 条、90 分钟、1.15 分**。数据库文件在 `data/team-lab.mv.db`。详见[从需求到上线的完整练习](docs/从需求到上线的完整练习.md)。

## 先试两个交互前端页面

在仓库根目录执行以下命令，打开 `http://127.0.0.1:5173/`。

```bash
cd examples/feishu-project-plugin/plugin-client
npm ci
npm run dev
```

可独立体验[需求验收清单](docs/frontend/验收清单设计.md)和[排期工时估算器](docs/frontend/工时估算器设计.md)。两者均有独立的飞书项目网页构成入口。[前端接入和发版](docs/frontend/README.md)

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
- 团队面板支持落库、提交、批准、驳回和汇总。可用 `team-lab` 在本机练习，或按[租户试点与发布验收](docs/租户试点与发布验收.md)接入飞书项目详情页。工时和审核历史保存在样例自己的数据库。
- 学习 SDK 可继续用原有预览接口及受控写描述练习。构成、自动化、连接器、回调、权限和交付路径见[开发能力地图](docs/飞书项目插件开发能力地图.md)。

## 开始联调前需要准备

真实登录和OpenAPI写入需要你所在租户的Plugin ID、Plugin Secret、测试空间、对应接口权限和有效测试事项。React构成需先在开放平台创建插件与构成，再用平台生成的Lark Project CLI命令初始化完整客户端工程。

只有插件需要平台主动推送事件时，才要开发事件回调端点。当前示例没有实现事件回调。构建成功和本地健康检查通过，不代表真实租户授权、插件发布或事件配置已完成。
