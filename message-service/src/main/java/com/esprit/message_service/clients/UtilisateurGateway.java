package com.esprit.message_service.clients;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component @RequiredArgsConstructor
public class UtilisateurGateway {
    private final UtilisateurClient client;
    private final CircuitBreakerFactory<?, ?> breakers;

    public void requireUser(String id) {
        boolean found = breakers.create("utilisateur").run(() -> {
            try {
                client.get(id);
                return true;
            } catch (FeignException.NotFound | FeignException.UnprocessableEntity e) {
                return false;
            }
        }, error -> {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Utilisateur indisponible");
        });
        if (!found) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable : " + id);
    }
}