package com.example.feishuproject.controller;

import com.example.feishuproject.dto.UpdateDescriptionRequest;
import com.example.feishuproject.config.FeishuProjectProperties;
import com.example.feishuproject.service.FeishuProjectApi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

/** 接收客户端的工作项写请求；PluginAuthInterceptor先验证会话后才会进入此方法。 */
@RestController
@RequestMapping("/api/work-items")
public class WorkItemController {
    private final FeishuProjectApi api;
    private final FeishuProjectProperties properties;

    public WorkItemController(FeishuProjectApi api, FeishuProjectProperties properties) {
        this.api = api;
        this.properties = properties;
    }

    @PostMapping("/description")
    public Map<String, String> updateDescription(@Valid @RequestBody UpdateDescriptionRequest request,
                                                 HttpServletRequest servletRequest) throws Exception {
        // 服务端只允许写入一个显式指定的测试事项。三项缺一时，此教学入口保持关闭。
        if (properties.testWriteItemId() <= 0 || properties.testWriteProject().isBlank()
                || properties.testWriteType().isBlank()
                || !properties.testWriteProject().equals(request.projectKey())
                || !properties.testWriteType().equals(request.workItemTypeKey())
                || properties.testWriteItemId() != request.workItemId()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前事项不在测试写入范围内");
        }
        // 拦截器已通过opaque token找到真实UserPluginToken，并放到当前HTTP请求属性中。
        var userToken = (com.lark.project.service.plugin.model.UserPluginToken)
                servletRequest.getAttribute("feishuUserPluginToken");

        // 再交给SDK adapter执行远端写入。若SDK返回失败，此处抛错，不会返回updated。
        api.updateDescription(request.projectKey(), request.workItemTypeKey(), request.workItemId(),
                request.value(), userToken);
        return Map.of("status", "updated");
    }
}
