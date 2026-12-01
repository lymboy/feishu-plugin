package com.example.feishuproject;

import com.example.feishuproject.config.FeishuProjectProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(FeishuProjectProperties.class)
public class FeishuProjectPluginApplication {
    public static void main(String[] args) {
        SpringApplication.run(FeishuProjectPluginApplication.class, args);
    }
}
