package com.example.feishuproject.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "feishu-project")
public record FeishuProjectProperties(String pluginId, String pluginSecret, String allowedOrigins,
                                      String testWriteProject, String testWriteType, long testWriteItemId) { }
