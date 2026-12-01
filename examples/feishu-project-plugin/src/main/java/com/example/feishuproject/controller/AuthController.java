package com.example.feishuproject.controller;

import com.example.feishuproject.auth.UserTokenStore;
import com.example.feishuproject.dto.LoginRequest;
import com.example.feishuproject.service.FeishuProjectApi;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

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
    public UserTokenStore.Session login(@Valid @RequestBody LoginRequest request) throws Exception {
        // 第一步：用auth code向飞书项目兑换UserPluginToken。
        var userToken = api.exchangeCode(request.code());

        // 第二步：将真实SDK token留在服务端缓存，只把随机opaque token给浏览器。
        return store.put(userToken);
    }
}
