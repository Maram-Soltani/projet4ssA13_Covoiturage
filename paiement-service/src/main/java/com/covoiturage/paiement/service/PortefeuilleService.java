package com.covoiturage.paiement.service;

import com.covoiturage.paiement.entity.*;
import com.covoiturage.paiement.exception.*;
import com.covoiturage.paiement.repository.*;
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
        var existante = transactionRepo.findByReservationIdAndType(reservationId, TypeTransaction.PAIEMENT);
        if (existante.isPresent()) return existante.get();

        Portefeuille p = consulter(passagerId);
        if (p.getSolde().compareTo(montant) < 0)
            throw new SoldeInsuffisantException("Solde insuffisant pour bloquer " + montant);

        p.setSolde(p.getSolde().subtract(montant));
        p.setMontantBloque(p.getMontantBloque().add(montant));
        return creerTransaction(p, TypeTransaction.PAIEMENT, montant, StatutTransaction.EN_ATTENTE, reservationId);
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
