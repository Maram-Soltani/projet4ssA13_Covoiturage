package com.example.commande_service.clients;

import com.example.commande_service.dto.ConversationDto;
import com.example.commande_service.dto.MessageRequest;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class MessageFallback implements FallbackFactory<MessageClient> {

    @Override
    public MessageClient create(Throwable cause) {
        return new MessageClient() {
            public void envoyer(MessageRequest message) { throw indisponible(); }
            public List<ConversationDto> conversations() { throw indisponible(); }
        };
    }

    private ResponseStatusException indisponible() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service messagerie indisponible");
    }
}