# 飞书项目前端构成实操

飞书项目支持在宿主内加载插件前端。常见入口包括工作项表单控件、详情标签页、空间导航功能页和视图模式。先选业务发生的位置，再按该位置的 JSSDK 约定开发。这两份示例使用 **网页端表单页控件**，分别嵌入需求详情。导航页、详情标签页等其他构成可参考官方文档和对应模板。[飞书项目开发者能力](https://project.feishu.cn/home/developers)

## 第一次运行

需要 Node.js 20.19+ 或 22.12+ 及 npm。以下命令在仓库根目录执行：

```bash
cd examples/feishu-project-plugin/plugin-client
npm ci
npm run dev
```

打开 `http://127.0.0.1:5173/`。「验收清单」和「工时估算」可切换，切回会保留本轮输入。初次运行无需飞书账号、Spring Boot、插件密钥、域名或回调。Node.js 版本对应本仓库的 Vite 预览工具。[Vite 环境要求](https://vite.dev/guide/)

| 页面 | 可以立刻试什么 | 飞书构成入口 |
|---|---|---|
| [需求验收清单设计](验收清单设计.md) | 勾选一条待验收项，进度从 1/3 变为 2/3；再试筛选、添加和重置 | `./src/frontend-demos/checklist/index.tsx` |
| [排期工时估算器设计](工时估算器设计.md) | 任务数从 4 改成 6，预计工时从 144 变为 216 分钟，超出容量 36 分钟 | `./src/frontend-demos/estimator/index.tsx` |
| [工时登记和审批面板](../从需求到上线的完整练习.md) | 在 Spring Boot 的 `/lab` 界面登记、审核，重启后回读工时 | `./src/TeamPanel/index.ts`，详见[租户试点部署](../租户试点与发布验收.md) |

要预览打包结果，运行 `npm run build` 和 `npm run preview`，打开 `http://127.0.0.1:4173/`。前者先执行 TypeScript 检查，再输出 `dist/`。后者提供本地产物预览。

## 本地预览与飞书构成怎么连起来

```mermaid
flowchart LR
   V[Vite 打开预览页] --> C[验收清单 React 组件]
   V --> E[工时估算 React 组件]
   A[飞书项目加载验收清单 ResourceId] --> J[清单入口读取宿主上下文]
   B[飞书项目加载估算器 ResourceId] --> K[估算器入口读取宿主上下文]
   J --> C
   K --> E
```

本地预览的入口是 `index.html → src/playground.tsx`。飞书项目使用每个控件各自的默认导出入口，再由 `mountControl.tsx` 读取当前工作项 ID 并挂载 React 组件。组件包含表单和状态逻辑，任何宿主都能渲染；样式限制在 `.project-demo` 容器内。

## 安装到测试空间详情页

1. **创建插件。** 从飞书项目头像菜单进入开放平台，新建企业测试插件并选择测试空间作为数据范围。
2. **创建两个构成。** 在「插件功能」下分别新建网页端「表单页控件」，命名为「需求验收清单」和「排期工时估算器」。选择同一个测试工作项类型，比如「需求」。保存后分别记录两个 ResourceId。ResourceId 用来绑定页面资源，为每个控件单独配置。
3. **生成客户端工程。** 按官方环境准备页安装 Lark Project CLI，复制开放平台为该插件生成的初始化命令，在新目录执行。按生成模板安装依赖，确认包含 React 18 和 React DOM 18。
4. **复制构成目录。** 在生成工程根目录执行下面的命令。若目标里已有同名构成，先比较并合并，确认拷入源码与下面的入口路径一致。

   ```bash
   export FEISHU_SAMPLE='/替换为仓库绝对路径/examples/feishu-project-plugin/plugin-client'
   cp -Rn "$FEISHU_SAMPLE/src/frontend-demos" ./src/
   ```

5. **更新资源映射。** 在生成的 `plugin.config.json` 中找到两个构成各自对应的项，将 `entry` 按表修改。用该测试插件的真实 ResourceId 替换示例值。保留模板里的其他配置和已有资源。

   ```json
   {
     "resources": [
       { "id": "从后台复制的验收清单ID", "entry": "./src/frontend-demos/checklist/index.tsx" },
       { "id": "从后台复制的估算器ID", "entry": "./src/frontend-demos/estimator/index.tsx" }
     ]
   }
   ```

6. **调试。** 在开放平台为测试插件启用本地调试，然后在**生成工程根目录**运行 `lpm start`。在测试空间进入对应工作项类型的详情页布局，将两个控件拖入合适位置，保存布局。
7. **实际验收。** 打开一条对应类型的测试需求。每个构成顶部应显示当前工作项 ID，在里面分别执行勾选和修改工时。打开另一条事项核对显示的 ID。刷新应恢复初始数据。
8. **发布。** 在生成工程执行 `lpm release`，在后台创建版本、选择客户端产物、设置测试可见范围并提交发布。在测试空间安装或更新到目标版本，关闭本地 CLI 后打开事项再操作一次。Vite 的 `dist/` 用于网页预览，飞书发版使用 Lark Project CLI 上传的产物。[官方环境准备](https://project.feishu.cn/b/helpcenter/1p8d7djs/2ila4b2b) · [开发并发布第一个插件](https://project.feishu.cn/b/helpcenter/1p8d7djs/nh4exbsn)

| 发生的情况 | 先查哪里 |
|---|---|
| 本地 5173 启动失败 | 看终端是端口被占用、Node 版本、还是依赖错误。占用时可运行 `npm exec vite -- --host 127.0.0.1 --port 5174 --strictPort` |
| Vite 交互正常，飞书详情没控件 | 插件是否在测试空间启用，网页版、工作项类型和布局是否匹配 |
| 一个控件位置显示另一个 | 对照两个不同 ResourceId 与 `entry`，查是否复制错行 |
| 构成可点，顶部未读到工作项 | 查是否在工作项详情的控件点位打开，再对照 `control.getContext()` 和终端运行日志 |
| 关掉本地 CLI 后看不到 | 查正式版本选的产物是否含该入口，空间安装的是哪个版本 |
| 需要多人共享或存历史 | 参考已实现的[工时登记与审批样例](../从需求到上线的完整练习.md)，接入身份、权限、服务端和持久化。普通页面请求无需事件回调 |

纯前端两例只读宿主提供的工作项 ID，业务数据留在页面内存。它们无需自建服务、配置后端 CORS 或事件回调。若改造成真实读写，再按[服务器、域名与事件回调说明](../服务器域名与事件回调配置.md)区分业务 API、OpenAPI 和平台回调。
