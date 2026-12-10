package com.lhs.helperchange.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${helper.docs.path:helper/docs/guide}")
    private String docsBasePath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /image/** → helper/docs/public/image/
        String imagePath = Paths.get(docsBasePath).toAbsolutePath().getParent()
                .resolve("public/image").toUri().toString();
        if (!imagePath.endsWith("/")) {
            imagePath = imagePath + "/";
        }
        System.out.println("[WebConfig] Image resource location: " + imagePath);
        registry.addResourceHandler("/image/**")
                .addResourceLocations(imagePath);

        // /public-files/** → helper/docs/public/  (for preview access to logo.png etc.)
        String publicPath = Paths.get(docsBasePath).toAbsolutePath().getParent()
                .resolve("public").toUri().toString();
        if (!publicPath.endsWith("/")) {
            publicPath = publicPath + "/";
        }
        System.out.println("[WebConfig] Public files location: " + publicPath);
        registry.addResourceHandler("/public-files/**")
                .addResourceLocations(publicPath);
    }
}
