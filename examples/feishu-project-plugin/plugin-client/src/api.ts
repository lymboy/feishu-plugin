import axios from 'axios';

// 这两个构成只依赖宿主注入的这几项能力。CLI 模板已有官方全局声明时，保留模板定义即可。
declare global {
  interface Window {
    JSSDK: {
      utils: { getAuthCode(): Promise<{ code?: string }> };
      control: { getContext(): Promise<{ workItemId?: string | number }> };
      shared: { setSharedModules(modules: Record<string, unknown>): Promise<void> };
    };
  }
}

// 自定义标记：只用于本项目的Axios请求重试，避免401后无限重试。
declare module 'axios' {
  export interface InternalAxiosRequestConfig<D = any> { _retried?: boolean; }
}

// 改成部署后的Spring Boot外部地址。
// 注意这里只填Origin，不要在末尾再加/api；下面的请求会自己拼接口路径。
const BACKEND_ORIGIN = 'https://YOUR_PLUGIN_BACKEND_HOST';

// api实例专门发“需要登录”的业务请求。
// /api/auth/login会使用原生axios发送，避免业务拦截器再次触发登录造成递归。
const api = axios.create({ baseURL: BACKEND_ORIGIN, timeout: 10000 });

// 当前页面内存中的后端会话token。
// 页面刷新后变量清空，会重新获取auth code并登录；这不是飞书项目的SDK token。
let pluginToken = '';

// 同一时间若多个业务请求一起发生，只发起一次登录请求。
let pendingLogin: Promise<string> | undefined;

/**
 * 向飞书项目JSSDK要当前用户的短时授权码，再交给本服务端换取用户插件凭证。
 *
 * 浏览器只得到本服务端生成的opaque token；Plugin Secret和UserPluginToken都留在服务端。
 */
async function login(): Promise<string> {
  // 如果页面内已经登录，直接复用本地opaque token。
  if (pluginToken) return pluginToken;

  // 避免多个并发接口同时请求时重复兑换授权码。
  if (!pendingLogin) {
    pendingLogin = (async () => {
      // 此API必须在飞书项目插件宿主页面中运行，普通独立网页没有window.JSSDK。
      const auth = await window.JSSDK.utils.getAuthCode();
      if (!auth?.code) throw new Error('飞书项目未返回授权码');

      // 用普通axios调用公开的登录路由。
      // 如果这里改成api.post，api的请求拦截器会再次调用login，导致递归。
      const response = await axios.post<{ token: string }>(
        `${BACKEND_ORIGIN}/api/auth/login`, { code: auth.code }, { timeout: 10000 },
      );

      // 这是我们自己的会话token，不是平台UserPluginToken。
      pluginToken = response.data.token;
      return pluginToken;
    })().finally(() => {
      // 请求结束后清除Promise。成功时pluginToken会复用；失败时允许下次重新尝试。
      pendingLogin = undefined;
    });
  }
  return pendingLogin;
}

// 所有api实例的业务请求发送前都会执行：确保已登录，并附上本服务端的会话token。
api.interceptors.request.use(async (config) => {
  config.headers['DEMO-PLUGIN-TOKEN'] = await login();
  return config;
});

// 会话过期时只重新登录并重试一次。
// 后端内存TokenStore重启会清空，因此页面遇到401时需要重新取auth code。
api.interceptors.response.use(undefined, async (error) => {
  const requestConfig = error.config;
  if (error.response?.status === 401 && requestConfig && !requestConfig._retried) {
    pluginToken = '';
    requestConfig._retried = true;
    requestConfig.headers['DEMO-PLUGIN-TOKEN'] = await login();
    return api.request(requestConfig);
  }
  return Promise.reject(error);
});

export default api;
