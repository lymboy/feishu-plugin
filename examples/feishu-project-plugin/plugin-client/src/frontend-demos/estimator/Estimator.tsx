import React, { useId, useState } from 'react';

const fields = [
  { key: 'tasks', label: '任务数量', unit: '项', min: 1, max: 100 },
  { key: 'minutes', label: '每项预计耗时', unit: '分钟', min: 1, max: 480 },
  { key: 'buffer', label: '预留比例', unit: '%', min: 0, max: 100 },
  { key: 'capacity', label: '可用人力', unit: '分钟', min: 1, max: 96000 },
] as const;

type Field = (typeof fields)[number]['key'];
const defaults: Record<Field, string> = { tasks: '4', minutes: '30', buffer: '20', capacity: '180' };

function validate(value: string, min: number, max: number) {
  if (!value) return '请输入数值。';
  const numericValue = Number(value);
  return /^\d+$/.test(value) && numericValue >= min && numericValue <= max
    ? '' : `请输入 ${min} 至 ${max} 之间的整数。`;
}

export function Estimator() {
  const formId = useId();
  // 保留输入框原始文本，清空时显示校验信息，避免 Number('') 把空值当成 0。
  const [draft, setDraft] = useState(defaults);
  const errors = fields.map(field => validate(draft[field.key], field.min, field.max));
  const valid = errors.every(error => !error);
  const base = Number(draft.tasks) * Number(draft.minutes);
  // 分钟向上取整，避免预留量经过四舍五入后被低估。
  const reserved = Math.ceil(base * Number(draft.buffer) / 100);
  const total = base + reserved;
  const remaining = Number(draft.capacity) - total;

  return (
    <section className="demo-card" aria-labelledby={`${formId}-heading`}>
      <header className="demo-card-head">
        <h2 id={`${formId}-heading`}>排期工时估算器</h2>
        <p>调整任务量和可用人力，判断这次排期是否装得下。</p>
      </header>

      <div className="demo-estimator-fields">
        {fields.map((field, index) => {
          const id = `${formId}-${field.key}`;
          return (
            <div className="demo-field" key={field.key}>
              <label htmlFor={id}>{field.label}（{field.unit}）</label>
              <input id={id} type="number" min={field.min} max={field.max} step={1} value={draft[field.key]}
                aria-invalid={Boolean(errors[index])}
                aria-describedby={errors[index] ? `${id}-error` : undefined}
                onChange={event => {
                  const value = event.target.value;
                  setDraft(current => ({ ...current, [field.key]: value }));
                }} />
              {errors[index] && <p className="demo-error" id={`${id}-error`}>{errors[index]}</p>}
            </div>
          );
        })}
      </div>

      <div className={`demo-estimate${valid && remaining < 0 ? ' over-capacity' : ''}`} aria-live="polite">
        {valid ? (
          <>
            <div>
              <span>预计总工时</span>
              <p className="demo-total"><strong>{total}</strong> 分钟</p>
            </div>
            <div>
              <p className="demo-capacity">
                {remaining < 0 ? `超出可用人力 ${Math.abs(remaining)} 分钟`
                  : remaining === 0 ? '刚好用满可用人力' : `剩余 ${remaining} 分钟`}
              </p>
              <p>基础 {base} 分钟 + 预留 {reserved} 分钟</p>
            </div>
          </>
        ) : <p>请修正输入后查看计算结果。</p>}
      </div>

      <footer className="demo-footer">
        <span>估算以整数分钟计算。</span>
        <button className="demo-button" type="button" onClick={() => setDraft(defaults)}>恢复默认值</button>
      </footer>
    </section>
  );
}
