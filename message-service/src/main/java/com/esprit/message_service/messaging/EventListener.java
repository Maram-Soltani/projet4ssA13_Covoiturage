package com.esprit.message_service.messaging;

import com.esprit.message_service.clients.TrajetGateway;
import com.esprit.message_service.entities.Conversation;
import com.esprit.message_service.entities.Message;
import com.esprit.message_service.entities.Participant;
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

@Component @RequiredArgsConstructor
public class EventListener {
    private final ConversationRepository conversations;
    private final ParticipantRepository participants;
    private final MessageRepository messages;
    private final TrajetGateway trajets;

    @Value("${chat.archive-delay:48h}")
    private Duration archiveDelay;

    @RabbitListener(queues = "message.reservation.confirmed")
    public void reservationConfirmed(org.springframework.amqp.core.Message message) {
        Map<String, Object> event = read(message);
        Long trajetId = ((Number) event.get("trajetId")).longValue();
        String passagerId = String.valueOf(event.get("passagerId"));

        Conversation group = conversations.findFirstByTrajetIdAndType(String.valueOf(trajetId), TypeConversation.GROUPE_TRAJET)
                .orElseGet(() -> createGroup(trajetId));
        if (join(group.getId(), passagerId, RoleParticipant.PASSAGER))
            system(group, "Utilisateur " + passagerId + " a rejoint le groupe");
    }

    @RabbitListener(queues = "message.reservation.cancelled")
    public void reservationCancelled(org.springframework.amqp.core.Message message) {
        Map<String, Object> event = read(message);
        String trajetId = String.valueOf(event.get("trajetId"));
        String passagerId = String.valueOf(event.get("passagerId"));

        conversations.findFirstByTrajetIdAndType(trajetId, TypeConversation.GROUPE_TRAJET).ifPresent(group -> {
            boolean left = false;
            for (Participant p : participants.findByConversationId(group.getId())) {
                if (passagerId.equals(p.getUtilisateurId()) && p.getDateSortie() == null) {
                    p.setDateSortie(LocalDateTime.now());
                    participants.save(p);
                    left = true;
                }
            }
            if (left) system(group, "Utilisateur " + passagerId + " a quitte le groupe");
        });
    }

    @RabbitListener(queues = "message.trajet.finished")
    public void trajetFinished(org.springframework.amqp.core.Message message) {
        String trajetId = String.valueOf(read(message).get("trajetId"));
        conversations.findFirstByTrajetIdAndType(trajetId, TypeConversation.GROUPE_TRAJET).ifPresent(group -> {
            group.setDateArchivage(LocalDateTime.now().plus(archiveDelay));
            conversations.save(group);
            system(group, "Trajet termine : cette conversation sera archivee dans " + describe(archiveDelay));
        });
    }

    @Scheduled(fixedDelay = 30000)
    public void archiveDueChats() {
        LocalDateTime now = LocalDateTime.now();
        conversations.findAll().stream()
                .filter(c -> c.getDateArchivage() != null && c.getDateArchivage().isBefore(now)
                        && c.getStatut() != StatutConversation.ARCHIVEE)
                .forEach(c -> {
                    c.setStatut(StatutConversation.ARCHIVEE);
                    conversations.save(c);
                });
    }

    private Conversation createGroup(Long trajetId) {
        var trajet = trajets.requireTrajet(trajetId);
        Conversation c = new Conversation();
        c.setType(TypeConversation.GROUPE_TRAJET);
        c.setTitre("Trajet " + trajetId);
        c.setTrajetId(String.valueOf(trajetId));
        c = conversations.save(c);
        join(c.getId(), String.valueOf(trajet.conducteurId()), RoleParticipant.CONDUCTEUR);
        system(c, "Le groupe du trajet " + trajetId + " a ete cree");
        return c;
    }

    /** @return true si la personne vient de rejoindre (false si elle etait deja dans le groupe) */
    private boolean join(String conversationId, String userId, RoleParticipant role) {
        if (participants.existsByConversationIdAndUtilisateurIdAndDateSortieIsNull(conversationId, userId)) return false;
        Participant p = new Participant();
        p.setConversationId(conversationId);
        p.setUtilisateurId(userId);
        p.setRole(role);
        participants.save(p);
        return true;
    }

    /** Message automatique (type SYSTEME, sans expediteur), comme dans le diagramme de classes. */
    private void system(Conversation c, String text) {
        Message m = new Message();
        m.setConversationId(c.getId());
        m.setType(TypeMessage.SYSTEME);
        m.setExpediteurId(null);
        m.setContenu(text);
        Message saved = messages.save(m);
        c.setDernierMessageAt(saved.getDateEnvoi());
        conversations.save(c);
    }

    private String describe(Duration d) {
        long min = d.toMinutes();
        return (min >= 60 && min % 60 == 0) ? (min / 60) + " h" : min + " min";
    }

    private Map<String, Object> read(org.springframework.amqp.core.Message message) {
        return JsonParserFactory.getJsonParser()
                .parseMap(new String(message.getBody(), StandardCharsets.UTF_8));
    }
}
