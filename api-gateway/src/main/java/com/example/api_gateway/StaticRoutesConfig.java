package com.example.api_gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Partie 2 - Methode 1 : configuration statique (sans Eureka).
 * Activer avec : --spring.profiles.active=static
 * Penser a commenter les routes du fichier application.yaml pour tester seule cette config.
 */
@Configuration
@Profile("static")
public class StaticRoutesConfig {

    @Bean
    public RouteLocator staticRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("COMMANDE-STATIC", r -> r
                        .path("/trajets/**", "/trajets-recurrents/**", "/alertes/**")
                        .uri("http://localhost:8081"))
                .build();
    }
}
