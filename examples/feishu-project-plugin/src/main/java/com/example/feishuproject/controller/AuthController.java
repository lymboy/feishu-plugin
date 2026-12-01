package com.example.feishuproject.controller;

import com.example.feishuproject.auth.UserTokenStore;
import com.example.feishuproject.dto.LoginRequest;
import com.example.feishuproject.service.FeishuProjectApi;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

/** 提供一个不需要已有登录态的登录入口，专门接收JSSDK auth code。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final FeishuProjectApi api;
    private final UserTokenStore store;

    public AuthController(FeishuProjectApi api, UserTokenStore store) {
        this.api = api;
        this.store = store;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest request) throws Exception {
        // 第一步：用auth code向飞书项目兑换UserPluginToken。
        var userToken = api.exchangeCode(request.code());

        // 第二步：将真实SDK token留在服务端缓存，只把随机opaque token给浏览器。
        String opaqueToken = store.put(userToken);

        // 提前180秒让前端刷新会话，避免刚好在服务端过期边界发请求。
        return Map.of("token", opaqueToken, "expireTime", Math.max(0, userToken.getExpireTime() - 180));
    }
}
