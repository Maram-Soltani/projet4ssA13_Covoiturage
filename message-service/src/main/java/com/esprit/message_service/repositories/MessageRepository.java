package com.esprit.message_service.repositories;

import com.esprit.message_service.entities.Message;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    List<Message> findByConversationIdAndSupprimeFalseOrderByDateEnvoiAsc(String conversationId);

    /** Messages non lus : envoyés par quelqu'un d'autre (ou le système) après le dernier message lu. */
    long countByConversationIdAndSupprimeFalseAndExpediteurIdNotAndDateEnvoiAfter(
            String conversationId, String expediteurId, LocalDateTime after);
}
