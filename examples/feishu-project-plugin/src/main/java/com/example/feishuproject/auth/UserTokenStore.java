package com.example.feishuproject.auth;

import com.lark.project.service.plugin.model.UserPluginToken;
import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserTokenStore {
    private record Entry(UserPluginToken token, long expiresAtMillis) { }
    private final ConcurrentHashMap<String, Entry> tokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String put(UserPluginToken token) {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long expiresAt = System.currentTimeMillis() + Math.max(0, token.getExpireTime() - 180) * 1000L;
        tokens.put(key, new Entry(token, expiresAt));
        return key;
    }

    public UserPluginToken get(String key) {
        Entry entry = tokens.get(key);
        if (entry == null) return null;
        if (System.currentTimeMillis() >= entry.expiresAtMillis()) { tokens.remove(key); return null; }
        return entry.token();
    }
}
