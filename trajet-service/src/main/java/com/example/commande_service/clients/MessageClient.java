package com.example.commande_service.clients;

import com.example.commande_service.dto.ConversationDto;
import com.example.commande_service.dto.MessageRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "message-service", fallbackFactory = MessageFallback.class)
public interface MessageClient {

    @PostMapping("/api/messages")
    void envoyer(@RequestBody MessageRequest message);

    @GetMapping("/api/conversations")
    List<ConversationDto> conversations();
}