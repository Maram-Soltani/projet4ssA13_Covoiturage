package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Participant;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ParticipantRepository extends MongoRepository<Participant, String> {
    List<Participant> findByConversationId(String conversationId);
    List<Participant> findByUtilisateurId(String utilisateurId);
    boolean existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(String conversationId, String utilisateurId);
    Optional<Participant> findFirstByConversationIdAndUtilisateurIdAndDateSortieIsNull(String conversationId, String utilisateurId);
}
