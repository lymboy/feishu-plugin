package com.example.feishuproject.controller;

import com.example.feishuproject.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * 演示类接口：health可匿名访问，三个preview接口要先登录，但只返回预览数据。
 * 真实OpenAPI写入由WorkItemController处理，避免把“预览成功”误认为“已写回平台”。
 */
@RestController
@RequestMapping("/api")
public class PluginController {
    @GetMapping("/health")
    public Map<String, String> health() {
        // 仅确认Spring HTTP服务存活；不检查飞书租户凭证或网络状态。
        return Map.of("status", "ok", "service", "feishu-project-plugin");
    }

    @PostMapping("/contributions/preview")
    public Map<String, Object> contribution(@Valid @RequestBody ContributionRequest request,
                                           HttpServletRequest servletRequest) {
        // 当前公式是演示值。请求中的数字由客户端传来，不是从真实工作项统计所得。
        double score = request.completedItems() * 1.0
                + request.acceptedHours() * 0.1
                + request.qualityScore() * 0.2;

        // Interceptor验证opaque token后会把用户插件凭证放到request attribute。
        boolean authenticated = servletRequest.getAttribute("feishuUserPluginToken") != null;
        return Map.of("authenticatedUser", authenticated,
                "score", Math.round(score * 100.0) / 100.0,
                "note", "示例评分规则仅用于演示；正式规则应由业务组确认并可审计");
    }

    @PostMapping("/worklogs/preview")
    public Map<String, Object> worklog(@Valid @RequestBody WorklogRequest request) {
        // 不写数据库，也不调用平台工时接口；这里只展示请求参数校验后会返回什么。
        return Map.of("workItemId", request.workItemId(), "userId", request.userId(),
                "hours", request.hours(), "workDate", Objects.toString(request.workDate(), ""),
                "status", "PREVIEW_ONLY",
                "note", "此接口仅校验与预览，尚未写入飞书项目；请接入已授权的OpenAPI适配器");
    }

    @PostMapping("/approvals/preview")
    public Map<String, Object> approval(@Valid @RequestBody ApprovalRequest request) {
        // 不创建审批实例、不更新工作项状态，也不持久化审批过程。
        return Map.of("workItemId", request.workItemId(), "requesterId", request.requesterId(),
                "action", request.action(), "approverIds", Optional.ofNullable(request.approverIds()).orElse(List.of()),
                "status", "PREVIEW_ONLY",
                "note", "演示审批路由；需将状态持久化并接入真实工作流/OpenAPI后才可作为审批使用");
    }
}
