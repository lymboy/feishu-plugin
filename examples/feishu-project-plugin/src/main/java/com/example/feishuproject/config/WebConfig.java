package com.example.feishuproject.config;

import com.example.feishuproject.auth.PluginAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final String[] allowedOrigins;
    private final PluginAuthInterceptor auth;
    public WebConfig(FeishuProjectProperties properties, PluginAuthInterceptor auth) {
        this.allowedOrigins = properties.allowedOrigins().split(",");
        this.auth = auth;
    }
    @Override public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("Content-Type", "DEMO-PLUGIN-TOKEN")
                .allowCredentials(false).maxAge(3600);
    }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(auth).addPathPatterns("/api/**");
    }
}
