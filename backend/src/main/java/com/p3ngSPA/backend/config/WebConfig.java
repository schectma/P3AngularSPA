package com.p3ngSPA.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override //handles getting listing image resource
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String uploadLocation = Path.of("./uploads/listings")
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        registry.addResourceHandler("/uploads/listings/**")
                .addResourceLocations(uploadLocation);
    }
}
