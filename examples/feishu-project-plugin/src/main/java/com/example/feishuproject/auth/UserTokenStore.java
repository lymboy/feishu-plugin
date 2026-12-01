package com.example.feishuproject.auth;

import com.lark.project.service.plugin.model.UserPluginToken;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;

/**
 * 开发演示用的内存会话表：opaque token -> 飞书项目UserPluginToken。
 * 单进程可用；重启即清空，多实例间不共享，不能直接作为生产会话存储。
 */
@Component
public class UserTokenStore {
    private static final int CAPACITY = 1024;
    public record Session(String token, long expireTime) { }

    // 同时保存SDK token和到期时间；浏览器看不到此Entry。
    private record Entry(UserPluginToken token, long expiresAtMillis) { }
    private final LinkedHashMap<String, Entry> tokens = new LinkedHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public synchronized Session put(UserPluginToken token) {
        if (token == null || token.getUserKey() == null || token.getUserKey().isBlank()
                || token.getToken() == null || token.getToken().isBlank()
                || token.getExpireTime() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "飞书项目返回的用户凭证不完整");
        }

        // 32个随机字节编码成URL安全字符串，作为浏览器持有的随机会话句柄。
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String key = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        // 平台过期值单位为秒。短时凭证按其有效期比例预留余量，避免让合法会话立刻过期。
        long seconds = token.getExpireTime() - Math.min(180, token.getExpireTime() / 4);
        long now = System.currentTimeMillis();
        tokens.values().removeIf(entry -> entry.expiresAtMillis() <= now);
        if (tokens.size() >= CAPACITY) {
            // 达到上限时移除最早创建的会话。受影响的客户端会在下一次 401 后重新登录。
            tokens.remove(tokens.keySet().iterator().next());
        }
        tokens.put(key, new Entry(token, now + seconds * 1000L));
        return new Session(key, seconds);
    }

    public synchronized UserPluginToken get(String key) {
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
