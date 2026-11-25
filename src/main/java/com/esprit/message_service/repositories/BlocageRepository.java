package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Blocage;
import com.esprit.message_service.entities.Participant;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface BlocageRepository extends MongoRepository<Blocage, String> {
    boolean existsByBloqueurIdAndBloqueId(String bloqueurId, String bloqueId);
    Optional<Participant> findByConversationIdAndUtilisateurId(String conversationId, String utilisateurId);
}

