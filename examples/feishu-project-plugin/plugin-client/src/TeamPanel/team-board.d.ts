/** 与服务端资源 team-lab/team-board.js 配套。HTTP 返回结构由 TeamController 定义。 */
export function mountTeamBoard(
  mount: HTMLElement,
  request: (path: string, body?: object) => Promise<unknown>,
  expectedItemId: string,
): () => void;
