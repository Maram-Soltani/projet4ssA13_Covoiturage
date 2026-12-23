package com.esprit.message_service.clients;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component @RequiredArgsConstructor
public class ReservationGateway {
    private final ReservationClient client;
    private final CircuitBreakerFactory<?, ?> breakers;

    public boolean isConfirmedPassenger(Long trajetId, String userId) {
        return breakers.create("reservation").run(
                () -> client.byTrajet(trajetId).stream().anyMatch(r ->
                        "CONFIRMEE".equals(r.statut()) && String.valueOf(r.passagerId()).equals(userId)),
                error -> {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Reservation indisponible");
                });
    }
}