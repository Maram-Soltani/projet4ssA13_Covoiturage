package org.example.reservation.services;

import lombok.AllArgsConstructor;
import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.dto.ReservationRequest;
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

    @Override
    @Transactional
    public Reservation ajouterReservation(ReservationRequest request) {
        valider(request);

        Reservation r = new Reservation();
        r.setTrajetId(request.trajetId());
        r.setPassagerId(request.passagerId());
        r.setNbPlaces(request.nbPlaces());
        r.setPrixUnitaire(request.prixUnitaire());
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
        r.setNbPlaces(request.nbPlaces());
        r.setPrixUnitaire(request.prixUnitaire());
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
        return changerStatut(idReservation, EN_ATTENTE, CONFIRMEE, acteurId);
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
    public Reservation annulerReservation(long idReservation, AnnulationRequest request) {
        Reservation r = consulterReservationById(idReservation);

        if (r.getStatut() != EN_ATTENTE && r.getStatut() != CONFIRMEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Impossible d'annuler une réservation " + r.getStatut());
        }

        Annulation a = new Annulation();
        a.setAnnuleePar(request.annuleePar());
        a.setMotif(request.motif());
        a.setPourcentageRemboursement(r.getStatut() == EN_ATTENTE ? 100 : 50);
        r.setAnnulation(a);

        StatutReservation ancien = r.getStatut();
        r.setStatut(ANNULEE);
        tracer(r, ancien, ANNULEE, request.annuleePar());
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
                || req.prixUnitaire() == null
                || req.nbPlaces() <= 0
                || req.prixUnitaire().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Données de réservation invalides");
        }
    }
}