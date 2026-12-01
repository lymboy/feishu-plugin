package com.example.feishuproject.controller;

import com.example.feishuproject.auth.PluginAuthInterceptor;
import com.example.feishuproject.dto.UpdateDescriptionRequest;
import com.example.feishuproject.service.FeishuProjectApi;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/work-items")
public class WorkItemController {
    private final FeishuProjectApi api;
    public WorkItemController(FeishuProjectApi api) { this.api = api; }

    @PostMapping("/description")
    public Map<String, String> updateDescription(@Valid @RequestBody UpdateDescriptionRequest request,
                                                 HttpServletRequest servletRequest) throws Exception {
        var userToken = (com.lark.project.service.plugin.model.UserPluginToken)
                servletRequest.getAttribute("feishuUserPluginToken");
        api.updateDescription(request.projectKey(), request.workItemTypeKey(), request.workItemId(), request.value(), userToken);
        return Map.of("status", "updated");
    }
}
