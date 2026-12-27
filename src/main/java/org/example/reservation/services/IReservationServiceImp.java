package org.example.reservation.services;

import feign.FeignException;
import lombok.AllArgsConstructor;
import org.example.reservation.clients.PaiementClient;
import org.example.reservation.clients.TrajetClient;
import org.example.reservation.clients.UtilisateurClient;
import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.dto.ReclamationRequest;
import org.example.reservation.dto.ReservationRequest;
import org.example.reservation.dto.TrajetDto;
import org.example.reservation.dto.UtilisateurDto;
import org.example.reservation.entities.Annulation;
import org.example.reservation.entities.HistoriqueStatut;
import org.example.reservation.entities.Reservation;
import org.example.reservation.entities.enums.StatutReservation;
import org.example.reservation.events.ReservationComplaintRequested;
import org.example.reservation.dto.BlocageRequest;
import org.example.reservation.events.ReservationConfirmed;
import org.example.reservation.events.ReservationCreated;
import org.example.reservation.repositories.ReservationRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.example.reservation.entities.enums.StatutReservation.*;

@Service
@AllArgsConstructor
public class IReservationServiceImp implements IReservationService {

    private final ReservationRepository reservationRepository;
    private final TrajetClient trajetClient;
    private final UtilisateurClient utilisateurClient;
    private final PaiementClient paiementClient;
    private final ApplicationEventPublisher events;
    private final org.springframework.amqp.rabbit.core.RabbitTemplate rabbit;
    private final ReservationAnnulationTxService annulationTxService;
    @Override
    @Transactional
    public Reservation ajouterReservation(ReservationRequest request) {
        valider(request);
        TrajetDto trajet = verifierDisponibilite(request.trajetId(), request.nbPlaces());

        Reservation r = new Reservation();
        r.setTrajetId(request.trajetId());
        r.setPassagerId(request.passagerId());
        r.setNbPlaces(request.nbPlaces());
        r.setPrixUnitaire(trajet.prixParPlace());
        r.setMontantTotal(r.calculerMontant());
        r.setStatut(EN_ATTENTE);

        tracer(r, null, EN_ATTENTE, request.passagerId());
        Reservation saved = reservationRepository.save(r);


        events.publishEvent(ReservationCreated.of(saved));   // fonctionnalité 5 (asynchrone)
        return saved;
    }

    @Override
    @Transactional
    public Reservation modifierReservation(long idReservation, ReservationRequest request) {
        valider(request);
        Reservation r = consulterReservationById(idReservation);

        if (r.getStatut() != EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Seule une réservation EN_ATTENTE peut être modifiée");
        }
        TrajetDto trajet = verifierDisponibilite(r.getTrajetId(), request.nbPlaces());
        r.setNbPlaces(request.nbPlaces());
        r.setPrixUnitaire(trajet.prixParPlace());
        r.setMontantTotal(r.calculerMontant());
        return reservationRepository.save(r);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> consulterReservations() {
        return reservationRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Reservation consulterReservationById(long idReservation) {
        return reservationRepository.findById(idReservation)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Réservation introuvable : " + idReservation));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> consulterReservationsByPassager(long passagerId) {
        return reservationRepository.findByPassagerId(passagerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reservation> consulterReservationsByTrajet(long trajetId) {
        return reservationRepository.findByTrajetId(trajetId);
    }

    @Override
    @Transactional
    public void supprimerReservationById(long idReservation) {
        reservationRepository.delete(consulterReservationById(idReservation));
    }


    @Override
    @Transactional
    public Reservation confirmerReservation(long idReservation, long acteurId) {

        // 1. Récupérer la réservation
        Reservation r = consulterReservationById(idReservation);

        // 2. Vérifier le statut
        if (r.getStatut() != EN_ATTENTE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seule une réservation EN_ATTENTE peut être confirmée"
            );
        }

        // 3. Vérifier l'utilisateur
        UtilisateurDto utilisateur;
        try {
            utilisateur = utilisateurClient.getUtilisateur(r.getPassagerId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Utilisateur introuvable"
            );
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Service Utilisateur indisponible"
            );
        }

        if (!utilisateur.actif()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Utilisateur inactif"
            );
        }

        // 4. Vérifier la disponibilité
        verifierDisponibilite(r.getTrajetId(), r.getNbPlaces());

        // 5. Bloquer le montant (une seule fois)
        try {
            paiementClient.bloquer(new BlocageRequest(
                    r.getId(),
                    r.getPassagerId(),
                    r.getMontantTotal()
            ));
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de bloquer le montant dans Paiement Service"
            );
        }

        // 6. Réserver les places
        try {
            trajetClient.reserverPlaces(r.getTrajetId(), r.getNbPlaces());
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de réserver les places dans Trajet Service"
            );
        }

        // 7. Confirmer
        r.setStatut(CONFIRMEE);
        tracer(r, EN_ATTENTE, CONFIRMEE, acteurId);

        Reservation saved = reservationRepository.save(r);

        events.publishEvent(ReservationConfirmed.of(saved));
        publier("reservation.confirmed", saved);

        return saved;
    }


    @Override
    @Transactional
    public Reservation refuserReservation(long idReservation, long acteurId) {
        return changerStatut(idReservation, EN_ATTENTE, REFUSEE, acteurId);    }

    @Override
    @Transactional
    public Reservation terminerReservation(long idReservation, long acteurId) {
        return changerStatut(idReservation, CONFIRMEE, TERMINEE, acteurId);
    }

    @Override
    public Reservation annulerReservation(
            long idReservation,
            AnnulationRequest request) {

        Reservation r = consulterReservationById(idReservation);

        if (r.getStatut() != EN_ATTENTE
                && r.getStatut() != CONFIRMEE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible d'annuler une réservation " + r.getStatut()
            );
        }

        boolean placesReservees = r.getStatut() == CONFIRMEE;

        // 1. Libérer les places si réservation confirmée
        if (placesReservees) {
            try {
                trajetClient.libererPlaces(
                        r.getTrajetId(),
                        r.getNbPlaces()
                );
            } catch (FeignException e) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Erreur Trajet Service: HTTP "
                                + e.status()
                                + " - "
                                + e.contentUTF8()
                );
            }
        }

        // 2. Enregistrer l'annulation et committer
        Reservation annulee =
                annulationTxService.enregistrerAnnulation(
                        idReservation,
                        request
                );

        // 3. Rembourser uniquement si réservation confirmée
        if (placesReservees) {
            try {
                paiementClient.rembourser(idReservation);
            } catch (FeignException e) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Réservation annulée mais remboursement à réessayer"
                );
            }
        }

        return annulee;
    }

    @Override
    @Transactional(readOnly = true)
    public void signalerReclamation(long idReservation, ReclamationRequest request) {
        Reservation r = consulterReservationById(idReservation);
        if (request.passagerId() == null || !request.passagerId().equals(r.getPassagerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul le passager de la réservation peut faire une réclamation");
        }
        if (request.motif() == null || request.motif().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Motif obligatoire");
        }
        events.publishEvent(ReservationComplaintRequested.of(r, request.motif(), request.description())); // fonctionnalité 7 (asynchrone)
    }

    // ---------- méthodes privées ----------
    private Reservation changerStatut(long id, StatutReservation attendu,
                                      StatutReservation cible, long acteurId) {
        Reservation r = consulterReservationById(id);
        if (r.getStatut() != attendu) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transition impossible : " + r.getStatut() + " -> " + cible);
        }
        r.setStatut(cible);
        tracer(r, attendu, cible, acteurId);
        return reservationRepository.save(r);
    }

    private TrajetDto verifierDisponibilite(Long trajetId, int nbPlaces) {
        TrajetDto trajet;
        try {
            trajet = trajetClient.getTrajet(trajetId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Trajet introuvable : " + trajetId);
        } catch (FeignException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service Trajet indisponible");
        }
        if (!"PLANIFIE".equals(trajet.statut())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trajet non réservable");
        }
        if (trajet.placesRestantes() < nbPlaces) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Places insuffisantes");
        }
        return trajet;
    }

    private void tracer(Reservation r, StatutReservation ancien,
                        StatutReservation nouveau, Long acteurId) {
        HistoriqueStatut h = new HistoriqueStatut();
        h.setAncienStatut(ancien);
        h.setNouveauStatut(nouveau);
        h.setActeurId(acteurId);
        r.ajouterHistorique(h);
    }

    private void valider(ReservationRequest req) {
        if (req.trajetId() == null || req.passagerId() == null
                || req.nbPlaces() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Données de réservation invalides");
        }
    }

    // sends the event only after the booking is really saved
    private void publier(String cle, Reservation r) {
        String json = "{\"trajetId\":" + r.getTrajetId() + ",\"passagerId\":" + r.getPassagerId() + "}";
        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            rabbit.send("covoiturage.events", cle, new org.springframework.amqp.core.Message(
                                    json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        } catch (org.springframework.amqp.AmqpException e) {
                            System.err.println("Event not sent: " + cle + " " + e.getMessage());
                        }
                    }
                });
    }

}