import React from 'react';
import ReactDOM from 'react-dom/client';
import { Button, InputNumber, Typography } from '@douyinfe/semi-ui';
import api from '../api';

/**
 * Lark Project CLI构成入口。
 * CLI配置文件中的resources[].entry必须指向此文件导出的main函数。
 */
export default async function main() {
  // 将React实例交给飞书项目插件宿主，满足插件UI Kit的共享模块要求。
  await window.JSSDK.shared.setSharedModules({ React });

  // 从飞书项目取得当前详情页上下文。这里只取工作项ID用于展示，
  // 不能把客户端传入的ID当成已授权；服务端写接口仍需要做对象权限检查。
  const context = await window.JSSDK.control.getContext();

  // 创建React挂载点。实际CLI模板可能由入口封装挂载方式，
  // 合并代码前先与该插件当前生成的模板入口对照。
  const host = document.createElement('div');
  document.body.appendChild(host);
  ReactDOM.createRoot(host).render(<ContributionPanel workItemId={context.workItemId} />);
}

/**
 * 一个纯预览面板：输入三个数字，调用Spring Boot后端计算演示分数。
 * 输入值不是从平台事项读取的，接口也不会保存结果。
 */
function ContributionPanel({ workItemId }: { workItemId?: string }) {
  // React state分别保存用户在三个数字框中输入的值。
  const [completedItems, setCompletedItems] = React.useState(0);
  const [acceptedHours, setAcceptedHours] = React.useState(0);
  const [qualityScore, setQualityScore] = React.useState(0);

  // result放服务端响应的提示文字；busy用于请求期间禁用/显示按钮加载态。
  const [result, setResult] = React.useState<string>('');
  const [busy, setBusy] = React.useState(false);

  // 用户点击按钮时调用后端预览接口。
  async function preview() {
    setBusy(true);
    setResult('');
    try {
      // api是带登录拦截器的Axios实例：首次请求会先走JSSDK登录。
      // 服务端只计算预览分数，不读取或更新飞书项目工作项。
      const response = await api.post('/api/contributions/preview', {
        completedItems,
        acceptedHours,
        qualityScore,
      });
      setResult(`预览分数：${response.data.score}（尚未保存）`);
    } catch (error) {
      // 真实项目可按HTTP状态码显示“未登录/无权限/服务暂不可用”等具体提示。
      // 当前样例不把服务端异常细节直接展示给用户。
      setResult('预览失败：请检查服务端地址、登录态和网络连接。');
    } finally {
      // 成功或失败都恢复按钮，避免页面永久显示加载状态。
      setBusy(false);
    }
  }

  // UI组成：标题、当前事项上下文、三个数字输入框、提交按钮和结果文本。
  return (
    <section style={{ padding: 16, maxWidth: 480 }}>
      <Typography.Title heading={5}>贡献度预览</Typography.Title>
      <Typography.Text type="tertiary">
        当前工作项：{workItemId || '未读取到'}
      </Typography.Text>

      <div style={{ display: 'grid', gap: 12, marginTop: 16 }}>
        <label>
          完成事项数
          <InputNumber min={0} value={completedItems}
            onChange={(value) => setCompletedItems(Number(value || 0))} />
        </label>
        <label>
          已验收工时
          <InputNumber min={0} value={acceptedHours}
            onChange={(value) => setAcceptedHours(Number(value || 0))} />
        </label>
        <label>
          质量分
          <InputNumber min={0} value={qualityScore}
            onChange={(value) => setQualityScore(Number(value || 0))} />
        </label>
        <Button theme="solid" loading={busy} onClick={preview}>
          计算预览
        </Button>
        <Typography.Text>{result}</Typography.Text>
      </div>
    </section>
  );
}

// CLI/JSSDK在运行时注入JSSDK对象；TypeScript默认不知道window上有此属性，
// 因此在全局类型中声明。这里使用any是为了配合官方SDK宿主注入，
// 正式工程建议换成当前@lark-project/js-sdk提供的精确类型。
declare global {
  interface Window { JSSDK: any }
}
