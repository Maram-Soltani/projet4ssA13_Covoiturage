package com.esprit.message_service.clients;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Component @RequiredArgsConstructor
public class TrajetGateway {
    private final TrajetClient client;
    private final CircuitBreakerFactory<?, ?> breakers;

    public TrajetClient.TrajetDto requireTrajet(Long id) {
        Optional<TrajetClient.TrajetDto> trajet = breakers.create("trajet").run(() -> {
            try {
                return Optional.of(client.get(id));
            } catch (FeignException.NotFound e) {
                return Optional.empty();
            }
        }, error -> {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Trajet indisponible");
        });
        return trajet.orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Trajet introuvable : " + id));
    }
}