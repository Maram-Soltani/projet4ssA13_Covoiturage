package org.example.reservation.services;

import feign.FeignException;
import lombok.AllArgsConstructor;
import org.example.reservation.clients.TrajetClient;
import org.example.reservation.clients.PaiementClient;
import org.example.reservation.clients.UtilisateurClient;
import org.example.reservation.dto.UtilisateurDto;
import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.dto.ReservationRequest;
import org.example.reservation.dto.TrajetDto;
import java.math.BigDecimal;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.example.reservation.dto.RemboursementRequest;
import org.example.reservation.entities.Annulation;
import org.example.reservation.entities.HistoriqueStatut;
import org.example.reservation.entities.Reservation;
import org.example.reservation.entities.enums.StatutReservation;
import org.example.reservation.repositories.ReservationRepository;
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
        return reservationRepository.save(r);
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

        // 3. Vérifier que l'utilisateur existe et est actif
        UtilisateurDto utilisateur;
        try {
            utilisateur = utilisateurClient.getUtilisateur(r.getPassagerId());
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Utilisateur introuvable"
            );
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Service Utilisateur indisponible"
            );
        }

        if (!utilisateur.actif()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Utilisateur inactif"
            );
        }

        // 4. Vérifier la disponibilité des places
        verifierDisponibilite(r.getTrajetId(), r.getNbPlaces());

        // 5. Réserver les places dans Trajet Service
        try {
            trajetClient.reserverPlaces(r.getTrajetId(), r.getNbPlaces());
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible de réserver les places dans Trajet Service"
            );
        }

        // 6. Confirmer la réservation
        r.setStatut(CONFIRMEE);
        tracer(r, EN_ATTENTE, CONFIRMEE, acteurId);

        return reservationRepository.save(r);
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
    @Transactional
    public Reservation annulerReservation(
            long idReservation,
            AnnulationRequest request) {

        Reservation r = consulterReservationById(idReservation);

        if (r.getStatut() != EN_ATTENTE && r.getStatut() != CONFIRMEE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Impossible d'annuler une réservation " + r.getStatut()
            );
        }

        // 1. Calcul du pourcentage
        int pourcentage = (r.getStatut() == EN_ATTENTE) ? 100 : 50;

        // 2. Enregistrer l'annulation
        Annulation a = new Annulation();
        a.setAnnuleePar(request.annuleePar());
        a.setMotif(request.motif());
        a.setPourcentageRemboursement(pourcentage);

        r.setAnnulation(a);

        StatutReservation ancien = r.getStatut();
        r.setStatut(ANNULEE);

        tracer(r, ancien, ANNULEE, request.annuleePar());

        // 3. Appel au microservice Paiement
        try {
            paiementClient.rembourser(r.getId());

        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Erreur lors du remboursement via Paiement Service"
            );
        }

        return reservationRepository.save(r);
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
}