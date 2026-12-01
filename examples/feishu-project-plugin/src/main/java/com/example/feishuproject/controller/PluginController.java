package com.example.feishuproject.controller;

import com.example.feishuproject.dto.*;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.*;

@RestController
@RequestMapping("/api")
public class PluginController {
    @GetMapping("/health")
    public Map<String, String> health() { return Map.of("status", "ok", "service", "feishu-project-plugin"); }

    @PostMapping("/contributions/preview")
    public Map<String, Object> contribution(@Valid @RequestBody ContributionRequest r, HttpServletRequest request) {
        double score = r.completedItems() * 1.0 + r.acceptedHours() * 0.1 + r.qualityScore() * 0.2;
        return Map.of("authenticatedUser", request.getAttribute("feishuUserPluginToken") != null, "score", Math.round(score * 100.0) / 100.0,
                "note", "示例评分规则仅用于演示；正式规则应由业务组确认并可审计");
    }

    @PostMapping("/worklogs/preview")
    public Map<String, Object> worklog(@Valid @RequestBody WorklogRequest r) {
        return Map.of("workItemId", r.workItemId(), "userId", r.userId(), "hours", r.hours(),
                "workDate", Objects.toString(r.workDate(), ""), "status", "PREVIEW_ONLY",
                "note", "此接口仅校验与预览，尚未写入飞书项目；请接入已授权的 OpenAPI 适配器");
    }

    @PostMapping("/approvals/preview")
    public Map<String, Object> approval(@Valid @RequestBody ApprovalRequest r) {
        return Map.of("workItemId", r.workItemId(), "requesterId", r.requesterId(), "action", r.action(),
                "approverIds", Optional.ofNullable(r.approverIds()).orElse(List.of()), "status", "PREVIEW_ONLY",
                "note", "演示审批路由；需将状态持久化并接入真实工作流/OpenAPI 后才可作为审批使用");
    }
}
