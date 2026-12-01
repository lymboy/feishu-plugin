# 示例项目操作手册：先跑服务，再接入飞书项目

这份手册只围绕仓库里的代码讲操作。按顺序做，不要先跳去发布。第一次建议只完成“后端启动”和“页面显示”；真实写入会修改工作项，必须留到测试空间验证。

## 零凭证运行工时、审批和贡献度

在仓库根目录运行：

```bash
cd examples/feishu-project-plugin
mvn -DskipTests package
java -jar target/feishu-project-plugin-0.1.0.jar --spring.profiles.active=team-lab
```

打开 `http://127.0.0.1:8080/lab`。填报人登记、提交 90 分钟后，切换审核人批准，在空库里应看到 90 分钟和 1.15 分。再驳回另一条，核对结果没有增加。用相同目录和配置重启后还能读到原记录。完整点击步骤见[从需求到上线的完整练习](../../docs/从需求到上线的完整练习.md)。

| 使用方式 | 启动配置 | 操作入口 | 数据存储 |
|---|---|---|---|
| 本机学习业务和代码 | `team-lab` | `127.0.0.1:8080/lab` | H2 文件数据库 `data/team-lab.mv.db` |
| 租户单事项试点 | `team-pilot` | 飞书项目详情构成 | H2 文件数据库，使用部署目录持久卷 |
| 学习 SDK 登录、预览与受控写描述 | 默认启动 | 飞书项目预览构成和接口 | 会话在内存，描述由飞书项目保存 |

本机页面和试点构成共用 `team-board.js`。真实租户的变量、代码复制命令和验收见[租户试点手册](../../docs/租户试点与发布验收.md)。下面 A–H 继续讲 SDK 登录和预览构成。

| 复用目标 | 从哪个文件开始 |
|---|---|
| 对接自己的前端并了解请求字段 | [TeamController.java](src/main/java/com/example/feishuproject/team/TeamController.java) |
| 改审批状态、时间、重复提交或计算公式 | [TeamWorkflow.java](src/main/java/com/example/feishuproject/team/TeamWorkflow.java) |
| 扩展试点角色和事项范围 | [TeamAccess.java](src/main/java/com/example/feishuproject/team/TeamAccess.java) |
| 搬迁数据库或加审计字段 | [team-schema.sql](src/main/resources/team-schema.sql) |
| 改录入与审核界面 | [team-board.js](src/main/resources/team-lab/team-board.js) |
| 了解飞书详情页如何加载共享界面 | [TeamPanel/index.ts](plugin-client/src/TeamPanel/index.ts) |

## 你最终会得到什么

本示例由三个部分组成：

| 部分 | 本仓库位置 | 做什么 | 运行位置 |
|---|---|---|---|
| Java服务端 | `src/main/java` | 登录兑换、验证会话、调用OpenAPI、返回预览结果 | 本机或你部署的服务器 |
| React构成源码 | `plugin-client/src` | 显示贡献度预览面板、读取工作项上下文、请求Java服务 | 飞书项目插件页面 |
| 飞书项目平台配置 | 不在仓库中 | 创建插件、权限、构成、ResourceId、发布版本、空间布局 | 飞书项目开放平台/空间设置 |

本项目目前能真实调用飞书项目SDK的部分是：

1. 接收客户端auth code，兑换当前用户的UserPluginToken。
2. 用该用户身份调用OpenAPI更新工作项描述。

原有 `/preview` 接口用于学习参数与认证。持久化业务走 `/api/team`。租户构成需由 Lark Project CLI 生成完整工程后再接入，独立运行界面请使用上面的 `/lab`。

### 名词先对齐

- **插件**：开放平台管理和发布的扩展。
- **构成**：插件在某个位置出现的功能，例如工作项详情里的表单页控件。
- **ResourceId**：平台将构成和客户端入口对应起来的资源标识。后台与`plugin.config.json`必须一致。
- **空间**：管理工作项、成员、权限和布局的范围。首次联调使用测试空间。
- **Plugin ID/Secret**：插件服务端身份。Secret不能放浏览器。
- **auth code/UserPluginToken**：auth code由页面JSSDK获取；服务端把它兑换成用户级平台凭证。
- **后端域名**：React页面请求Spring Boot API的地址。
- **事件回调地址**：只有订阅拦截/监听事件时，飞书项目服务器主动调用你的接口才需要。它不是普通后端API地址的别名。

需要按页面逐步创建插件、构成和ResourceId时，先读[关键术语与第一次操作](../../docs/00-关键术语与第一次操作.md)。

## A. 只启动Java服务：不需要飞书凭证

### A1. 确认环境

需要JDK 17+和Maven 3.8+：

```bash
java -version
mvn -version
```

Java显示17或更高、Maven显示版本号后继续。如果命令找不到，先安装JDK/Maven并重新打开终端。

### A2. 构建并运行

在仓库根目录执行：

```bash
cd examples/feishu-project-plugin
mvn -DskipTests package
java -jar target/feishu-project-plugin-0.1.0.jar
```

第一次构建会从Maven仓库下载依赖，需要网络。看到`BUILD SUCCESS`后，Java进程会监听本机8080端口；终端保持运行。

另开一个终端验证：

```bash
curl http://127.0.0.1:8080/api/health
```

预期响应：

```json
{"service":"feishu-project-plugin","status":"ok"}
```

看到这段JSON表示Spring Boot启动成功。它**不表示**插件登录、OpenAPI权限、React构成或平台发布已经成功。结束服务在运行窗口按`Ctrl+C`。

### A3. 本地调试的两个进程

| 进程 | 启动命令 | 提供什么 |
|---|---|---|
| Java后端 | `mvn spring-boot:run`或`java -jar ...` | `/api/**` HTTP接口，默认8080端口 |
| 插件客户端 | 在CLI生成工程根目录运行`lpm start` | React构成的本地调试资源 |

只运行`lpm start`，Java API可能没启动；只运行Java，飞书项目页面也不会自动出现React构成。联调时两个进程都要运行。

## B. 先创建平台插件和UI构成

在继续接前端前，先从[关键术语与第一次操作](../../docs/00-关键术语与第一次操作.md)完成平台操作：

1. 在飞书项目工作台进入“开放平台”，新建测试插件。
2. 记录Plugin ID；安全保存Plugin Secret。
3. 将测试空间加入权限数据范围。只申请当前功能要用的接口权限。
4. 在“插件功能”里添加“表单页控件”构成，选择工作项类型和网页端。
5. 记录ResourceId。
6. 在测试空间进入“空间配置”→“工作项配置”→选工作项类型→“页面布局”，把构成拖入详情页并保存。
7. 后续打开该类型的测试工作项详情，应能看到构成入口。

### 平台里每个配置项怎么填

| 配置项 | 这次示例怎么填 | 填错后会怎样 |
|---|---|---|
| 名称 | `贡献度预览` | 用户不清楚该构成作用 |
| 描述 | 写清“输入演示数据，计算未保存的预览分数” | 用户可能误以为是真实绩效结果 |
| 工作项类型 | 先选一个测试类型，例如需求 | 当前页面类型不匹配时构成不显示 |
| 适用端 | 网页端 | 移动端不会自动复用网页代码 |
| ResourceId | 用平台配置值，例如`contribution_preview_web` | 与CLI配置不一致时资源无法加载 |
| 数据范围 | 测试空间 | 未授权空间调用OpenAPI会失败 |

如果后台不允许自定义ResourceId，以后台生成的值为准。务必从页面复制，不要自行猜。

## C. 将React代码放入CLI生成工程

### C1. 区分本机预览和飞书构成工程

`plugin-client` 支持 `npm ci` 后用 `npm run dev` 打开两个纯前端练习。要访问下面的贡献度预览构成和带持久化的团队面板，仍需用开放平台初始化绑定实际 Plugin ID 和 ResourceId 的工程。[前端练习和构成接入](../../docs/frontend/README.md)

- 不要在本`plugin-client`目录执行`lpm start`。
- 不要把`plugin.config.example.json`当成可以直接发布的配置。
- 先在开放平台构成页复制该插件专属的初始化命令。

### C2. 创建CLI工程并接入源码

1. 安装Node.js，并按飞书项目官方“环境准备”页安装CLI：

   ```bash
   npm i -g @lark-project/cli
   lpm --version
   ```

2. 在开放平台的构成页面复制“初始化客户端工程”命令。
3. 在一个新的空目录粘贴运行命令，按提示输入项目名。
4. 进入CLI生成的目录，运行该模板要求的依赖安装命令。
5. 将本仓库的`plugin-client/src/api.ts`复制到生成工程的`src/api.ts`。
6. 将本仓库的`plugin-client/src/ContributionPanel/index.tsx`复制到生成工程的`src/ContributionPanel/index.tsx`。
7. 打开CLI生成的`plugin.config.json`，检查`resources`中：
   - `id`与平台构成页的ResourceId完全相同；
   - `entry`指向`./src/ContributionPanel/index.tsx`；
   - 插件ID/域名配置来自平台生成内容。
8. 修改生成工程中的`src/api.ts`，把`BACKEND_ORIGIN`从占位值换成你的HTTPS服务域名。
9. 在开放平台打开插件详情，开启“本地调试”。
10. 回到CLI生成工程根目录运行`lpm start`。
11. 终端显示编译成功后，去测试空间打开已配置布局的工作项详情。

CLI初始化命令与版本会变化，所以本手册不提供一条硬编码命令。平台针对当前插件复制出来的命令才会绑定正确资源。

### C3. 页面应该长什么样

加载成功时，详情页出现“贡献度预览”标题、当前工作项编号、三个数字输入框和“计算预览”按钮。点击按钮后，首次会先请求登录接口，再请求分数预览；结果文字明确标注“尚未保存”。

若只看到空白：先看CLI终端编译错误，再看浏览器Console/Network，最后核对ResourceId、entry、工作项类型、适用端和页面布局。不要先去改Java代码，因为静态构成没加载时请求还没有到Java服务。

## D. 什么时候要配置服务器和域名

| 需求 | 是否要Spring Boot | 是否要后端域名 | 是否要事件回调 |
|---|---|---|---|
| 静态说明和纯前端交互 | 否 | 否 | 否 |
| 读取JSSDK能直接提供的页面上下文 | 不一定 | 否 | 否 |
| 使用Java SDK/OpenAPI | 是 | 是，前端需要访问服务端 | 否 |
| 保存工时/审批或外部系统密钥 | 是 | 是 | 否，除非订阅事件 |
| 用户创建/修改事项时让平台主动通知你 | 是 | 是 | 是 |
| 在用户操作提交前同步判断是否拦截 | 是 | 是 | 是，且回调延迟要求严格 |

本项目的登录和业务API由浏览器主动请求Spring Boot，所以需要后端域名；它当前**没有**实现拦截事件回调。普通OpenAPI请求不需要回调地址。域名和事件的配置步骤见[服务器、域名、CORS和事件回调](../../docs/服务器域名与事件回调配置.md)。

### D1. 设置本机后端配置

本机Java服务默认监听8080。Linux/macOS示例：

```bash
cd examples/feishu-project-plugin
export FEISHU_PROJECT_PLUGIN_ID='测试插件的Plugin ID'
export FEISHU_PROJECT_PLUGIN_SECRET='测试插件的Plugin Secret'
export FEISHU_PROJECT_ALLOWED_ORIGINS='https://project.feishu.cn'
mvn spring-boot:run
```

Windows PowerShell示例：

```powershell
$env:FEISHU_PROJECT_PLUGIN_ID = '测试插件的Plugin ID'
$env:FEISHU_PROJECT_PLUGIN_SECRET = '测试插件的Plugin Secret'
$env:FEISHU_PROJECT_ALLOWED_ORIGINS = 'https://project.feishu.cn'
mvn spring-boot:run
```

以上Origin只是示例。以浏览器实际请求头`Origin`为准。若有多个来源，用逗号分隔。Plugin Secret只进后端进程环境，不要放React项目。

### D2. 域名什么时候从localhost换成HTTPS

本地健康检查可以用`http://127.0.0.1:8080`。飞书项目里的浏览器插件要能访问后端：本机开发需按平台/浏览器当前网络访问规则授权；共享测试和生产应部署到公网或企业网络可达的HTTPS域名，配置DNS、TLS证书、网关443到应用8080转发，并设置CORS Origin。

正式域名部署后，把客户端的：

```ts
const BACKEND_ORIGIN = 'https://YOUR_PLUGIN_BACKEND_HOST';
```

改为真实Origin，例如`https://plugin-api.example.com`。不要在后端Origin末尾加`/api`。

## E. 接口怎么调用

### E1. 登录

客户端通过JSSDK取得auth code，并发送：

```http
POST /api/auth/login
Content-Type: application/json
```

```json
{"code":"JSSDK返回的短时授权码"}
```

成功响应包括本服务生成的opaque token。浏览器后续业务请求带：

```http
DEMO-PLUGIN-TOKEN: <登录响应中的token>
```

真正的UserPluginToken留在Spring服务端内存里。服务重启会清空会话；此实现仅供单实例测试。

### E2. 更新工作项描述（会真实写入平台）

仅在测试空间使用。服务端默认拒绝写入。先从专用事项取得真实三元组，将 `FEISHU_PROJECT_TEST_WRITE_PROJECT`、`FEISHU_PROJECT_TEST_WRITE_TYPE`、`FEISHU_PROJECT_TEST_WRITE_ITEM_ID` 设置为对应值，再重启后端。请求：

```http
POST /api/work-items/description
DEMO-PLUGIN-TOKEN: <opaque token>
Content-Type: application/json
```

```json
{
  "projectKey": "测试空间key",
  "workItemTypeKey": "测试工作项类型key",
  "workItemId": 123456,
  "value": "用于验证SDK更新的测试文字"
}
```

成功返回`{"status":"updated"}`后，到飞书项目重新打开该测试事项，确认描述字段确实变化。字段key示例是`description`，真实空间要先确认字段key、字段是否可写、插件权限和用户权限。此入口由配置锁定一条测试事项，并以当前平台用户的凭证调用。扩展到更多事项前需补实时对象权限和对象归属校验。

### E3. 贡献度预览（不读数据、不保存）

```http
POST /api/contributions/preview
DEMO-PLUGIN-TOKEN: <opaque token>
Content-Type: application/json
```

```json
{"completedItems":4,"acceptedHours":18,"qualityScore":5}
```

公式写在`PluginController`：`完成事项数×1.0 + 已验收工时×0.1 + 质量分×0.2`。这些数字来自请求体，公式只是演示如何把计算放后端，不应作为真实绩效规则。

### E4. 工时和审批预览

`POST /api/worklogs/preview`仅校验并回显工时参数；`POST /api/approvals/preview`仅回显动作和审批人。这两个预览接口只用于说明请求模型。真实持久化、审批和统计使用 `/api/team`，不会创建飞书原生审批或工时记录。

## F. 找到代码后应该改哪里

| 想修改什么 | 文件 | 修改后怎么验证 |
|---|---|---|
| 插件页面标题、输入框和按钮 | `plugin-client/src/ContributionPanel/index.tsx` | `lpm start`后在测试事项打开构成 |
| 后端域名、登录头、401重试 | `plugin-client/src/api.ts` | 浏览器Network观察login和业务请求 |
| Plugin ID/Secret读取、SDK版本行为 | `src/main/java/.../service/FeishuProjectApi.java` | Maven构建；有租户时在测试空间联调 |
| 认证失败/放行哪些路由 | `src/main/java/.../auth/PluginAuthInterceptor.java` | 调接口检查401和有效会话 |
| CORS来源、请求头和跨域路径 | `src/main/java/.../config/WebConfig.java` | 浏览器观察OPTIONS预检及业务请求 |
| 更新描述HTTP路径/参数 | `controller/WorkItemController.java`和`dto/UpdateDescriptionRequest.java` | 用测试事项做真实写入并回读 |
| 预览公式 | `controller/PluginController.java` | 使用登录后请求检查响应；不要当真实指标 |
| 服务端端口和环境变量 | `src/main/resources/application.yml` | 重启服务并访问health |

## G. 出错时按这一张表处理

| 现象 | 先检查 | 再检查 | 正常信号 |
|---|---|---|---|
| `lpm`命令不存在 | 是否安装Node/npm | `lpm --version`和PATH | 输出CLI版本 |
| CLI编译失败 | 终端第一条错误 | Node与模板依赖 | 显示编译成功 |
| 详情页没有构成 | 插件是否启用/安装 | 布局、类型、端、ResourceId | 页面出现面板 |
| JSSDK undefined | 是否在宿主内运行 | CLI入口是否正确 | `getContext()`返回上下文 |
| 登录失败 | auth code请求是否成功 | Plugin ID/Secret及认证权限 | `/api/auth/login`返回token |
| 业务接口401 | 请求是否带`DEMO-PLUGIN-TOKEN` | 服务端是否重启/多实例 | 拦截器取得有效UserPluginToken |
| 浏览器报CORS | OPTIONS Origin/请求头 | Spring白名单及网关响应头 | 预检通过后业务请求发出 |
| OpenAPI无权限 | 插件授权空间和接口权限 | 用户自身权限、type/item key | SDK业务响应成功且有requestId |
| 返回成功但页面未变 | 回读测试事项 | 字段key和页面缓存 | 平台详情值与请求一致 |

## H. 当前能力边界

- 有真实SDK调用：auth code兑换UserPluginToken、更新描述字段。
- 有本地可运行接口：health、贡献度预览、工时预览、审批预览。
- 团队流程使用真实 H2 文件数据库。原有预览请求是独立的教学入口。
- 没有事件回调：不能订阅或拦截工作项事件。
- 会话存内存：服务重启失效；多副本部署会出现随机401。
- 工作项描述写入只允许指定测试事项。团队流程按固定事项和人员名单授权，多空间使用前需要扩展。
- CLI工程需由开放平台初始化：当前仓库只提供构成源码，不直接包含某个租户的Plugin ID和ResourceId。

## 官方文档

- [关键术语与第一次操作](../../docs/00-关键术语与第一次操作.md)
- [服务器、域名、CORS和事件回调](../../docs/服务器域名与事件回调配置.md)
- [飞书项目开发并发布第一个插件](https://project.feishu.cn/b/helpcenter/1p8d7djs/nh4exbsn)
