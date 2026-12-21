package com.example.commande_service.clients;

import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ReservationFallback implements FallbackFactory<ReservationClient> {

    @Override
    public ReservationClient create(Throwable cause) {
        return trajetId -> {
            System.out.println("ERREUR RESERVATION : " + cause);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Service réservation indisponible");
        };
    }
}