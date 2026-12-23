package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Position;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PositionRepository extends MongoRepository<Position, String> {
    Optional<Position> findFirstByTrajetIdAndUtilisateurId(Long trajetId, String utilisateurId);
    List<Position> findByTrajetIdAndExpireAtAfter(Long trajetId, LocalDateTime now);
}