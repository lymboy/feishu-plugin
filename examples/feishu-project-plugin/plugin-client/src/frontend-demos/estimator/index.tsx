import { Estimator } from './Estimator';
import { mountControl } from '../mountControl';

/** 在飞书开放平台绑定「排期工时估算器」ResourceId。 */
export default function main() {
  return mountControl(Estimator);
}
