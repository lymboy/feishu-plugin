import axios from 'axios';

declare module 'axios' {
  export interface InternalAxiosRequestConfig<D = any> { _retried?: boolean; }
}

// Change this to the deployed HTTPS origin of your plugin backend.
const BACKEND_ORIGIN = 'https://YOUR_PLUGIN_BACKEND_HOST';
const api = axios.create({ baseURL: BACKEND_ORIGIN });
let pluginToken = '';
let pendingLogin: Promise<string> | undefined;

async function login() {
  if (!pendingLogin) {
    pendingLogin = (async () => {
      const auth = await window.JSSDK.utils.getAuthCode();
      if (!auth?.code) throw new Error('飞书项目未返回授权码');
      // Bare axios prevents the auth request from re-entering the protected API interceptor.
      const response = await axios.post(`${BACKEND_ORIGIN}/api/auth/login`, { code: auth.code });
      pluginToken = response.data.token;
      return pluginToken;
    })().finally(() => { pendingLogin = undefined; });
  }
  return pendingLogin;
}

api.interceptors.request.use(async (config) => {
  config.headers['DEMO-PLUGIN-TOKEN'] = await login();
  return config;
});

api.interceptors.response.use(undefined, async (error) => {
  if (error.response?.status === 401 && !error.config?._retried) {
    pluginToken = '';
    error.config._retried = true;
    error.config.headers['DEMO-PLUGIN-TOKEN'] = await login();
    return api.request(error.config);
  }
  return Promise.reject(error);
});

export default api;
