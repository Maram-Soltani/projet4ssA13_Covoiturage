package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.UtilisateurGateway;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Message;
import com.esprit.message_service.enums.StatutConversation;
import com.esprit.message_service.enums.StatutMessage;
import com.esprit.message_service.enums.TypeConversation;
import com.esprit.message_service.enums.TypeMessage;
import com.esprit.message_service.repositories.BlocageRepository;
import com.esprit.message_service.repositories.ConversationRepository;
import com.esprit.message_service.repositories.MessageRepository;
import com.esprit.message_service.repositories.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages") @RequiredArgsConstructor
public class MessageController {
    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final BlocageRepository blocages;
    private final UtilisateurGateway utilisateurs;
    @Value("${server.port}") private String port;

    @GetMapping("/instance")
    public Map<String, String> instance() { return Map.of("service", "message-service", "port", port); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Message send(@RequestBody Message body) {
        String sender = body.getExpediteurId();
        if (sender == null || sender.isBlank() || body.getConversationId() == null)
            throw error(HttpStatus.BAD_REQUEST, "conversationId et expediteurId sont obligatoires");
        if (body.getType() == TypeMessage.SYSTEME)
            throw error(HttpStatus.BAD_REQUEST, "Type reserve au systeme");
        boolean noText = body.getContenu() == null || body.getContenu().isBlank();
        boolean noFile = body.getPiecesJointes() == null || body.getPiecesJointes().isEmpty();
        if (noText && (body.getType() == TypeMessage.TEXTE || noFile))
            throw error(HttpStatus.BAD_REQUEST, "Message vide");

        Conversation c = conversations.findById(body.getConversationId())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Conversation introuvable"));
        if (c.getStatut() == StatutConversation.ARCHIVEE)
            throw error(HttpStatus.CONFLICT, "Conversation archivee");
        utilisateurs.requireUser(sender);
        if (!participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(c.getId(), sender))
            throw error(HttpStatus.FORBIDDEN, "Vous ne participez pas a cette conversation");
        if (c.getType() == TypeConversation.PRIVEE && participants.findByConversationId(c.getId()).stream()
                .anyMatch(p -> blocages.existsByBloqueurIdAndBloqueId(p.getUtilisateurId(), sender)))
            throw error(HttpStatus.FORBIDDEN, "Vous etes bloque par ce destinataire");

        Message m = new Message();
        m.setConversationId(c.getId());
        m.setExpediteurId(sender);
        m.setType(body.getType());
        m.setContenu(body.getContenu());
        m.setRepondAId(body.getRepondAId());
        m.setPiecesJointes(body.getPiecesJointes());
        Message saved = messages.save(m);
        c.setDernierMessageAt(saved.getDateEnvoi());
        conversations.save(c);
        return saved;
    }

    @GetMapping("/conversation/{cid}")
    public List<Message> history(@PathVariable String cid) {
        return messages.findByConversationIdAndSupprimeFalseOrderByDateEnvoiAsc(cid);
    }

    @GetMapping("/{id}")
    public Message get(@PathVariable String id) { return find(id); }

    @PutMapping("/{id}")
    public Message edit(@PathVariable String id, @RequestBody Message body) {
        Message m = find(id);
        m.setContenu(body.getContenu());
        m.setModifie(true);
        m.setDateModification(LocalDateTime.now());
        return messages.save(m);
    }

    @PatchMapping("/{id}/read")
    public Message markRead(@PathVariable String id) {
        Message m = find(id);
        m.setStatut(StatutMessage.LU);
        return messages.save(m);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        Message m = find(id);
        m.setSupprime(true);
        messages.save(m);
    }

    private ResponseStatusException error(HttpStatus status, String reason) {
        return new ResponseStatusException(status, reason);
    }

    private Message find(String id) {
        return messages.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Message introuvable"));
    }
}