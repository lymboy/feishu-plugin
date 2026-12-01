import { Checklist } from './Checklist';
import { mountControl } from '../mountControl';

/** 在飞书开放平台绑定「验收清单」ResourceId。入口由 Lark Project CLI 调用。 */
export default function main() {
  return mountControl(Checklist);
}
