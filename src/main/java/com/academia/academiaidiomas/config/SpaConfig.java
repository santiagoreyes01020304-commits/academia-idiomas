package com.academia.academiaidiomas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * Sirve la aplicación Angular compilada (classpath:/static) desde el mismo servidor.
 * Las rutas del frontend que no corresponden a un archivo (por ejemplo /dashboard)
 * devuelven index.html para que el enrutador de Angular las resuelva.
 * En el equipo de desarrollo no hay index.html en static, así que no cambia nada.
 */
@Configuration
public class SpaConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String ruta, Resource ubicacion) throws IOException {
                        Resource recurso = ubicacion.createRelative(ruta);
                        if (recurso.exists() && recurso.isReadable()) return recurso;
                        if (ruta.startsWith("api/") || ruta.contains(".")) return null;
                        Resource indice = new ClassPathResource("/static/index.html");
                        return indice.exists() ? indice : null;
                    }
                });
    }
}
