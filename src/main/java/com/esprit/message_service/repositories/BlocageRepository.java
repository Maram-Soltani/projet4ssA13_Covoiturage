package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Blocage;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BlocageRepository extends MongoRepository<Blocage, String> {
    boolean existsByBloqueurIdAndBloqueId(String bloqueurId, String bloqueId);
}