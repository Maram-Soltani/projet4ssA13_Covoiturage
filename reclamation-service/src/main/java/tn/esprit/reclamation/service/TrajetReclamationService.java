
package tn.esprit.reclamation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.client.ReservationClient;
import tn.esprit.reclamation.client.TrajetClient;
import tn.esprit.reclamation.client.UtilisateurClient;
import tn.esprit.reclamation.client.PaiementClient;

import tn.esprit.reclamation.dto.ReservationDto;
import tn.esprit.reclamation.dto.TrajetDto;
import tn.esprit.reclamation.dto.UtilisateurDto;
import tn.esprit.reclamation.dto.PaiementDto;
import tn.esprit.reclamation.dto.DossierDto;

import tn.esprit.reclamation.repository.ReclamationRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TrajetReclamationService {

    private final ReservationClient reservations;
    private final TrajetClient trajets;
    private final UtilisateurClient utilisateurs;
    private final PaiementClient paiements;
    private final ReclamationService reclamations;
    private final ReclamationRepository repo;

    // Création d'une réclamation liée à une réservation
    @Transactional
    public Reclamation creer(Reclamation r) {

        if (r.getReservationId() == null) {
            throw refus("reservationId obligatoire");
        }

        ReservationDto res =
                reservations.getReservation(r.getReservationId());

        if (!r.getUtilisateurId().equals(res.utilisateurId())) {
            throw refus(
                    "Cette réservation n'appartient pas à l'utilisateur"
            );
        }

        if (repo.existsByReservationId(res.id())) {
            throw refus(
                    "Une réclamation existe déjà pour cette réservation"
            );
        }

        TrajetDto t = trajets.getTrajet(res.trajetId());

        LocalDateTime maintenant = LocalDateTime.now();

        boolean annule =
                "ANNULE".equalsIgnoreCase(t.statut());

        if (!annule
                && "ANNULEE".equalsIgnoreCase(res.statut())) {
            throw refus("Réservation annulée");
        }

        if ((!annule && !"TERMINE".equalsIgnoreCase(t.statut()))
                || t.dateDepart() == null) {
            throw refus(
                    "Le trajet doit être terminé ou annulé"
            );
        }

        if (t.dateDepart().isBefore(maintenant.minusDays(7))) {
            throw refus(
                    "Délai de réclamation de 7 jours dépassé"
            );
        }

        r.setTrajetId(t.id());

        return reclamations.create(r);
    }

    // Récupération du dossier complet
    public DossierDto dossier(Long id) {

        Reclamation r = reclamations.findById(id);

        UtilisateurDto u =
                utilisateurs.getUser(r.getUtilisateurId());

        ReservationDto res = r.getReservationId() == null
                ? null
                : reservations.getReservation(r.getReservationId());

        Long trajetId = res != null
                ? res.trajetId()
                : r.getTrajetId();

        TrajetDto t = trajetId == null
                ? null
                : trajets.getTrajet(trajetId);

        // Récupérer le paiement lié à la réservation
        PaiementDto p = null;

        if (res != null) {
            try {

                List<PaiementDto> liste =
                        paiements.getTransactionsByUtilisateur(
                                res.utilisateurId()
                        );

                // Filtrer les transactions de cette réservation
                List<PaiementDto> paiementsReservation =
                        liste.stream()
                                .filter(x ->
                                        res.id().equals(x.reservationId())
                                )
                                .filter(x ->
                                        "PAIEMENT".equalsIgnoreCase(x.type())
                                )
                                .toList();

                // Priorité au paiement validé
                p = paiementsReservation.stream()
                        .filter(x ->
                                "VALIDEE".equalsIgnoreCase(x.statut())
                        )
                        .findFirst()
                        .orElse(
                                paiementsReservation.isEmpty()
                                        ? null
                                        : paiementsReservation.get(0)
                        );

            } catch (feign.FeignException.NotFound e) {
                // Aucun paiement trouvé
                p = null;
            }
        }

        boolean annule = t != null
                && "ANNULE".equalsIgnoreCase(t.statut());

        boolean paye = p != null
                && "VALIDEE".equalsIgnoreCase(p.statut());

        int score = 0;

        if (annule) {
            score += 50;
        }

        if (paye) {
            score += 20;
        }

        if (r.getDateCreation() != null
                && r.getDateCreation().isBefore(
                LocalDateTime.now().minusDays(3))) {
            score += 20;
        }

        if (repo.countByUtilisateurId(r.getUtilisateurId()) > 5) {
            score -= 20;
        }

        String priorite = score >= 60
                ? "HAUTE"
                : score >= 30
                ? "MOYENNE"
                : "BASSE";

        String suggestion = annule && paye
                ? "Remboursement recommandé"
                : "Examen manuel";

        return new DossierDto(
                id,
                u,
                res,
                t,
                p,
                score,
                priorite,
                suggestion
        );
    }

    private ResponseStatusException refus(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
