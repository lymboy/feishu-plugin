package com.example.feishuproject.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class PluginAuthInterceptor implements HandlerInterceptor {
    public static final String HEADER = "DEMO-PLUGIN-TOKEN";
    private final UserTokenStore store;
    public PluginAuthInterceptor(UserTokenStore store) { this.store = store; }

    @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        if (request.getRequestURI().equals("/api/health") || request.getRequestURI().equals("/api/auth/login")) return true;
        var token = store.get(request.getHeader(HEADER));
        if (token == null) { response.sendError(401, "插件用户登录凭证缺失或已过期"); return false; }
        request.setAttribute("feishuUserPluginToken", token);
        return true;
    }
}
