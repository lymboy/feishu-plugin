# 把React构成接入飞书项目

本目录包含 Vite 本机预览与飞书项目构成源码。在本目录运行 `npm ci` 和 `npm run dev`，浏览器打开 `http://127.0.0.1:5173/` 就能玩验收清单、工时估算。两个示例各有独立的构成入口、设计文档和实际截图。[前端构成实操](../../../docs/frontend/README.md)

需要安装到飞书项目时，在开放平台创建构成，用生成的 Lark Project CLI 工程进行 `lpm start` 和 `lpm release`。下文讲带 Spring Boot 请求的 `ContributionPanel`。登记、审批和统计使用 `TeamPanel/index.ts` 及 `team-pilot`，命令见[租户试点手册](../../../docs/租户试点与发布验收.md)，本机版在[工作流练习](../../../docs/从需求到上线的完整练习.md)。

## 先弄清本目录会做什么

本示例会在工作项详情中显示一个“贡献度预览”小面板。用户填写三个演示数字，点击按钮后，浏览器先通过飞书项目JSSDK获取登录授权码，再把授权码发送给Spring Boot服务端兑换用户插件凭证，最后携带本服务端发出的短期会话token调用`POST /api/contributions/preview`。

示例分数来自用户在页面输入的数据，后端按固定演示公式计算。它没有读取飞书项目中的事项，没有保存分数，也不代表绩效算法。工作项编号只用于页面展示，不参与计算。

```mermaid
sequenceDiagram
  actor U as 空间用户
  participant P as 飞书项目详情页
  participant R as React构成
  participant S as Spring Boot服务
  participant L as 飞书项目Java SDK
  U->>P: 打开已配置构成的工作项
  P->>R: 加载ResourceId对应的entry
  U->>R: 点击计算预览
  R->>P: JSSDK获取auth code
  R->>S: POST /api/auth/login
  S->>L: auth code兑换用户插件凭证
  S-->>R: 返回opaque会话token
  R->>S: POST /api/contributions/preview + 会话token
  S-->>R: 返回预览分数
  R-->>U: 显示“尚未保存”的结果
```

## 文件逐个说明

| 文件 | 作用 | 你什么时候需要改 |
|---|---|---|
| `src/ContributionPanel/index.tsx` | 构成入口和预览面板UI；读取当前工作项上下文 | 改页面字段、按钮、展示内容或真实业务请求时 |
| `src/api.ts` | 配置服务端域名；执行登录、保存会话token并自动加请求头 | 部署域名变化、认证方式调整或请求公共处理变化时 |
| `package.json` | 本地 Vite/TypeScript 命令，以及构成源码依赖 | 升级预览工程或构成依赖时 |
| `plugin.config.example.json` | 展示平台配置文件大致形状 | 只用于对照；真实配置用开放平台CLI生成 |

### `ContributionPanel/index.tsx`做什么

入口函数`main()`由Lark Project CLI生成的插件加载器调用。它把React共享给插件宿主，调用`window.JSSDK.control.getContext()`读取当前构成上下文，然后把React组件挂到页面容器中。组件只读取`workItemId`用于显示。计算时将三个演示数字发送给服务端，显示返回的分数和“尚未保存”提示。

如果页面显示“未读取到”工作项编号，先确认代码是在飞书项目的构成宿主里运行，而不是直接在浏览器打开一个本地HTML页面；JSSDK只有在宿主环境中才可用。还要确认当前构成类型支持`control.getContext()`并检查平台实际返回的数据结构。

### `api.ts`做什么

1. `BACKEND_ORIGIN`指定Spring Boot服务端的HTTPS地址。
2. 第一次请求时用`window.JSSDK.utils.getAuthCode()`取得短时授权码。
3. 使用普通Axios请求`/api/auth/login`，把授权码交给服务端。
4. 服务端通过官方Java SDK兑换用户插件凭证，但不会把平台访问token返回给浏览器。
5. 浏览器保存服务端生成的opaque会话token，并在后续请求中用`DEMO-PLUGIN-TOKEN`请求头携带。
6. 收到401时清掉本地变量，重新走登录，再重试一次原请求。

登录请求故意使用普通`axios.post`，没有使用带拦截器的`api.post`。如果登录请求也通过同一个“没有token先登录”的拦截器，就会形成登录请求不断触发登录请求的递归。

`pluginToken`目前只保存在JavaScript内存变量中。刷新页面后会重新登录。服务端token也存在单实例内存里，服务重启会让旧会话失效。这些行为适合演示认证链路，不是生产会话管理方案。

## 第一次接入：按顺序完成

### 第一步：在开放平台创建插件

1. 从飞书项目工作台进入开放平台。
2. 创建企业内部测试插件，填写名称和用途说明。
3. 记录Plugin ID；Plugin Secret只交给后端配置使用，不要粘进前端代码。
4. 为开发测试选择一个测试空间，并申请用户认证及本示例工作项更新所需的最小接口权限。
5. 在插件的功能设置中添加工作项详情表单构成，选择要展示的工作项类型和网页端。
6. 保存后复制平台生成的ResourceId。
7. 在测试空间的工作项详情页布局中添加这个构成，否则页面没有加载入口。

### 第二步：由Lark Project CLI创建真正的前端工程

1. 按飞书项目官方《环境准备》安装Node.js和Lark Project CLI。
2. 从刚才创建的构成页面复制“初始化客户端工程”命令。命令应由平台针对当前插件生成，不要照抄别人的Plugin ID或ResourceId。
3. 在一个新目录执行该命令，按提示填写项目名。
4. 进入CLI生成的目录，查看其中的`package.json`、`plugin.config.json`和入口文件。
5. 按官方模板目录结构，把本目录的`src/api.ts`和`src/ContributionPanel/index.tsx`放入生成工程的`src`目录。
6. 打开生成的`plugin.config.json`，确认`resources[].id`等于开放平台显示的ResourceId，并确认`entry`指向`./src/ContributionPanel/index.tsx`。
7. 不要把`plugin.config.example.json`直接改成真实凭证后提交Git。它只是结构示意；由CLI生成的配置才是当前插件的配置依据。

CLI初始化命令及模板会随版本变化，所以此 README 不手写一条固定的初始化命令。复制平台当前给出的命令，能避免工程绑定到错误插件或错误构成。

### 第三步：配置服务端地址

打开`src/api.ts`，找到：

```ts
const BACKEND_ORIGIN = 'https://YOUR_PLUGIN_BACKEND_HOST';
```

将它替换成已部署的Spring Boot HTTPS域名，例如`https://plugin-api.example.cn`。不要填带`/api`后缀的值，因为代码会自行拼接`/api/auth/login`和业务接口路径。服务端的`FEISHU_PROJECT_ALLOWED_ORIGINS`则要设置为浏览器中插件页面实际的Origin；二者不是同一个地址。

若后端只运行在开发机`localhost`，飞书项目页面可能无法访问它，浏览器也可能因本地网络访问授权或证书问题阻止请求。请按当前飞书项目客户端的本地调试说明配置网络访问；不要用关闭浏览器安全策略的方式绕过。

### 第四步：启动调试

在CLI生成的前端工程根目录按官方说明安装依赖，然后执行`lpm start`。此命令应该在包含CLI配置文件的工程根目录运行，不是在本`plugin-client`子目录执行。

确认终端显示编译成功后，去飞书项目测试空间打开适用类型的工作项详情页。成功时应看到贡献度预览面板；输入演示数字并点击按钮后，登录和预览接口都成功，页面显示“预览分数”和“尚未保存”。

第一次接入时请先只验证页面和登录，再验证预览接口。真实描述字段写入是另一个接口，应该在专用测试工作项上单独验证。

## 如何判断每一步成功

| 检查点 | 看到的结果 | 失败优先检查 |
|---|---|---|
| CLI编译 | 终端显示编译成功 | Node版本、依赖安装、TypeScript错误 |
| 构成加载 | 工作项详情页显示预览面板 | 插件是否启用本地调试、ResourceId、entry、工作项类型和布局 |
| 上下文读取 | 面板能显示当前工作项编号 | 是否在宿主环境运行、JSSDK API和返回字段 |
| 用户登录 | Network中`/api/auth/login`返回成功 | auth code、Plugin ID/Secret、后台认证权限、HTTPS/CORS |
| 预览请求 | `/api/contributions/preview`返回分数 | opaque token请求头、后端地址、401和服务端日志 |
| 页面展示 | 出现“尚未保存”结果 | React事件处理、接口响应结构和浏览器控制台 |

## 常见错误及解决顺序

### 错误一：直接在这个目录运行`lpm start`报工程配置缺失

这是预期结果。本目录只包含构成源码，不是CLI完整工程。先执行开放平台生成的初始化命令，在生成目录运行`lpm start`，然后再复制源码文件。

### 错误二：详情页看不到构成

首先检查构成是否在后台创建并启用；其次确认测试空间安装了插件；再检查工作项详情页布局是否放入该构成；最后核对工作项类型、网页/移动端范围和ResourceId。客户端编译成功不等于页面布局已经配置。

### 错误三：页面能打开，但JSSDK是undefined

这通常说明代码未运行在飞书项目插件宿主中，或者CLI生成的资源入口没有正确导出`main()`。不要在普通浏览器空白页里验证JSSDK宿主能力。回到测试空间真实工作项打开插件，并对照当前官方模板入口。

### 错误四：登录接口401或500

登录端点不要求已有opaque token，但需要有效auth code和后端Plugin ID/Secret。检查是否使用了当前插件对应的一组凭证、授权码是否为空/过期、服务端网络能否访问平台。服务端SDK错误码和requestId应作为排查依据；不要把Secret贴进问题记录。

### 错误五：浏览器提示CORS

确认`BACKEND_ORIGIN`能从浏览器访问；检查服务端`FEISHU_PROJECT_ALLOWED_ORIGINS`和请求头`DEMO-PLUGIN-TOKEN`；查看OPTIONS预检是否成功。不要把允许来源改成通配符作为长期解决办法，也不要将CORS误当成用户认证。

### 错误六：计算按钮返回401

先在浏览器Network面板确认`/api/auth/login`是否成功，再检查随后预览请求是否带上`DEMO-PLUGIN-TOKEN`。服务端重启会清空内存会话，页面收到401后应重新获取auth code。如果部署多个服务端实例，当前内存token store不能正常共享会话。

## 安全提醒

- 不把Plugin Secret、UserPluginToken、auth code写进前端代码、截图或日志。
- 不从浏览器请求体接收并信任userId；当前贡献度预览的身份只由登录拦截器验证，但示例分数数据本身仍是用户输入的演示值。
- 不要在生产开放跨域给任意来源。
- 不要把演示公式作为组织绩效规则。
- 不要把预览接口返回的成功当作飞书项目数据已经保存。
- 不要直接对生产事项测试描述更新接口。

## 文件和接口的对应关系

```text
ContributionPanel/index.tsx
  └── 点击“计算预览”
      └── api.ts请求POST /api/contributions/preview
          ├── 第一次请求时先POST /api/auth/login
          ├── 后端AuthController调用FeishuProjectApi.exchangeCode()
          └── 后端PluginController返回预览分数

工作项描述真实写入（不由当前预览面板触发）
  └── POST /api/work-items/description
      ├── PluginAuthInterceptor校验DEMO-PLUGIN-TOKEN
      ├── WorkItemController校验请求参数
      └── FeishuProjectApi.updateDescription()调用官方Java SDK
```

要复用登记工时或审批，使用 `TeamPanel` 与 `/api/team`，并到 H2 文件数据库回读审核后的明细。

## 面板UI怎么改

UI组件都在`src/ContributionPanel/index.tsx`的`return (...)`中：

1. `<Typography.Title>`是面板标题。改文字不会改变平台构成名称；平台名称仍在开放平台构成设置里改。
2. 三个`<InputNumber>`分别收集完成事项数、已验收工时和质量分。`min={0}`禁止界面输入负数；后端DTO仍需验证，不能只依赖前端限制。
3. `<Button>`点击时调用`preview()`。`loading={busy}`显示请求中状态，防止用户误以为没有响应。
4. `<Typography.Text>{result}</Typography.Text>`显示服务端响应。
5. `context.workItemId`只用于显示当前工作项编号。若要让服务端读写该工作项，需要把必要标识随请求发送，并由服务端验证它确实属于当前用户有权操作的空间。

若新增输入框，需要同步改三处：React state、请求JSON、Spring DTO/业务校验。只改前端不会让后端自动识别新字段。

完整的每步启动、平台UI配置和验收结果请以[示例项目操作手册](../README.md)为主。该文件解释客户端源码；端到端流程由上级README统一说明。
