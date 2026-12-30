
package tn.esprit.reclamation.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.enums.TypeReclamation;

import tn.esprit.reclamation.client.UtilisateurClient;
import tn.esprit.reclamation.client.TrajetClient;
import tn.esprit.reclamation.client.ReservationClient;
import tn.esprit.reclamation.client.PaiementClient;

import tn.esprit.reclamation.dto.UtilisateurDto;
import tn.esprit.reclamation.dto.TrajetDto;
import tn.esprit.reclamation.dto.ReservationDto;
import tn.esprit.reclamation.dto.PaiementDto;

import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class VerificationService {

    private static final Set<String> ETATS_AUTORISES =
            Set.of("ACTIF", "ACTIVE", "TRUE");

    private static final Set<String> STATUTS_TRAJET =
            Set.of("PLANIFIE", "EN_COURS", "TERMINE", "ANNULE");

    private static final Set<String> STATUTS_PAIEMENT_ECHOUE =
            Set.of("ECHOUEE", "ECHOUE", "ECHEC", "REFUSE", "EN_ATTENTE");

    private final UtilisateurClient utilisateurs;
    private final TrajetClient trajets;
    private final ReservationClient reservations;
    private final PaiementClient paiements;

    // VERIFICATION PRINCIPALE
    public void verifier(Reclamation r) {

        if (r == null) {
            throw refus("La reclamation est obligatoire");
        }

        if (r.getUtilisateurId() == null) {
            throw refus("L'identifiant du passager est obligatoire");
        }

        if (r.getType() == null) {
            throw refus("Le type de reclamation est obligatoire");
        }

        boolean paiement =
                r.getType() == TypeReclamation.PROBLEME_PAIEMENT;

        // F4 : reservation obligatoire
        if (paiement && r.getReservationId() == null) {
            throw refus(
                    "reservationId obligatoire pour un probleme de paiement"
            );
        }

        // VERIFICATION PASSAGER
        verifierCompte(r.getUtilisateurId(), "PASSAGER");

        // VERIFICATION CONDUCTEUR SI RENSEIGNE
        if (r.getConducteurId() != null) {
            verifierCompte(r.getConducteurId(), "CONDUCTEUR");
        }

        ReservationDto reservation = null;

        // VERIFICATION RESERVATION
        if (r.getReservationId() != null) {

            reservation = appeler(
                    () -> reservations.getReservation(r.getReservationId()),
                    "Reservation",
                    "Reservation introuvable"
            );

            if (reservation == null) {
                throw refus("Reservation introuvable");
            }

            if (reservation.utilisateurId() == null
                    || !r.getUtilisateurId().equals(
                    reservation.utilisateurId())) {

                throw refus(
                        "Cette reservation n'appartient pas au passager"
                );
            }

            if (r.getTrajetId() != null
                    && !r.getTrajetId().equals(reservation.trajetId())) {

                throw refus(
                        "La reservation ne correspond pas a ce trajet"
                );
            }
        }

        // VERIFICATION TRAJET
        if (r.getTrajetId() != null) {
            verifierTrajet(r, reservation, paiement);
        }

        // F4 : VERIFICATION PAIEMENT
        if (paiement) {
            verifierPaiement(reservation);
        }
    }

    // VERIFICATION COMPTE UTILISATEUR
    private void verifierCompte(Long id, String roleAttendu) {

        UtilisateurDto u = appeler(
                () -> utilisateurs.getUser(id),
                "Utilisateur",
                "Utilisateur introuvable : " + id
        );

        if (u == null) {
            throw refus("Utilisateur introuvable : " + id);
        }

        String role = normaliser(u.role());

        if (!role.equals(roleAttendu)) {
            throw refus(
                    "L'utilisateur " + id
                            + " n'a pas le role " + roleAttendu
            );
        }

        String etat = normaliser(u.etat());

        if (!ETATS_AUTORISES.contains(etat)) {
            throw refus("Le compte " + id + " n'est pas actif");
        }
    }

    // VERIFICATION TRAJET
    private void verifierTrajet(
            Reclamation r,
            ReservationDto reservation,
            boolean paiement) {

        TrajetDto t = appeler(
                () -> trajets.getTrajet(r.getTrajetId()),
                "Trajet",
                "Trajet introuvable"
        );

        if (t == null) {
            throw refus("Trajet introuvable");
        }

        if (r.getConducteurId() != null
                && !r.getConducteurId().equals(t.conducteurId())) {

            throw refus("Ce trajet n'est pas celui du conducteur");
        }

        boolean participe;

        if (t.passagerIds() != null) {
            participe = t.passagerIds().contains(r.getUtilisateurId());
        } else {
            participe = reservation != null
                    && reservation.utilisateurId() != null
                    && reservation.trajetId() != null
                    && reservation.utilisateurId().equals(
                    r.getUtilisateurId())
                    && reservation.trajetId().equals(r.getTrajetId());
        }

        if (!participe) {
            throw refus(
                    "Le passager n'a pas participe a ce trajet"
            );
        }

        if (paiement) {
            return;
        }

        String statut = normaliser(t.statut());

        if (!STATUTS_TRAJET.contains(statut)) {
            throw refus(
                    "Statut du trajet (" + statut
                            + ") incompatible avec le motif"
            );
        }

        if (r.getType() == TypeReclamation.COMPORTEMENT_CONDUCTEUR
                && !Set.of("EN_COURS", "TERMINE", "ANNULE")
                .contains(statut)) {

            throw refus(
                    "Le statut du trajet est incompatible avec une reclamation "
                            + "de comportement conducteur"
            );
        }
    }

    // F4 : VERIFICATION PAIEMENT
    private void verifierPaiement(ReservationDto reservation) {

        if (reservation == null) {
            throw refus(
                    "Reservation obligatoire pour verifier le paiement"
            );
        }

        if (reservation.utilisateurId() == null
                || reservation.id() == null) {

            throw refus(
                    "Informations de reservation incompletes"
            );
        }

        List<PaiementDto> transactions;

        try {
            transactions = paiements.getTransactionsByUtilisateur(
                    reservation.utilisateurId()
            );

        } catch (FeignException.NotFound e) {
            transactions = List.of();

        } catch (FeignException e) {
            throw indisponible("Paiement");
        }

        if (transactions == null) {
            transactions = List.of();
        }

        transactions = transactions.stream()
                .filter(p -> p != null)
                .filter(p -> p.type() != null
                        && "PAIEMENT".equalsIgnoreCase(p.type()))
                .filter(p -> reservation.id().equals(p.reservationId()))
                .toList();

        if (transactions.isEmpty()) {
            throw refus(
                    "Aucune transaction trouvee pour cette reservation"
            );
        }

        boolean anomalie = transactions.stream().anyMatch(p -> {

            String statut = normaliser(p.statut());

            boolean paiementEchoue =
                    STATUTS_PAIEMENT_ECHOUE.contains(statut);

            boolean montantIncorrect =
                    "VALIDEE".equals(statut)
                            && (p.montant() == null
                            || reservation.montant() == null
                            || p.montant().compareTo(
                            reservation.montant()) != 0);

            return paiementEchoue || montantIncorrect;
        });

        if (!anomalie) {
            throw refus(
                    "Aucun probleme detecte sur le paiement"
            );
        }
    }

    // NORMALISATION
    private String normaliser(String valeur) {
        return valeur == null
                ? ""
                : valeur.trim().toUpperCase(Locale.ROOT);
    }

    // APPEL SECURISE DES MICROSERVICES
    private <T> T appeler(
            Supplier<T> appel,
            String service,
            String introuvable) {

        try {
            return appel.get();

        } catch (FeignException.NotFound e) {
            throw refus(introuvable);

        } catch (FeignException e) {
            throw indisponible(service);
        }
    }

    // SERVICE INDISPONIBLE
    private ResponseStatusException indisponible(String service) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Service " + service + " indisponible"
        );
    }

    // REFUS DE RECLAMATION
    private ResponseStatusException refus(String message) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
