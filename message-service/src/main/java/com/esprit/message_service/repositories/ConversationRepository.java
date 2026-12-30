package com.esprit.message_service.repositories;

import com.esprit.message_service.enums.TypeConversation;
import com.esprit.message_service.entities.Conversation;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository
        extends MongoRepository<Conversation, String> {

    List<Conversation> findByTrajetId(String trajetId);

    Optional<Conversation> findFirstByTrajetIdAndType(
            String trajetId,
            TypeConversation type
    );

    List<Conversation> findByType(TypeConversation type);
}