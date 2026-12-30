package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.TrajetGateway;
import com.esprit.message_service.clients.UtilisateurGateway;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Message;
import com.esprit.message_service.entities.Participant;
import com.esprit.message_service.enums.RoleParticipant;
import com.esprit.message_service.enums.StatutConversation;
import com.esprit.message_service.enums.StatutMessage;
import com.esprit.message_service.enums.TypeConversation;
import com.esprit.message_service.repositories.BlocageRepository;
import com.esprit.message_service.repositories.ConversationRepository;
import com.esprit.message_service.repositories.MessageRepository;
import com.esprit.message_service.repositories.ParticipantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations") @RequiredArgsConstructor
public class ConversationController {
    private static final LocalDateTime EPOCH = LocalDateTime.of(1970, 1, 1, 0, 0);

    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final MessageRepository messages;
    private final BlocageRepository blocages;
    private final TrajetGateway trajets;
    private final UtilisateurGateway utilisateurs;

    /** Une ligne de la liste "mes conversations". */
    public record ConversationSummary(Conversation conversation, long unread, boolean enSourdine) {}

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
    public Conversation create(@RequestBody Conversation c) {
        if (c.getType() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "type obligatoire");
        c.setId(null);
        return conversations.save(c);
    }

    /** Toutes les conversations (utilise par le service Trajet : ne pas changer le format). */
    @GetMapping
    public List<Conversation> all() { return conversations.findAll(); }

    /** Mes conversations : seulement celles ou je suis encore, avec le nombre de messages non lus. */
    @GetMapping("/mine")
    public List<ConversationSummary> mine(@RequestParam String utilisateurId) {
        List<ConversationSummary> result = new ArrayList<>();
        for (Participant p : participants.findByUtilisateurId(utilisateurId)) {
            if (p.getDateSortie() != null) continue;
            Conversation c = conversations.findById(p.getConversationId()).orElse(null);
            if (c == null) continue;
            long unread = messages.countByConversationIdAndSupprimeFalseAndExpediteurIdNotAndDateEnvoiAfter(
                    c.getId(), utilisateurId, lastReadDate(p));
            result.add(new ConversationSummary(c, unread, p.isEnSourdine()));
        }
        result.sort(Comparator.comparing((ConversationSummary s) -> s.conversation().getDernierMessageAt(),
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    @GetMapping("/{id}")
    public Conversation get(@PathVariable String id) {
        return conversations.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation introuvable"));
    }

    @PostMapping("/{id}/participants") @ResponseStatus(HttpStatus.CREATED)
    public Participant addParticipant(@PathVariable String id, @RequestBody Participant p) {
        get(id);
        if (p.getUtilisateurId() == null || p.getUtilisateurId().isBlank() || p.getRole() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "utilisateurId et role sont obligatoires");
        utilisateurs.requireUser(p.getUtilisateurId());
        if (participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(id, p.getUtilisateurId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Deja participant");
        p.setId(null);
        p.setConversationId(id);
        return participants.save(p);
    }

    @GetMapping("/{id}/participants")
    public List<Participant> participants(@PathVariable String id) {
        return participants.findByConversationId(id);
    }

    /** Marque la conversation comme lue pour {utilisateurId} : messages des autres -> LU + dernier message lu. */
    @PatchMapping("/{id}/read")
    public Map<String, Object> markRead(@PathVariable String id, @RequestParam String utilisateurId) {
        get(id);
        Participant me = activeParticipant(id, utilisateurId);
        List<Message> all = messages.findByConversationIdAndSupprimeFalseOrderByDateEnvoiAsc(id);
        List<Message> toUpdate = new ArrayList<>();
        for (Message m : all) {
            if (!utilisateurId.equals(m.getExpediteurId()) && m.getStatut() != StatutMessage.LU) {
                m.setStatut(StatutMessage.LU);
                toUpdate.add(m);
            }
        }
        messages.saveAll(toUpdate);
        if (!all.isEmpty()) {
            me.setDernierMessageLuId(all.get(all.size() - 1).getId());
            participants.save(me);
        }
        return Map.of("conversationId", id, "messagesMarkedRead", toUpdate.size());
    }

    /** Couper / remettre les notifications d'une conversation. */
    @PatchMapping("/{id}/mute")
    public Participant mute(@PathVariable String id, @RequestParam String utilisateurId,
                            @RequestParam(defaultValue = "true") boolean sourdine) {
        get(id);
        Participant me = activeParticipant(id, utilisateurId);
        me.setEnSourdine(sourdine);
        return participants.save(me);
    }

    private Participant activeParticipant(String conversationId, String utilisateurId) {
        return participants.findFirstByConversationIdAndUtilisateurIdAndDateSortieIsNull(conversationId, utilisateurId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Vous ne participez pas a cette conversation"));
    }

    private LocalDateTime lastReadDate(Participant p) {
        if (p.getDernierMessageLuId() == null) return EPOCH;
        return messages.findById(p.getDernierMessageLuId()).map(Message::getDateEnvoi).orElse(EPOCH);
    }
}
