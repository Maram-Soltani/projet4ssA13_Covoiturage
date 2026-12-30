
package tn.esprit.reclamation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.client.PaiementClient;
import tn.esprit.reclamation.dto.PaiementDto;
import tn.esprit.reclamation.entity.*;
import tn.esprit.reclamation.messaging.*;
import tn.esprit.reclamation.repository.DecisionRepository;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RemboursementService {

    private final DecisionService decisions;
    private final DecisionRepository decisionRepo;
    private final PaiementClient paiements;
    private final ReclamationService reclamations;
    private final ApplicationEventPublisher events;

    @Value("${reclamation.resultats-remboursables:REMBOURSEMENT}")
    private List<String> remboursables;

    // Demander un remboursement
    public Decision demander(Long reclamationId, BigDecimal montant) {

        Decision d = decisions.findByReclamation(reclamationId);
        Reclamation r = d.getReclamation();

        if (!remboursables.contains(d.getResultat().name())) {
            throw refus(
                    "La decision ne donne pas droit a un remboursement"
            );
        }

        if ("EN_COURS".equals(d.getStatutRemboursement())
                || "EFFECTUE".equals(d.getStatutRemboursement())) {
            throw refus("Remboursement deja demande");
        }

        if (r.getReservationId() == null) {
            throw refus("Aucune reservation liee");
        }

        // Recuperer les transactions du passager
        List<PaiementDto> transactions =
                paiements.getTransactionsByUtilisateur(
                        r.getUtilisateurId()
                );

        // Garder uniquement les transactions de cette reservation
        List<PaiementDto> liste = transactions.stream()
                .filter(x -> r.getReservationId().equals(x.reservationId()))
                .toList();

        // Verifier si un remboursement a deja ete valide
        boolean dejaRembourse = liste.stream()
                .anyMatch(x ->
                        "REMBOURSEMENT".equalsIgnoreCase(x.type())
                                && "VALIDEE".equalsIgnoreCase(x.statut())
                );

        if (dejaRembourse) {
            throw refus("Paiement deja rembourse");
        }

        // Chercher le paiement initial valide
        PaiementDto p = liste.stream()
                .filter(x ->
                        "PAIEMENT".equalsIgnoreCase(x.type())
                                && "VALIDEE".equalsIgnoreCase(x.statut())
                )
                .findFirst()
                .orElseThrow(() ->
                        refus("Aucun paiement effectue a rembourser")
                );

        // Verifier le montant demande
        if (montant == null
                || montant.signum() <= 0
                || p.montant() == null
                || montant.compareTo(p.montant()) > 0) {

            throw refus(
                    "Montant invalide (paye : " + p.montant() + ")"
            );
        }

        d.setMontantRembourse(montant);
        d.setStatutRemboursement("EN_COURS");

        // Envoyer une demande de remboursement via RabbitMQ
        events.publishEvent(
                new EvenementSortant(
                        "reclamation.remboursement.demande",
                        new RemboursementDemande(
                                d.getIdDecision(),
                                reclamationId,
                                p.id(),
                                montant
                        )
                )
        );

        return decisionRepo.save(d);
    }

    // Traiter le résultat du remboursement
    public void traiterResultat(RemboursementResultat res) {

        Decision d = decisionRepo.findById(res.decisionId())
                .orElse(null);

        // Ignorer les doublons et les décisions supprimées
        if (d == null
                || !"EN_COURS".equals(d.getStatutRemboursement())) {
            return;
        }

        d.setStatutRemboursement(
                res.succes() ? "EFFECTUE" : "ECHEC"
        );

        Reclamation r = d.getReclamation();

        reclamations.changerStatut(
                r.getIdReclamation(),
                r.getStatut(),
                res.succes()
                        ? "Remboursement effectue : "
                        + d.getMontantRembourse()
                        : "Echec du remboursement : " + res.motif()
        );
    }

    private ResponseStatusException refus(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
