package com.esprit.message_service.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

// Sends the user's token along with our Feign calls
@Configuration
public class FeignTokenConfig {

    @Bean
    RequestInterceptor tokenInterceptor() {
        return template -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth) {
                template.header("Authorization", "Bearer " + auth.getToken().getTokenValue());
            }
        };
    }
}
