package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Blocage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BlocageRepository extends MongoRepository<Blocage, String> {
    boolean existsByBloqueurIdAndBloqueId(String bloqueurId, String bloqueId);
    List<Blocage> findByBloqueurId(String bloqueurId);
    Optional<Blocage> findByBloqueurIdAndBloqueId(String bloqueurId, String bloqueId);
}
