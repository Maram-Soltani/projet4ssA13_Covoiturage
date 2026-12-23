package com.example.commande_service.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AnnulationRequest {
    private Long annuleePar;
    private String motif;
    private int pourcentageRemboursement;
}