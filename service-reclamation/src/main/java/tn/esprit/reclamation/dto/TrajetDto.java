package tn.esprit.reclamation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import java.time.LocalDateTime;
import java.util.List;

public record TrajetDto(
        Long id,
        Long conducteurId,
        String statut,
        LocalDateTime dateDepart,
        @JsonAlias({"passagers", "passagersIds", "participants"})
        List<Long> passagerIds
) {}
