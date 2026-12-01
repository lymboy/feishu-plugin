package com.example.feishuproject.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 保护需要用户身份的业务API。
 * 注意：平台事件回调是服务器到服务器的请求，不应复用此浏览器用户会话认证。
 */
@Component
public class PluginAuthInterceptor implements HandlerInterceptor {
    public static final String HEADER = "DEMO-PLUGIN-TOKEN";
    private final UserTokenStore store;
    public PluginAuthInterceptor(UserTokenStore store) { this.store = store; }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 浏览器CORS预检OPTIONS不带业务会话头，交给后续CORS处理。
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        // 健康检查用来探测进程是否存活；登录接口需要先拿token，因此必须允许未登录访问。
        if (request.getRequestURI().equals("/api/health")
                || request.getRequestURI().equals("/api/auth/login")) return true;

        // 其他API必须携带本服务端登录接口返回的opaque token。
        var userToken = store.get(request.getHeader(HEADER));
        if (userToken == null) {
            response.sendError(401, "插件用户登录凭证缺失或已过期");
            return false;
        }

        // 后续Controller可取得真实UserPluginToken，以当前用户身份调用飞书项目SDK。
        request.setAttribute("feishuUserPluginToken", userToken);
        return true;
    }
}
