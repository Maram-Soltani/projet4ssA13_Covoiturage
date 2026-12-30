package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.UtilisateurGateway;
import com.esprit.message_service.entities.Blocage;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Message;
import com.esprit.message_service.entities.PieceJointe;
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

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/messages") @RequiredArgsConstructor
public class MessageController {
    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;   // 10 Mo par piece jointe

    private final MessageRepository messages;
    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final BlocageRepository blocages;
    private final UtilisateurGateway utilisateurs;
    @Value("${server.port}") private String port;
    @Value("${chat.edit-window:15m}") private Duration editWindow;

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
        checkAttachments(body.getPiecesJointes());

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

        // reponse a un message : il doit exister et appartenir a la meme conversation
        if (body.getRepondAId() != null) {
            Message cited = messages.findById(body.getRepondAId())
                    .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Message cite introuvable"));
            if (!c.getId().equals(cited.getConversationId()))
                throw error(HttpStatus.BAD_REQUEST, "Le message cite appartient a une autre conversation");
        }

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

    /** Historique reserve aux participants. Les messages des personnes que j'ai bloquees sont masques. */
    @GetMapping("/conversation/{cid}")
    public List<Message> history(@PathVariable String cid, @RequestParam String utilisateurId) {
        conversations.findById(cid).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Conversation introuvable"));
        if (!participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(cid, utilisateurId))
            throw error(HttpStatus.FORBIDDEN, "Vous ne participez pas a cette conversation");
        Set<String> blockedByMe = blocages.findByBloqueurId(utilisateurId).stream()
                .map(Blocage::getBloqueId).collect(Collectors.toSet());
        return messages.findByConversationIdAndSupprimeFalseOrderByDateEnvoiAsc(cid).stream()
                .filter(m -> m.getExpediteurId() == null || !blockedByMe.contains(m.getExpediteurId()))
                .toList();
    }

    @GetMapping("/{id}")
    public Message get(@PathVariable String id) { return find(id); }

    /** Seul l'expediteur peut modifier, dans les 15 minutes (chat.edit-window). */
    @PutMapping("/{id}")
    public Message edit(@PathVariable String id, @RequestParam String utilisateurId, @RequestBody Message body) {
        Message m = find(id);
        if (m.isSupprime())
            throw error(HttpStatus.CONFLICT, "Message supprime");
        if (!utilisateurId.equals(m.getExpediteurId()))
            throw error(HttpStatus.FORBIDDEN, "Seul l'expediteur peut modifier ce message");
        if (body.getContenu() == null || body.getContenu().isBlank())
            throw error(HttpStatus.BAD_REQUEST, "Contenu vide");
        if (Duration.between(m.getDateEnvoi(), LocalDateTime.now()).compareTo(editWindow) > 0)
            throw error(HttpStatus.CONFLICT, "Delai de modification depasse");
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

    /** Suppression pour tous (soft delete). Seul l'expediteur peut supprimer son message. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @RequestParam String utilisateurId) {
        Message m = find(id);
        if (!utilisateurId.equals(m.getExpediteurId()))
            throw error(HttpStatus.FORBIDDEN, "Seul l'expediteur peut supprimer ce message");
        m.setSupprime(true);
        messages.save(m);
    }

    private void checkAttachments(List<PieceJointe> files) {
        if (files == null) return;
        for (PieceJointe f : files) {
            if (f == null || f.getUrl() == null || f.getUrl().isBlank())
                throw error(HttpStatus.BAD_REQUEST, "Chaque piece jointe doit avoir une url");
            if (f.getTaille() < 0 || f.getTaille() > MAX_FILE_SIZE)
                throw error(HttpStatus.PAYLOAD_TOO_LARGE, "Piece jointe trop volumineuse (10 Mo maximum)");
        }
    }

    private ResponseStatusException error(HttpStatus status, String reason) {
        return new ResponseStatusException(status, reason);
    }

    private Message find(String id) {
        return messages.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Message introuvable"));
    }
}
