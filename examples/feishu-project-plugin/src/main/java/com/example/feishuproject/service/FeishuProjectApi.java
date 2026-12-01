package com.example.feishuproject.service;

import com.example.feishuproject.config.FeishuProjectProperties;
import com.lark.project.Client;
import com.lark.project.core.request.RequestOptions;
import com.lark.project.core.token.AccessTokenType;
import com.lark.project.service.workitem.builder.UpdateWorkItemReq;
import com.lark.project.service.workitem.builder.UpdateWorkItemResp;
import com.lark.project.service.field.model.FieldValuePair;
import com.lark.project.service.plugin.builder.GetUserPluginTokenReq;
import com.lark.project.service.plugin.builder.GetUserPluginTokenResp;
import com.lark.project.service.plugin.model.UserPluginToken;
import org.springframework.stereotype.Service;

@Service
public class FeishuProjectApi {
    private final FeishuProjectProperties properties;
    private final Client client;

    public FeishuProjectApi(FeishuProjectProperties properties) {
        this.properties = properties;
        if (properties.pluginId() == null || properties.pluginId().isBlank()
                || properties.pluginSecret() == null || properties.pluginSecret().isBlank()) {
            this.client = null;
        } else {
            this.client = Client.newBuilder(properties.pluginId(), properties.pluginSecret())
                    .accessTokenType(AccessTokenType.AccessTokenTypePlugin).build();
        }
    }

    public UserPluginToken exchangeCode(String code) throws Exception {
        ensureConfigured();
        var req = GetUserPluginTokenReq.newBuilder().code(code).grantType("authorization_code").build();
        GetUserPluginTokenResp response = client.getPluginService().getUserPluginToken(req, null);
        if (response.getErr() == null || response.getErr().getCode() != 0) {
            throw new IllegalStateException("飞书项目用户凭证兑换失败，请检查 code、插件权限与服务端凭证");
        }
        return response.getData();
    }

    public void updateDescription(String projectKey, String typeKey, Long workItemId, String value,
                                  UserPluginToken userToken) throws Exception {
        ensureConfigured();
        FieldValuePair field = new FieldValuePair();
        field.setFieldKey("description");
        field.setFieldValue(value);
        var req = UpdateWorkItemReq.newBuilder().projectKey(projectKey).workItemTypeKey(typeKey)
                .workItemID(workItemId).updateFields(java.util.List.of(field)).build();
        RequestOptions options = RequestOptions.newBuilder().userKey(userToken.getUserKey())
                .accessToken(userToken.getToken()).build();
        UpdateWorkItemResp response = client.getWorkItemService().updateWorkItem(req, options);
        if (!response.success()) {
            throw new IllegalStateException("更新工作项失败，错误码=" + response.getErrCode()
                    + "，requestId=" + response.getRequestId());
        }
    }

    private void ensureConfigured() {
        if (client == null) throw new IllegalStateException("尚未配置 FEISHU_PROJECT_PLUGIN_ID/SECRET");
    }
}
