package com.example.commande_service.clients;

import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class UserClientFallback implements FallbackFactory<UserClient> {
    @Override
    public UserClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conducteur introuvable");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "user-service indisponible");
        };
    }
}