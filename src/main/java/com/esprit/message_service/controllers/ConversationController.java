package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.TrajetGateway;
import com.esprit.message_service.clients.UtilisateurGateway;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Participant;
import com.esprit.message_service.enums.RoleParticipant;
import com.esprit.message_service.enums.StatutConversation;
import com.esprit.message_service.enums.TypeConversation;
import com.esprit.message_service.repositories.BlocageRepository;
import com.esprit.message_service.repositories.ConversationRepository;
import com.esprit.message_service.repositories.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/conversations") @RequiredArgsConstructor
public class ConversationController {
    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final BlocageRepository blocages;
    private final TrajetGateway trajets;
    private final UtilisateurGateway utilisateurs;

    @PostMapping("/private-with-driver")
    public ResponseEntity<Conversation> chatWithDriver(@RequestParam Long trajetId, @RequestParam String passagerId) {
        var trajet = trajets.requireTrajet(trajetId);
        if ("TERMINE".equals(trajet.statut()) || "ANNULE".equals(trajet.statut()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trajet termine ou annule");
        String driverId = String.valueOf(trajet.conducteurId());
        if (driverId.equals(passagerId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vous etes le conducteur de ce trajet");
        utilisateurs.requireUser(passagerId);
        utilisateurs.requireUser(driverId);
        if (blocages.existsByBloqueurIdAndBloqueId(driverId, passagerId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Le conducteur vous a bloque");

        for (Participant mine : participants.findByUtilisateurId(passagerId)) {
            Conversation c = conversations.findById(mine.getConversationId()).orElse(null);
            if (c != null && c.getType() == TypeConversation.PRIVEE && c.getStatut() == StatutConversation.ACTIVE
                    && participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(c.getId(), driverId))
                return ResponseEntity.ok(c);
        }

        // trajetId stays empty so Trajet's delay notices don't land in a private chat
        Conversation c = new Conversation();
        c.setType(TypeConversation.PRIVEE);
        c = conversations.save(c);
        join(c.getId(), passagerId, RoleParticipant.PASSAGER);
        join(c.getId(), driverId, RoleParticipant.CONDUCTEUR);
        return ResponseEntity.status(HttpStatus.CREATED).body(c);
    }

    private void join(String conversationId, String userId, RoleParticipant role) {
        Participant p = new Participant();
        p.setConversationId(conversationId);
        p.setUtilisateurId(userId);
        p.setRole(role);
        participants.save(p);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Conversation create(@RequestBody Conversation c) { return conversations.save(c); }

    @GetMapping
    public List<Conversation> all() { return conversations.findAll(); }

    @GetMapping("/{id}")
    public Conversation get(@PathVariable String id) {
        return conversations.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation introuvable"));
    }

    @PostMapping("/{id}/participants") @ResponseStatus(HttpStatus.CREATED)
    public Participant addParticipant(@PathVariable String id, @RequestBody Participant p) {
        p.setConversationId(id);
        return participants.save(p);
    }

    @GetMapping("/{id}/participants")
    public List<Participant> participants(@PathVariable String id) {
        return participants.findByConversationId(id);
    }
}