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

/**
 * 集中封装本示例会用到的飞书项目Java SDK调用。
 * Controller不直接拼SDK请求，方便把业务HTTP接口与平台SDK分开理解。
 */
@Service
public class FeishuProjectApi {
    private final Client client;

    public FeishuProjectApi(FeishuProjectProperties properties) {
        // 本地不配置凭证时仍允许健康检查启动。
        // 调用真实平台API时会由ensureConfigured明确报错，不伪造成功结果。
        if (properties.pluginId() == null || properties.pluginId().isBlank()
                || properties.pluginSecret() == null || properties.pluginSecret().isBlank()) {
            this.client = null;
        } else {
            // Client使用插件身份初始化。Plugin Secret只在Spring Boot服务端读取，
            // 不得传给React客户端或返回给浏览器。
            this.client = Client.newBuilder(properties.pluginId(), properties.pluginSecret())
                    .accessTokenType(AccessTokenType.AccessTokenTypePlugin)
                    .build();
        }
    }

    /**
     * 用客户端JSSDK获取的短时auth code兑换当前用户的插件访问凭证。
     * auth code不是长期token，不能保存后重复使用。
     */
    public UserPluginToken exchangeCode(String code) throws Exception {
        ensureConfigured();

        // grantType告知平台这是用户授权码兑换流程。
        var request = GetUserPluginTokenReq.newBuilder()
                .code(code)
                .grantType("authorization_code")
                .build();

        // SDK以插件身份向飞书项目兑换用户级凭证。
        GetUserPluginTokenResp response = client.getPluginService().getUserPluginToken(request, null);

        // HTTP调用成功不代表平台业务成功；检查SDK返回的业务错误对象。
        if (response.getErr() == null || response.getErr().getCode() != 0) {
            throw new IllegalStateException("飞书项目用户凭证兑换失败，请检查code、插件权限与服务端凭证");
        }
        return response.getData();
    }

    /**
     * 以当前登录用户身份更新工作项描述字段。
     * 调用者在进入此方法前须验证对象范围。受控演示的限制在 WorkItemController。
     */
    public void updateDescription(String projectKey, String typeKey, Long workItemId, String value,
                                  UserPluginToken userToken) throws Exception {
        ensureConfigured();

        // FieldValuePair描述“哪个字段改成什么值”。
        // description是示例字段key；真实空间需从字段配置/OpenAPI确认可写字段key。
        FieldValuePair field = new FieldValuePair();
        field.setFieldKey("description");
        field.setFieldValue(value);

        // 一次更新请求定位三个对象：空间、工作项类型、工作项实例。
        // 三者必须来自同一个实际工作项上下文，不能接受未经校验的任意ID。
        var request = UpdateWorkItemReq.newBuilder()
                .projectKey(projectKey)
                .workItemTypeKey(typeKey)
                .workItemID(workItemId)
                .updateFields(java.util.List.of(field))
                .build();

        // userKey与accessToken来自授权码兑换结果，表示当前用户上下文。
        // 不能用Plugin Secret代替用户token，也不能把此SDK token传回浏览器。
        RequestOptions options = RequestOptions.newBuilder()
                .userKey(userToken.getUserKey())
                .accessToken(userToken.getToken())
                .build();

        UpdateWorkItemResp response = client.getWorkItemService().updateWorkItem(request, options);

        // 失败时带回平台requestId供后台排障；不要仅凭HTTP状态码判断写入成功。
        if (!response.success()) {
            throw new IllegalStateException("更新工作项失败，错误码=" + response.getErrCode()
                    + "，requestId=" + response.getRequestId());
        }
    }

    private void ensureConfigured() {
        if (client == null) {
            throw new IllegalStateException("尚未配置FEISHU_PROJECT_PLUGIN_ID/FEISHU_PROJECT_PLUGIN_SECRET");
        }
    }
}
