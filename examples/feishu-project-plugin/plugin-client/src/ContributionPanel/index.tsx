import React from 'react';
import ReactDOM from 'react-dom/client';
import { Button, InputNumber, Typography } from '@douyinfe/semi-ui';
import api from '../api';

// This is an example entry for the Lark Project CLI generated client project.
// Keep platform-specific context and authentication on the supported JSSDK path.
export default async function main() {
  await window.JSSDK.shared.setSharedModules({ React });
  const context = await window.JSSDK.control.getContext();
  const host = document.createElement('div');
  document.body.appendChild(host);
  ReactDOM.createRoot(host).render(<ContributionPanel workItemId={context.workItemId} />);
}

function ContributionPanel({ workItemId }: { workItemId?: string }) {
  const [completedItems, setCompletedItems] = React.useState(0);
  const [acceptedHours, setAcceptedHours] = React.useState(0);
  const [qualityScore, setQualityScore] = React.useState(0);
  const [result, setResult] = React.useState<string>('');
  const [busy, setBusy] = React.useState(false);

  async function preview() {
    setBusy(true);
    try {
      const response = await api.post('/api/contributions/preview', {
        completedItems,
        acceptedHours,
        qualityScore,
      });
      setResult(`预览分数：${response.data.score}（尚未保存）`);
    } catch {
      setResult('预览失败：请检查服务端地址、登录态和网络连接。');
    } finally {
      setBusy(false);
    }
  }

  return (
    <section style={{ padding: 16, maxWidth: 480 }}>
      <Typography.Title heading={5}>贡献度预览</Typography.Title>
      <Typography.Text type="tertiary">当前工作项：{workItemId || '未读取到'}</Typography.Text>
      <div style={{ display: 'grid', gap: 12, marginTop: 16 }}>
        <label>完成事项数 <InputNumber min={0} value={completedItems} onChange={(v) => setCompletedItems(Number(v || 0))} /></label>
        <label>已验收工时 <InputNumber min={0} value={acceptedHours} onChange={(v) => setAcceptedHours(Number(v || 0))} /></label>
        <label>质量分 <InputNumber min={0} value={qualityScore} onChange={(v) => setQualityScore(Number(v || 0))} /></label>
        <Button theme="solid" loading={busy} onClick={preview}>计算预览</Button>
        <Typography.Text>{result}</Typography.Text>
      </div>
    </section>
  );
}

declare global {
  interface Window { JSSDK: any }
}
