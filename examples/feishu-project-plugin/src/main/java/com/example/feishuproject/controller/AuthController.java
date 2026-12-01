package com.example.feishuproject.controller;

import com.example.feishuproject.auth.UserTokenStore;
import com.example.feishuproject.dto.LoginRequest;
import com.example.feishuproject.service.FeishuProjectApi;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final FeishuProjectApi api;
    private final UserTokenStore store;
    public AuthController(FeishuProjectApi api, UserTokenStore store) { this.api = api; this.store = store; }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest request) throws Exception {
        var userToken = api.exchangeCode(request.code());
        String opaqueToken = store.put(userToken);
        return Map.of("token", opaqueToken, "expireTime", Math.max(0, userToken.getExpireTime() - 180));
    }
}
