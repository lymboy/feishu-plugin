package com.example.feishuproject.auth;

import com.lark.project.service.plugin.model.UserPluginToken;
import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 开发演示用的内存会话表：opaque token -> 飞书项目UserPluginToken。
 * 单进程可用；重启即清空，多实例间不共享，不能直接作为生产会话存储。
 */
@Component
public class UserTokenStore {
    // 同时保存SDK token和到期时间；浏览器看不到此Entry。
    private record Entry(UserPluginToken token, long expiresAtMillis) { }
    private final ConcurrentHashMap<String, Entry> tokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String put(UserPluginToken token) {
        // 32个随机字节编码成URL安全字符串，作为浏览器持有的随机会话句柄。
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        // 在平台token到期前预留180秒，减少边界时间内请求失败。
        long expiresAt = System.currentTimeMillis() + Math.max(0, token.getExpireTime() - 180) * 1000L;
        tokens.put(key, new Entry(token, expiresAt));
        return key;
    }

    public UserPluginToken get(String key) {
        if (key == null || key.isBlank()) return null;
        Entry entry = tokens.get(key);
        if (entry == null) return null;

        // 到期时删除当前映射并要求客户端重新登录。
        if (System.currentTimeMillis() >= entry.expiresAtMillis()) {
            tokens.remove(key);
            return null;
        }
        return entry.token();
    }
}
