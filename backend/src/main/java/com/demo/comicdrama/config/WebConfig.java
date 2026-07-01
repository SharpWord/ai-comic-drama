package com.demo.comicdrama.config;

import com.demo.comicdrama.security.CurrentUserIdResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final CurrentUserIdResolver currentUserIdResolver;

    public WebConfig(CurrentUserIdResolver currentUserIdResolver) {
        this.currentUserIdResolver = currentUserIdResolver;
    }

    @Value("${app.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.output-dir:./output}")
    private String outputDir;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // CORS 安全加固：本地开发允许 localhost，生产通过 CORS_ORIGINS 环境变量配置
        String origins = System.getenv().getOrDefault("CORS_ORIGINS", "http://localhost:3000,http://localhost:5173");
        registry.addMapping("/**")
                .allowedOriginPatterns(origins.split(","))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadDir + "/");
        registry.addResourceHandler("/output/**")
                .addResourceLocations("file:" + outputDir + "/");
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserIdResolver);
    }
}
