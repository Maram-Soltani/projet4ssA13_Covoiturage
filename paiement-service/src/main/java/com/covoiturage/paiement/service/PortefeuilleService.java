package com.covoiturage.paiement.service;

import com.covoiturage.paiement.entity.*;
import com.covoiturage.paiement.exception.*;
import com.covoiturage.paiement.repository.*;
import com.covoiturage.paiement.client.ReservationClient;
import com.covoiturage.paiement.client.TrajetClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PortefeuilleService {

    private final PortefeuilleRepository portefeuilleRepo;
    private final TransactionRepository transactionRepo;
    private final ReservationClient reservationClient;
    private final TrajetClient trajetClient;

    /** Crée le portefeuille à la première utilisation (ex. à UtilisateurInscrit). */
    @Transactional
    public Portefeuille getOuCreer(Long utilisateurId) {
        return portefeuilleRepo.findByUtilisateurId(utilisateurId).orElseGet(() -> {
            Portefeuille p = new Portefeuille();
            p.setUtilisateurId(utilisateurId);
            return portefeuilleRepo.save(p);
        });
    }

    public Portefeuille consulter(Long utilisateurId) {
        return portefeuilleRepo.findByUtilisateurId(utilisateurId)
                .orElseThrow(() -> new RessourceIntrouvableException("Portefeuille introuvable pour l'utilisateur " + utilisateurId));
    }

    @Transactional
    public Transaction recharger(Long utilisateurId, BigDecimal montant) {
        Portefeuille p = getOuCreer(utilisateurId);
        p.setSolde(p.getSolde().add(montant));
        return creerTransaction(p, TypeTransaction.RECHARGE, montant, StatutTransaction.VALIDEE, null);
    }

    public List<Transaction> historique(Long utilisateurId) {
        return transactionRepo.findByPortefeuilleIdOrderByDateDesc(consulter(utilisateurId).getId());
    }

    /** Appelé par Réservation : bloque le montant. Idempotent sur reservationId. */
    @Transactional
    public Transaction bloquer(Long reservationId, Long passagerId, BigDecimal montant) {
        // Sync 1 (Reservation) : passager et montant doivent correspondre
        var r = reservationClient.consulter(reservationId);
        if (!passagerId.equals(r.passagerId()) || r.montantTotal() == null
                || montant.compareTo(r.montantTotal()) != 0)
            throw new IllegalArgumentException("Passager ou montant différent de la réservation");

        var existante = transactionRepo.findByReservationIdAndType(reservationId, TypeTransaction.PAIEMENT);
        if (existante.isPresent()) return existante.get();

        Portefeuille p = consulter(passagerId);
        if (p.getSolde().compareTo(montant) < 0)
            throw new SoldeInsuffisantException("Solde insuffisant pour bloquer " + montant);

        p.setSolde(p.getSolde().subtract(montant));
        p.setMontantBloque(p.getMontantBloque().add(montant));
        return creerTransaction(p, TypeTransaction.PAIEMENT, montant, StatutTransaction.EN_ATTENTE, reservationId);
    }

    /** Sync 2 (Reservation) : rembourse si la réservation est annulée ou refusée. */
    @Transactional
    public Transaction rembourser(Long reservationId) {

        // 1. Vérifier la réservation
        var r = reservationClient.consulter(reservationId);

        if (!"ANNULEE".equals(r.statut())
                && !"REFUSEE".equals(r.statut())) {
            throw new IllegalArgumentException(
                    "Réservation non annulée : " + r.statut()
            );
        }

        // 2. Récupérer le paiement en attente
        Transaction paiement = paiementEnAttente(reservationId);

        Portefeuille p = paiement.getPortefeuille();

        BigDecimal montantPaye = paiement.getMontant();

        // 3. Récupérer le montant exact du remboursement
        if (r.annulation() == null ||
                r.annulation().montantRembourse() == null) {
            throw new IllegalArgumentException(
                    "Montant de remboursement introuvable"
            );
        }

        BigDecimal montantRembourse =
                r.annulation().montantRembourse();

        if (montantRembourse.compareTo(BigDecimal.ZERO) < 0 ||
                montantRembourse.compareTo(montantPaye) > 0) {
            throw new IllegalArgumentException(
                    "Montant de remboursement invalide"
            );
        }

        // 4. Libérer le montant bloqué
        if (p.getMontantBloque().compareTo(montantPaye) < 0) {
            throw new IllegalStateException(
                    "Montant bloqué insuffisant"
            );
        }

        p.setMontantBloque(
                p.getMontantBloque().subtract(montantPaye)
        );

        // 5. Rembourser le passager
        p.setSolde(
                p.getSolde().add(montantRembourse)
        );

        // 6. Marquer le paiement initial comme traité
        paiement.setStatut(StatutTransaction.ECHOUEE);

        portefeuilleRepo.save(p);
        transactionRepo.save(paiement);

        // 7. Enregistrer le remboursement
        Transaction remboursement = creerTransaction(
                p,
                TypeTransaction.REMBOURSEMENT,
                montantRembourse,
                StatutTransaction.VALIDEE,
                reservationId
        );

        // 8. Enregistrer les frais d'annulation
        BigDecimal frais = montantPaye.subtract(montantRembourse);

        if (frais.compareTo(BigDecimal.ZERO) > 0) {
            creerTransaction(
                    p,
                    TypeTransaction.FRAIS_ANNULATION,
                    frais,
                    StatutTransaction.VALIDEE,
                    reservationId
            );
        }

        return remboursement;
    }

    /** Sync 3 (Reservation + Trajet) : paie le conducteur, commission 10 %. */
    @Transactional
    public Transaction regler(Long reservationId) {
        var r = reservationClient.consulter(reservationId);
        var t = trajetClient.consulter(r.trajetId());
        if (!"TERMINEE".equals(r.statut()) || !"TERMINE".equals(t.statut()))
            throw new IllegalArgumentException("Réservation et trajet doivent être terminés");

        Transaction paiement = paiementEnAttente(reservationId);
        Portefeuille passager = paiement.getPortefeuille();
        passager.setMontantBloque(passager.getMontantBloque().subtract(paiement.getMontant()));
        paiement.setStatut(StatutTransaction.VALIDEE);
        portefeuilleRepo.save(passager);

        BigDecimal commission = paiement.getMontant().multiply(new BigDecimal("0.10"));
        Portefeuille conducteur = getOuCreer(t.conducteurId());
        conducteur.setSolde(conducteur.getSolde().add(paiement.getMontant().subtract(commission)));
        creerTransaction(conducteur, TypeTransaction.COMMISSION, commission,
                StatutTransaction.VALIDEE, reservationId);
        return creerTransaction(conducteur, TypeTransaction.GAIN_CONDUCTEUR,
                paiement.getMontant().subtract(commission), StatutTransaction.VALIDEE, reservationId);
    }

    private Transaction paiementEnAttente(Long reservationId) {
        Transaction t = transactionRepo.findByReservationIdAndType(reservationId, TypeTransaction.PAIEMENT)
                .orElseThrow(() -> new RessourceIntrouvableException("Aucun paiement pour cette réservation"));
        if (t.getStatut() != StatutTransaction.EN_ATTENTE)
            throw new IllegalArgumentException("Paiement déjà traité : " + t.getStatut());
        return t;
    }

    private Transaction creerTransaction(Portefeuille p, TypeTransaction type, BigDecimal montant,
                                         StatutTransaction statut, Long reservationId) {
        Transaction t = new Transaction();
        t.setPortefeuille(p);
        t.setType(type);
        t.setMontant(montant);
        t.setStatut(statut);
        t.setReservationId(reservationId);
        portefeuilleRepo.save(p);
        return transactionRepo.save(t);
    }
}

