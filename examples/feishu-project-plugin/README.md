# 飞书项目插件示例：从本机启动到测试空间联调

这份 README 是给第一次接触飞书项目插件的人看的。请按顺序操作，不要先跳到“发布”。这里的代码包含一个 Spring Boot 服务端和一个 React 构成示例，但**它还不是一个已经能直接导入、安装并发布的完整插件压缩包**：每个插件的 Plugin ID、构成 ResourceId 和客户端工程配置都由飞书项目开放平台生成，必须先在你的测试租户中创建，再由 Lark Project CLI 初始化客户端工程。

先看你希望做到哪一步：

| 你要做的事 | 从哪里开始 | 能否只靠本地代码完成 |
|---|---|---|
| 只确认 Java 服务能启动 | 第1部分和第2部分 | 可以，不需要飞书凭证 |
| 看懂贡献度、工时、审批请求长什么样 | 第3部分 | 可读接口代码；接口需要登录会话 |
| 真正更新测试空间里的工作项描述 | 第4部分 | 需要租户凭证、授权和测试事项 |
| 在飞书项目页面显示 React 构成 | 第5部分 | 需要开放平台插件、构成和 CLI 初始化工程 |
| 上传并发布插件 | 第6部分 | 需要平台后台操作、发布权限和管理员安装 |

推荐新手第一次只做“后端启动 + 健康检查”。确认本机环境没有问题后，再建测试插件和测试空间。这样出错时能分辨是 Java 工程问题、CLI 客户端问题，还是租户权限问题。

## 1. 先弄清目录里有什么

```text
examples/feishu-project-plugin/
├── README.md                         # 当前这份端到端说明
├── pom.xml                           # Maven依赖，包含Spring Boot和飞书项目Java SDK
├── src/main/java/...                 # Spring Boot后端代码
│   ├── FeishuProjectPluginApplication.java
│   ├── auth/                         # 登录会话缓存和请求认证拦截器
│   ├── config/                       # 环境配置、CORS和路由拦截器
│   ├── controller/                   # HTTP接口入口
│   ├── dto/                          # 请求数据结构与参数校验
│   └── service/FeishuProjectApi.java # 官方Java SDK调用
├── src/main/resources/application.yml # 通过环境变量读取配置
└── plugin-client/                    # 放入Lark Project CLI工程的React构成示例
    ├── README.md                     # 客户端文件如何接入CLI工程
    ├── package.json                  # 官方模板依赖参考
    ├── plugin.config.example.json    # 配置格式示意，不可直接当成真实插件配置
    └── src/
        ├── api.ts                    # 登录并携带本服务端会话token
        └── ContributionPanel/        # 贡献度预览构成
```

### 1.1 后端、前端和平台配置分别是什么

**后端**是这里的 Maven/Spring Boot 工程，运行在 Java 进程中。它可以保管 Plugin Secret、使用 Java SDK 调用 OpenAPI，也可以在未来增加数据库和业务规则。

**前端构成**是 `plugin-client` 目录里的 React 示例。它运行在飞书项目打开的页面里，通过 JSSDK 读取当前工作项上下文，再请求你的后端。它不能保管 Plugin Secret。

**平台配置**保存在飞书项目开放平台，不在本仓库中。平台会生成 Plugin ID、构成 ResourceId、权限范围以及 CLI 客户端工程所需的配置。示例配置文件里的 `REPLACE_...` 都是提示文字，复制后不会自动变成可用凭证。

因此，完整插件是三部分一起工作：飞书项目平台配置、客户端构成、服务端应用。只运行 Spring Boot 不会在飞书项目页面里自动出现插件；只构建 React 页面也不会获得 OpenAPI 权限。

## 2. 本地启动后端：先验证不依赖租户的一段

### 2.1 安装条件

- JDK 17或更高版本。当前 `pom.xml` 明确以Java 17编译。
- Maven 3.8或更高版本。
- 能连接 Maven Central 和飞书项目 Java SDK 制品仓库。

在终端运行：

```bash
java -version
mvn -version
```

输出中的 Java 主版本应为17或更高，Maven 能显示版本号。若命令不存在，先安装对应工具并重新打开终端。

### 2.2 构建并运行

在仓库根目录执行：

```bash
cd examples/feishu-project-plugin
mvn -DskipTests package
java -jar target/feishu-project-plugin-0.1.0.jar
```

第一次 Maven 构建会下载 Spring Boot 与飞书项目 SDK 依赖，需要网络访问 Maven 仓库。成功时应看到类似 `BUILD SUCCESS`，随后日志出现 Tomcat 在8080端口启动。此时服务正在前台运行，保持这个终端不要关闭。

另开一个终端检查健康接口：

```bash
curl http://127.0.0.1:8080/api/health
```

预期返回：

```json
{"service":"feishu-project-plugin","status":"ok"}
```

这一步只证明 Spring Boot 进程能启动并响应 HTTP 请求。它没有登录飞书项目，也没有读取或写入任何工作项。终止服务可在运行窗口按 `Ctrl+C`。

### 2.3 Maven命令各自做什么

- `mvn -DskipTests package`：编译代码并打包可执行 Spring Boot JAR；本示例没有新增自动化测试，命令参数也明确跳过测试。
- `mvn spring-boot:run`：直接由 Maven 启动服务，适合开发时看日志和改代码。
- `java -jar target/feishu-project-plugin-0.1.0.jar`：从打包产物启动，与部署时方式相近。

如果 Maven 报飞书 SDK 下载失败，先检查网络、公司代理和 Maven settings 是否配置官方制品仓库；不要随便把依赖版本改成网上旧教程里的版本。

## 3. 后端提供哪些接口

所有路径都以服务地址为基准。例如本机是 `http://127.0.0.1:8080`，部署后应替换为你们自己的 HTTPS 域名。

| 方法 | 路径 | 用途 | 目前会不会改飞书项目数据 |
|---|---|---|---|
| GET | `/api/health` | 健康检查 | 不会 |
| POST | `/api/auth/login` | 用JSSDK auth code向飞书项目换取用户插件凭证，后端返回自己的短期会话token | 会调用凭证接口，不修改工作项 |
| POST | `/api/work-items/description` | 更新指定工作项的描述字段 | 会，真实OpenAPI写入 |
| POST | `/api/contributions/preview` | 按示例公式计算分数 | 不会，只返回预览 |
| POST | `/api/worklogs/preview` | 回显工时登记数据 | 不会，不保存工时 |
| POST | `/api/approvals/preview` | 回显审批动作和候选审批人 | 不会，不创建审批 |

除了健康检查和登录接口，其余 `/api/**` 请求都需要先登录。请求头名称是 `DEMO-PLUGIN-TOKEN`，值是 `/api/auth/login` 返回的opaque token。此 token 是本示例服务端创建的会话句柄，不是 Plugin Secret，也不是飞书项目 SDK 的访问 token。

### 3.1 贡献度预览接口

请求：

```http
POST /api/contributions/preview
DEMO-PLUGIN-TOKEN: <登录接口返回的token>
Content-Type: application/json
```

```json
{
  "completedItems": 4,
  "acceptedHours": 18,
  "qualityScore": 5
}
```

演示公式为：完成事项数×1.0 + 已验收工时×0.1 + 质量分×0.2。它只是用来示范“把计算放在服务端”的代码结构。数据不是从飞书项目读取的，结果也没有保存，不能拿它当绩效结果。

### 3.2 工时预览接口

请求示例：

```json
{
  "workItemId": "wi_demo_01",
  "userId": "u_demo_01",
  "hours": 2.5,
  "workDate": "2026-12-01",
  "note": "完成接口联调"
}
```

目前后端验证正数时长并把内容回显为 `PREVIEW_ONLY`。它没有数据库，重启服务后不会留下记录。正式工时功能要从登录会话取得记录人身份，不能信任请求 JSON 中的 `userId`；还要定义时长粒度、修改/撤销、审批、时区、幂等和审计规则。

### 3.3 审批预览接口

请求示例：

```json
{
  "workItemId": "wi_demo_01",
  "requesterId": "u_demo_01",
  "action": "CHANGE_PRIORITY",
  "approverIds": ["u_lead_01"],
  "reason": "需要纳入当前迭代"
}
```

当前只回显路由信息，不创建审批实例、不调用飞书项目流程，也不持久化。若审批只是工作项状态变化，先检查空间里的原生工作流；若要做制度审批，需额外设计状态机、数据库、审批人规则、审计和回调处理。

## 4. 配置凭证并联调真实工作项更新

真实 OpenAPI 调用会读取或修改租户数据。第一次联调只能使用测试空间和专门测试事项。

### 4.1 在飞书项目开放平台准备插件

1. 登录飞书项目工作台，进入开放平台。
2. 新建插件，记录 Plugin ID，并由服务端负责人安全保存 Plugin Secret。
3. 将测试空间加入调试数据范围。
4. 在权限管理中申请用户登录凭证以及更新工作项所需权限。权限名称以你当前租户后台为准。
5. 添加插件构成，选择工作项详情表单控件，设置适用的工作项类型和端。
6. 记录平台给该构成生成的 ResourceId。
7. 在测试空间的工作项布局里添加这个构成，稍后才能从详情页打开它。

### 4.2 本机设置服务端环境变量

将下面的示例值替换成测试插件自己的值：

```bash
export FEISHU_PROJECT_PLUGIN_ID='测试插件的Plugin ID'
export FEISHU_PROJECT_PLUGIN_SECRET='测试插件的Plugin Secret'
export FEISHU_PROJECT_ALLOWED_ORIGINS='https://project.feishu.cn'
```

然后从同一个终端重新启动 Spring Boot。不要把真实值粘贴进 Java 源码、Git、客户端配置、截图或问题日志。这里的 Origin 示例需要根据插件页面浏览器实际 Origin 核实，不能默认所有租户和调试模式都相同。

### 4.3 登录过程发生了什么

React 客户端在请求业务接口前调用 JSSDK 获取 auth code，向 `/api/auth/login` 发送 code。Spring Boot 的 `FeishuProjectApi.exchangeCode()` 使用官方 Java SDK 调用用户凭证兑换接口。成功后，`UserTokenStore` 在进程内保存 SDK 返回的用户凭证，并生成一个随机opaque token返回给浏览器。之后拦截器用这个 token 找回用户凭证，再让 SDK 以该用户身份调用 API。

如果登录失败，检查 JSSDK 是否在飞书项目宿主中运行、auth code 是否为空或过期、插件 ID/Secret 是否属于同一个插件、插件是否已经配置登录权限，以及后端是否访问到 SDK 制品仓库和平台接口。

### 4.4 测试描述字段写入

本示例把 `description` 作为字段 key。不同空间配置可能不同，正式操作前要通过官方字段查询能力确认字段 key 和可写权限。先准备一个不会影响真实业务的测试工作项。

接口请求：

```http
POST /api/work-items/description
DEMO-PLUGIN-TOKEN: <登录接口返回的token>
Content-Type: application/json
```

```json
{
  "projectKey": "测试空间key",
  "workItemTypeKey": "测试工作项类型key",
  "workItemId": 123456,
  "value": "由插件写入的测试描述，请随后在详情页核对"
}
```

后端构造 `UpdateWorkItemReq`，把空间 key、工作项类型 key、实例 ID 和字段 key/value 交给 Java SDK，再把当前用户的 userKey/access token 放入 `RequestOptions`。SDK 返回失败时，接口会报错并包含平台 requestId；不要把失败改成成功提示。成功后回到飞书项目详情页确认描述实际发生变化，并查看操作记录。

请求体里的三个标识由浏览器传入，因此当前代码还没有足够的生产级对象授权逻辑。只有在专用测试空间中、由可信开发者调用。生产上线前需要校验目标事项确实处于允许的空间/类型范围，并确认用户对该对象有权操作。

## 5. 把React构成接入Lark Project CLI工程

`plugin-client` 目录不是一个可以直接运行的独立 Vite/CRA 项目。它缺少平台 CLI 生成的完整工程入口与构建配置，这是有意的：初始化命令会根据你在开放平台创建的插件和构成写入对应配置。

### 5.1 创建CLI工程

1. 在开放平台的插件功能页复制当前插件生成的初始化命令。
2. 确认本机已安装官方 `@lark-project/cli`，并用 `lpm --version` 检查命令可用。
3. 在一个新目录执行后台提供的命令，按提示输入项目名称。
4. 进入新生成目录，按官方模板说明安装依赖。
5. 把本示例 `plugin-client/src/api.ts` 和 `plugin-client/src/ContributionPanel/index.tsx` 放进生成工程对应的 `src` 目录。
6. 确保 `plugin.config.json` 中资源的 `id` 是平台为构成生成的 ResourceId，`entry` 指向 `ContributionPanel/index.tsx`。
7. 检查前端 `BACKEND_ORIGIN`，替换为实际 HTTPS 后端域名。

`plugin.config.example.json` 只展示关键结构。不要简单复制并假设平台会接受占位 Plugin ID。官方示例配置会涉及插件 ID、资源 entry 等内容；任何真实 Secret 是否被 CLI 使用、是否会被打包，必须以当前 CLI 官方说明和构建产物检查结果为准。原则上不能让服务端 Secret 进入浏览器 bundle。

### 5.2 本地调试

在开放平台开启本地调试，在 CLI 生成的客户端工程根目录运行 `lpm start`。终端显示编译成功和本地服务地址后，打开测试空间里已经配置了构成的工作项详情页。

成功时应看到：详情页加载“贡献度预览”面板；面板显示当前工作项编号或提示上下文未取得；点击“计算预览”后，请求服务端并展示示例分数。注意示例成员 ID/分数来源仍是演示输入，并未统计真实工作项。

若看到空白页，按顺序查：CLI 编译错误、ResourceId 与后台是否一致、entry 文件是否导出正确入口、构成是否放入该工作项详情布局、适用工作项类型和端是否匹配、浏览器控制台是否报错。

若面板能显示但登录失败，检查浏览器是否真的在飞书项目页面中运行、JSSDK 是否注入、登录接口能否访问、后端 Origin 配置和 HTTPS 证书是否正确。

## 6. 上传产物和发布插件

本地 `lpm start` 是开发态调试，不会让团队成员自动看到插件。调试完成后：

1. 在运行 CLI 的终端按 `Ctrl+C` 结束本地服务。
2. 在 CLI 工程目录运行 `lpm release` 上传客户端构建产物。
3. 确认 CLI 明确报告上传成功，并记下产物版本号。
4. 在开放平台插件管理中创建插件发布版本，填写版本说明并选择刚才的产物。
5. 选择企业内使用或市场发布范围。市场发布可能需要额外审批。
6. 按平台流程申请发布，等待状态变为可用。
7. 空间管理员到目标空间的插件管理中搜索并安装插件。
8. 在目标工作项类型的详情页布局中把构成放进去。
9. 用普通成员账号打开工作项，完成登录、预览和测试字段写入的验收。

上传产物、发布插件、空间安装、详情布局添加是四个不同动作。完成其中一步，不代表其他步骤自动完成。

## 7. 常见问题怎么定位

### Maven报无法解析飞书 SDK

确认 JDK/Maven 版本和网络；检查 `pom.xml` 中仓库 URL 是否可访问；公司网络可能需要 Maven 代理。保留完整错误中的仓库 ID 和 artifact 坐标，不要先随意降级 SDK。

### 服务端能启动但访问登录时报未配置凭证

环境变量必须在启动 Java 进程的同一个终端设置。设置后重启服务；在启动日志里不要打印 Secret。检查变量名必须精确为 `FEISHU_PROJECT_PLUGIN_ID` 和 `FEISHU_PROJECT_PLUGIN_SECRET`。

### 后端接口返回401

除了 `/api/health` 和 `/api/auth/login`，其他路径需要 `DEMO-PLUGIN-TOKEN`。先确认登录返回 token，再确认客户端拦截器将其带到后端。示例 token 存在 JVM 内存中，服务重启后会失效。

### 浏览器报跨域

用浏览器开发者工具查看实际 Origin 和 OPTIONS 预检请求。把正确 Origin 放进 `FEISHU_PROJECT_ALLOWED_ORIGINS`，确认允许头包含 `DEMO-PLUGIN-TOKEN`。CORS 不是认证，不要通过开放所有来源绕过 401。

### SDK提示无权限或对象不存在

核实测试空间已经授权给插件；确认用户自身有操作权限；确认 projectKey、workItemTypeKey、workItemId 是同一事项的标识；检查字段 key 是否有效。使用 SDK response 的错误码和 requestId 查询问题。

### 更新接口返回成功，但详情页面没变化

重新读取测试工作项描述字段，确认服务端实际写入；检查是否更新正确的字段 key；页面可能缓存了旧详情，需要刷新。若平台回读值没变，则以 SDK 业务响应和 requestId 为准继续排查。

### 多个服务端实例随机401

当前 `UserTokenStore` 是单进程内存 Map。登录请求和业务请求落在不同实例会找不到 session。开发联调先运行一个实例；生产必须使用共享 TTL token store，或采用经评审的会话机制。

## 8. 哪些代码仍是演示，不要误用

- 贡献度分数的三个输入由客户端传来，公式只用于示范响应形态；没有读取真实工作项或数据库。
- 工时接口不写数据库，也不调用平台工时 API。
- 审批接口不创建真实审批或推动工作流。
- SDK会话 token 暂存内存，不能用于多实例生产。
- 工作项更新端点没有完整校验用户与目标事项的业务关系，只能在专用测试事项联调。
- 客户端需要先由平台 CLI 生成完整工程，单独 `npm install` 当前 `plugin-client` 目录并不能得到可运行插件。

代码中实际完成的真实平台调用只有：通过授权码换取用户插件凭证，以及通过 SDK 更新工作项描述字段。运行健康检查不能证明这两项在你的租户已经授权成功。

## 9. 接下来如何扩展

要把工时做成可用功能，先选定正式数据库和工时制度，再从登录会话取用户身份，建立工时记录表、幂等键和审计记录；之后才实现保存和汇总。

要把审批做成可用功能，先确认原生工作流是否够用。若需自建审批，增加持久化状态机、审批节点、并发控制、撤回/驳回和失败补偿，不要只在前端显示“提交成功”。

要把贡献度做成可用功能，先与业务方确认指标字典、数据来源、去重规则、公式版本、可见范围和争议流程。将结果先作为可解释的团队复盘数据，不要未经制度确认用于个人绩效决策。
