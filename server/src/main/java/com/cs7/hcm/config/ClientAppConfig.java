package com.cs7.hcm.config;

import java.io.IOException;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/** Serves the built Angular app; paths that are not files fall back to index.html for client routing. */
@Configuration(proxyBeanMethods = false)
class ClientAppConfig implements WebMvcConfigurer {

    private final AppProperties properties;

    ClientAppConfig(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String root = Path.of(properties.clientDist()).toAbsolutePath().normalize() + "/";
        registry.addResourceHandler("/**")
                .addResourceLocations(new FileSystemResource(root))
                .setCacheControl(CacheControl.noCache())
                .resourceChain(false)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String path, Resource location) throws IOException {
                        Resource file = super.getResource(path, location);
                        if (file != null || path.equals("api") || path.startsWith("api/")) return file;
                        return super.getResource("index.html", location);
                    }
                });
    }
}
