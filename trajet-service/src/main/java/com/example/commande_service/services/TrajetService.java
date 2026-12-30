package com.example.commande_service.services;

import com.example.commande_service.clients.MessageClient;
import com.example.commande_service.clients.ReservationClient;
import com.example.commande_service.clients.UserClient;
import com.example.commande_service.dto.*;
import com.example.commande_service.entities.EtapeTrajet;
import com.example.commande_service.entities.EvenementTraite;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.repositories.EvenementTraiteRepository;
import com.example.commande_service.repositories.TrajetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrajetService {

    private final TrajetRepository trajetRepository;
    private final ReservationClient reservationClient;
    private final MessageClient messageClient;
    private final UserClient userClient;
    private final org.springframework.context.ApplicationEventPublisher events;
    private final EvenementTraiteRepository evenementRepository;
    private final org.springframework.amqp.rabbit.core.RabbitTemplate rabbit;   // ADDED
    @Transactional
    public Trajet ajouter(Trajet trajet) {
        trajet.setId(null);
        trajet.setPlacesRestantes(trajet.getPlacesTotal());
        if (trajet.getEtapes() != null) {
            trajet.getEtapes().forEach(e -> e.setTrajet(trajet));
        }
        return trajetRepository.save(trajet);
    }

    public List<Trajet> lister() {
        return trajetRepository.findAll();
    }

    public Trajet consulter(Long id) {
        return trajetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trajet introuvable : " + id));
    }

    @Transactional
    public Trajet modifier(Long id, Trajet data) {
        Trajet t = consulter(id);
        boolean aDesPassagers = reservationClient.parTrajet(id).stream()
                .anyMatch(r -> "CONFIRMEE".equals(r.statut()));
        if (aDesPassagers) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Modification impossible : des passagers sont confirmés");
        }
        t.setConducteurId(data.getConducteurId());
        t.setVehiculeId(data.getVehiculeId());
        t.setVilleDepart(data.getVilleDepart());
        t.setVilleArrivee(data.getVilleArrivee());
        t.setLatDepart(data.getLatDepart());
        t.setLngDepart(data.getLngDepart());
        t.setLatArrivee(data.getLatArrivee());
        t.setLngArrivee(data.getLngArrivee());
        t.setDateDepart(data.getDateDepart());
        t.setPrixParPlace(data.getPrixParPlace());
        t.setPlacesTotal(data.getPlacesTotal());
        t.setPlacesRestantes(Math.min(t.getPlacesRestantes(), data.getPlacesTotal()));

        t.getEtapes().clear();
        if (data.getEtapes() != null) {
            for (EtapeTrajet e : data.getEtapes()) {
                e.setId(null);
                e.setTrajet(t);
                t.getEtapes().add(e);
            }
        }
        return trajetRepository.save(t);
    }

    public void supprimer(Long id) {
        trajetRepository.delete(consulter(id));
    }

    @Transactional
    public Trajet publier(Long id) {
        Trajet t = consulter(id);
        verifierConducteur(t.getConducteurId());
        t.publier();
        return t;
    }

    @Transactional
    public Trajet reserver(Long id, int places) { Trajet t = consulter(id); t.reserverPlaces(places); return t; }

    @Transactional
    public Trajet liberer(Long id, int places) { Trajet t = consulter(id); t.libererPlaces(places); return t; }

    @Transactional
    public Trajet demarrer(Long id) {
        Trajet t = consulter(id);
        verifierConducteur(t.getConducteurId());   // appel user-service

        boolean aDesPassagers = reservationClient.parTrajet(id).stream()   // appel Réservation
                .anyMatch(r -> "CONFIRMEE".equals(r.statut()));
        if (!aDesPassagers) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Aucun passager confirmé");
        }

        t.demarrer();
        return t;
    }

    @Transactional

    public Trajet terminer(Long id) {
        Trajet t = consulter(id);
        t.terminer();
        events.publishEvent(new TrajetTermineEvent(
                t.getId(), t.getConducteurId(), java.time.LocalDateTime.now()));
        prevenirMessagerie(t.getId());   // ADDED
        return t;
    }

    @Transactional
    public Trajet annuler(Long id) {

        Trajet t = consulter(id);

        if (!"PLANIFIE".equals(String.valueOf(t.getStatut()))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seul un trajet planifié peut être annulé"
            );
        }

        verifierConducteur(t.getConducteurId());

        // Récupérer les réservations de ce trajet
        List<ReservationDto> reservations = reservationClient.parTrajet(id);

        // Annuler chaque réservation
        for (ReservationDto reservation : reservations) {

            if ("CONFIRMEE".equals(reservation.statut())) {

                AnnulationRequest request = new AnnulationRequest();

                request.setAnnuleePar(t.getConducteurId());
                request.setMotif("Annulation du trajet par le conducteur");
                request.setPourcentageRemboursement(100);

                reservationClient.annulerParTrajet(
                        reservation.id(),
                        request
                );
            }
        }

        // Annuler le trajet
        t.annuler();

        return trajetRepository.save(t);
    }

    public Trajet signalerRetard(Long trajetId, int minutes) {
        if (minutes <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Retard invalide");
        }
        Trajet t = consulter(trajetId);
        if (!"PLANIFIE".equals(String.valueOf(t.getStatut()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trajet non planifié");
        }
        boolean aDesPassagers = reservationClient.parTrajet(trajetId).stream()
                .anyMatch(r -> "CONFIRMEE".equals(r.statut()));

        t.setDateDepart(t.getDateDepart().plusMinutes(minutes));
        Trajet enregistre = trajetRepository.save(t);

        if (aDesPassagers) {
            try {
                ConversationDto conv = messageClient.conversations().stream()
                        .filter(c -> String.valueOf(trajetId).equals(c.trajetId())
                                && "ACTIVE".equals(c.statut()))
                        .findFirst()
                        .orElseThrow();
                messageClient.envoyer(new MessageRequest(conv.id(),
                        String.valueOf(t.getConducteurId()),
                        "Retard de " + minutes + " min"));
            } catch (Exception e) {
                // le retard reste enregistré ; à noter dans l'alerte
                System.out.println("Message non envoyé : " + e.getMessage());
            }
        }
        return enregistre;
    }

    private void verifierConducteur(Long conducteurId) {
        if (!userClient.peutConduire(conducteurId).peutConduire()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cet utilisateur ne peut pas conduire");
        }
    }
    @Transactional
    public void appliquerReservation(String type, ReservationEvent e) {
        String cle = type + ":" + e.reservationId();

        // message déjà traité : on ne fait rien
        if (evenementRepository.existsById(cle)) {
            System.out.println("Événement déjà traité : " + cle);
            return;
        }

        trajetRepository.findByIdForUpdate(e.trajetId()).ifPresentOrElse(t -> {
            try {
                if ("CONFIRMEE".equals(type)) {
                    t.reserverPlaces(e.nbPlaces());            // prend les places
                } else if ("CONFIRMEE".equals(e.ancienStatut())) {
                    t.libererPlaces(e.nbPlaces());             // rend les places
                }
                trajetRepository.save(t);
            } catch (IllegalStateException ex) {
                System.out.println("Événement ignoré (" + cle + ") : " + ex.getMessage());
            }
        }, () -> System.out.println("Trajet introuvable pour " + cle));

        evenementRepository.save(new EvenementTraite(cle));
    }

    // ADDED : prévient message-service, seulement après l'enregistrement du trajet
    private void prevenirMessagerie(Long trajetId) {
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            rabbit.send("covoiturage.events", "trajet.finished",
                                    new org.springframework.amqp.core.Message(
                                            ("{\"trajetId\":" + trajetId + "}")
                                                    .getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                            System.out.println(">>> trajet.finished envoyé : " + trajetId);
                        } catch (org.springframework.amqp.AmqpException e) {
                            System.out.println("Événement non envoyé : " + e.getMessage());
                        }
                    }
                });
    }
}