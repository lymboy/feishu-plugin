package com.example.feishuproject.config;

import com.example.feishuproject.auth.PluginAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final String[] allowedOrigins;
    private final PluginAuthInterceptor auth;
    private final boolean lab;
    public WebConfig(FeishuProjectProperties properties, PluginAuthInterceptor auth, Environment environment) {
        this.allowedOrigins = java.util.Arrays.stream(properties.allowedOrigins().split(","))
                .map(String::strip).filter(origin -> !origin.isEmpty()).toArray(String[]::new);
        if (java.util.Arrays.asList(allowedOrigins).contains("*")) {
            throw new IllegalArgumentException("飞书项目接口必须配置具体的 Origin");
        }
        this.auth = auth;
        this.lab = environment.acceptsProfiles(Profiles.of("team-lab"));
    }
    @Override public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**").allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "OPTIONS")
                .allowedHeaders("Content-Type", "DEMO-PLUGIN-TOKEN")
                .allowCredentials(false).maxAge(3600);
    }
    @Override public void addInterceptors(InterceptorRegistry registry) {
        var registration = registry.addInterceptor(auth).addPathPatterns("/api/**");
        if (lab) registration.excludePathPatterns("/api/team/**");
    }
}
