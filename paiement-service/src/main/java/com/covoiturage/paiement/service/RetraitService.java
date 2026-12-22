package com.covoiturage.paiement.service;

import com.covoiturage.paiement.entity.*;
import com.covoiturage.paiement.exception.*;
import com.covoiturage.paiement.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RetraitService {

    private final PortefeuilleService portefeuilleService;
    private final PortefeuilleRepository portefeuilleRepo;
    private final RetraitRepository retraitRepo;

    @Transactional
    public Retrait demander(Long conducteurId, BigDecimal montant, String rib) {
        Portefeuille p = portefeuilleService.consulter(conducteurId);
        if (p.getSolde().compareTo(montant) < 0)
            throw new SoldeInsuffisantException("Solde insuffisant pour retirer " + montant);

        p.setSolde(p.getSolde().subtract(montant));
        p.setMontantBloque(p.getMontantBloque().add(montant));
        portefeuilleRepo.save(p);

        Retrait r = new Retrait();
        r.setPortefeuille(p);
        r.setMontant(montant);
        r.setRib(rib);
        return retraitRepo.save(r);
    }

    public Retrait consulter(Long id) {
        return retraitRepo.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Retrait introuvable : " + id));
    }

    public List<Retrait> lister() { return retraitRepo.findAll(); }

    /** Admin : VALIDEE (le virement part) ou ECHOUEE (l'argent revient dans le solde). */
    @Transactional
    public Retrait traiter(Long id, StatutRetrait nouveauStatut) {
        Retrait r = consulter(id);
        if (r.getStatut() != StatutRetrait.EN_ATTENTE)
            throw new IllegalArgumentException("Retrait déjà traité : " + r.getStatut());
        if (nouveauStatut == StatutRetrait.EN_ATTENTE)
            throw new IllegalArgumentException("Le statut doit être VALIDEE ou ECHOUEE");

        Portefeuille p = r.getPortefeuille();
        p.setMontantBloque(p.getMontantBloque().subtract(r.getMontant()));
        if (nouveauStatut == StatutRetrait.ECHOUEE) p.setSolde(p.getSolde().add(r.getMontant()));
        portefeuilleRepo.save(p);

        r.setStatut(nouveauStatut);
        r.setDateTraitement(LocalDateTime.now());
        return retraitRepo.save(r);
    }

    @Transactional
    public void supprimer(Long id) {
        Retrait r = consulter(id);
        if (r.getStatut() == StatutRetrait.EN_ATTENTE)
            throw new IllegalArgumentException("Traitez le retrait avant de le supprimer");
        retraitRepo.delete(r);
    }
}
