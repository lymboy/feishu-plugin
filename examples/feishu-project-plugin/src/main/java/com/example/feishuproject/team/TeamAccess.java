package com.example.feishuproject.team;

import com.lark.project.service.plugin.model.UserPluginToken;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** 部署者限定试点范围。操作者的身份由服务端决定，业务请求正文没有 userKey 或 role。 */
@Component
@ConditionalOnProperty(name = "team.enabled", havingValue = "true")
class TeamAccess {
    static final String LAB_ROLE = "X-Lab-Role";

    record Scope(String projectKey, String typeKey, long itemId) {}
    record Actor(String key, boolean reviewer) {}

    private final boolean lab;
    private final Scope scope;
    private final Set<String> members;
    private final Set<String> reviewers;

    TeamAccess(Environment environment,
               @Value("${team.project-key}") String projectKey,
               @Value("${team.type-key}") String typeKey,
               @Value("${team.item-id}") long itemId,
               @Value("${team.members:}") String members,
               @Value("${team.reviewers:}") String reviewers) {
        this.lab = environment.acceptsProfiles(Profiles.of("team-lab"));
        boolean pilot = environment.acceptsProfiles(Profiles.of("team-pilot"));
        if (lab == pilot) {
            throw new IllegalStateException("团队功能必须且只能选择 team-lab 或 team-pilot");
        }
        if (lab && !environment.getProperty("server.address", "").equals("127.0.0.1")) {
            throw new IllegalStateException("team-lab 必须绑定 127.0.0.1");
        }
        if (projectKey.isBlank() || projectKey.length() > 120 || typeKey.isBlank()
                || typeKey.length() > 120 || itemId <= 0) {
            throw new IllegalStateException("请配置有效的团队空间、工作项类型和数字 ID");
        }
        this.scope = new Scope(projectKey, typeKey, itemId);
        this.members = keys(members);
        this.reviewers = keys(reviewers);
        if (pilot && (this.members.isEmpty() || this.reviewers.isEmpty()
                || this.members.stream().anyMatch(this.reviewers::contains))) {
            throw new IllegalStateException("试点成员与审核人都必须配置，且示例要求两组身份分开");
        }
    }

    Scope scope() {
        return scope;
    }

    Actor actor(HttpServletRequest request) {
        if (lab) {
            // 这个选择器仅用于本机练习。拒绝外部 Host 和连接，应用也应避免被任何代理转发。
            if (!"127.0.0.1".equals(request.getRemoteAddr())
                    || !"127.0.0.1".equals(request.getServerName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "请直接从本机 127.0.0.1 访问");
            }
            String role = request.getHeader(LAB_ROLE);
            if ("member".equals(role)) return new Actor("demo-member", false);
            if ("reviewer".equals(role)) return new Actor("demo-reviewer", true);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请选择本机练习身份");
        }

        // 试点身份来自 AuthController 兑换的平台凭证和 PluginAuthInterceptor 建立的会话。
        var token = (UserPluginToken) request.getAttribute("feishuUserPluginToken");
        if (token == null || token.getUserKey() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先从飞书项目登录");
        }
        String userKey = token.getUserKey();
        if (reviewers.contains(userKey)) return new Actor(userKey, true);
        if (members.contains(userKey)) return new Actor(userKey, false);
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前用户未加入该工作项的试点名单");
    }

    private static Set<String> keys(String value) {
        return Arrays.stream(value.split(","))
                .map(String::strip)
                .filter(key -> !key.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }
}
