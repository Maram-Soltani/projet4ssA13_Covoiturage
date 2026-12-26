package com.esprit.message_service.messaging;

import com.esprit.message_service.clients.TrajetGateway;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Participant;
import com.esprit.message_service.entities.Message;
import com.esprit.message_service.enums.RoleParticipant;
import com.esprit.message_service.enums.StatutConversation;
import com.esprit.message_service.enums.TypeConversation;
import com.esprit.message_service.enums.TypeMessage;
import com.esprit.message_service.repositories.ConversationRepository;
import com.esprit.message_service.repositories.MessageRepository;
import com.esprit.message_service.repositories.ParticipantRepository;

import lombok.RequiredArgsConstructor;


import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class EventListener {

    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final MessageRepository messages;
    private final TrajetGateway trajets;

    @Value("${chat.archive-delay:48h}")
    private Duration archiveDelay;

    @Value("${chat.admin-user-id}")
    private String adminUserId;

    // ==================================================
    // F5 : Notification administrateur après création
    // ==================================================

    @RabbitListener(queues = "messagerie.created.queue")
    public void reclamationCreated(org.springframework.amqp.core.Message message) {

        Map<String, Object> event = read(message);

        String passagerId = String.valueOf(event.get("passagerId"));
        String reclamationId = String.valueOf(event.get("reclamationId"));
        String titre = String.valueOf(event.get("titre"));
        String type = String.valueOf(event.get("type"));
        String priorite = String.valueOf(event.get("priorite"));

        Conversation support = getOrCreateSupportConversation(passagerId);

        saveSystemMessage(
                support,
                passagerId,
                "Nouvelle réclamation #" + reclamationId
                        + " | Titre : " + titre
                        + " | Type : " + type
                        + " | Priorité : " + priorite
        );
    }

    // ==================================================
    // F6 : Notification passager après décision
    // ==================================================

    @RabbitListener(queues = "messagerie.decision.queue")
    public void reclamationDecision(org.springframework.amqp.core.Message message) {

        Map<String, Object> event = read(message);

        String passagerId = String.valueOf(event.get("passagerId"));
        String reclamationId = String.valueOf(event.get("reclamationId"));
        String decision = String.valueOf(event.get("decision"));

        Object motif = event.get("motifRejet");

        Conversation support = getOrCreateSupportConversation(passagerId);

        String contenu;

        if ("ACCEPTEE".equalsIgnoreCase(decision)) {

            contenu = "Votre réclamation #" + reclamationId
                    + " a été acceptée.";

        } else {

            contenu = "Votre réclamation #" + reclamationId
                    + " a été rejetée.";

            if (motif != null && !motif.toString().isBlank()) {
                contenu += " Motif : " + motif;
            }
        }

        saveSystemMessage(support, adminUserId, contenu);
    }

    // ==================================================
    // Récupération ou création de conversation SUPPORT
    // ==================================================

    private Conversation getOrCreateSupportConversation(String passagerId) {

        for (Conversation c : conversations.findByType(TypeConversation.SUPPORT)) {

            if (c.getStatut() != StatutConversation.ACTIVE) {
                continue;
            }

            boolean hasPassenger =
                    participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(
                            c.getId(), passagerId);

            boolean hasAdmin =
                    participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(
                            c.getId(), adminUserId);

            if (hasPassenger && hasAdmin) {
                return c;
            }
        }

        Conversation c = new Conversation();
        c.setType(TypeConversation.SUPPORT);
        c.setTitre("Support - Passager " + passagerId);

        c = conversations.save(c);

        join(c.getId(), passagerId, RoleParticipant.PASSAGER);
        join(c.getId(), adminUserId, RoleParticipant.ADMIN);

        return c;
    }

    // ==================================================
    // Ajout participant
    // ==================================================

    private void join(String conversationId, String userId, RoleParticipant role) {

        if (participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(
                conversationId, userId)) {
            return;
        }

        Participant p = new Participant();
        p.setConversationId(conversationId);
        p.setUtilisateurId(userId);
        p.setRole(role);

        participants.save(p);
    }

    // ==================================================
    // Enregistrement message système MongoDB
    // ==================================================

    private void saveSystemMessage(
            Conversation conversation,
            String senderId,
            String contenu) {

        Message notification = new Message();

        notification.setConversationId(conversation.getId());
        notification.setExpediteurId(senderId);
        notification.setType(TypeMessage.SYSTEME);
        notification.setContenu(contenu);

        Message saved = messages.save(notification);

        conversation.setDernierMessageAt(saved.getDateEnvoi());
        conversations.save(conversation);
    }

    // ==================================================
    // Fonctionnalités existantes : réservation confirmée
    // ==================================================

    @RabbitListener(queues = "message.reservation.confirmed")
    public void reservationConfirmed(org.springframework.amqp.core.Message message) {

        Map<String, Object> event = read(message);

        Long trajetId = ((Number) event.get("trajetId")).longValue();
        String passagerId = String.valueOf(event.get("passagerId"));

        Conversation group =
                conversations.findFirstByTrajetIdAndType(
                        String.valueOf(trajetId),
                        TypeConversation.GROUPE_TRAJET
                ).orElseGet(() -> createGroup(trajetId));

        join(group.getId(), passagerId, RoleParticipant.PASSAGER);
    }

    // ==================================================
    // Fonctionnalités existantes : réservation annulée
    // ==================================================

    @RabbitListener(queues = "message.reservation.cancelled")
    public void reservationCancelled(org.springframework.amqp.core.Message message) {

        Map<String, Object> event = read(message);

        String trajetId = String.valueOf(event.get("trajetId"));
        String passagerId = String.valueOf(event.get("passagerId"));

        conversations.findFirstByTrajetIdAndType(
                trajetId,
                TypeConversation.GROUPE_TRAJET
        ).ifPresent(group ->
                participants.findByConversationId(group.getId()).stream()
                        .filter(p -> passagerId.equals(p.getUtilisateurId())
                                && p.getDateSortie() == null)
                        .forEach(p -> {
                            p.setDateSortie(LocalDateTime.now());
                            participants.save(p);
                        })
        );
    }

    // ==================================================
    // Fonctionnalités existantes : trajet terminé
    // ==================================================

    @RabbitListener(queues = "message.trajet.finished")
    public void trajetFinished(org.springframework.amqp.core.Message message) {

        String trajetId = String.valueOf(read(message).get("trajetId"));

        conversations.findFirstByTrajetIdAndType(
                trajetId,
                TypeConversation.GROUPE_TRAJET
        ).ifPresent(group -> {
            group.setDateArchivage(LocalDateTime.now().plus(archiveDelay));
            conversations.save(group);
        });
    }

    // ==================================================
    // Archivage automatique
    // ==================================================

    @Scheduled(fixedDelay = 30000)
    public void archiveDueChats() {

        LocalDateTime now = LocalDateTime.now();

        conversations.findAll().stream()
                .filter(c -> c.getDateArchivage() != null
                        && c.getDateArchivage().isBefore(now)
                        && c.getStatut() != StatutConversation.ARCHIVEE)
                .forEach(c -> {
                    c.setStatut(StatutConversation.ARCHIVEE);
                    conversations.save(c);
                });
    }

    // ==================================================
    // Création conversation groupe trajet
    // ==================================================

    private Conversation createGroup(Long trajetId) {

        var trajet = trajets.requireTrajet(trajetId);

        Conversation c = new Conversation();

        c.setType(TypeConversation.GROUPE_TRAJET);
        c.setTitre("Trajet " + trajetId);
        c.setTrajetId(String.valueOf(trajetId));

        c = conversations.save(c);

        join(
                c.getId(),
                String.valueOf(trajet.conducteurId()),
                RoleParticipant.CONDUCTEUR
        );

        return c;
    }

    // ==================================================
    // Lecture JSON RabbitMQ
    // ==================================================

    private Map<String, Object> read(org.springframework.amqp.core.Message message) {

        return JsonParserFactory.getJsonParser()
                .parseMap(new String(
                        message.getBody(),
                        StandardCharsets.UTF_8
                ));
    }
}