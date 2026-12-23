package com.example.commande_service.clients;

import com.example.commande_service.dto.AnnulationRequest;
import com.example.commande_service.dto.ReservationDto;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class ReservationFallback implements FallbackFactory<ReservationClient> {

    @Override
    public ReservationClient create(Throwable cause) {
        return new ReservationClient() {
            @Override
            public List<ReservationDto> parTrajet(Long trajetId) {
                throw indisponible(cause);
            }
            @Override
            public void annulerParTrajet(Long id, AnnulationRequest request) {
                throw indisponible(cause);
            }
        };
    }

    private ResponseStatusException indisponible(Throwable cause) {
        System.out.println("ERREUR RESERVATION : " + cause);
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service réservation indisponible");
    }
}