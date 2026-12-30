
package tn.esprit.reclamation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.enums.StatutReclamation;
import tn.esprit.reclamation.messaging.TrajetAnnule;
import tn.esprit.reclamation.repository.ReclamationRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TrajetAnnuleService {

    private final ReclamationRepository repo;
    private final ReclamationService reclamations;

    public void traiter(TrajetAnnule evenement) {

        if (evenement == null || evenement.trajetId() == null) {
            return;
        }

        List<Reclamation> liste =
                repo.findByTrajetIdAndStatutNot(
                        evenement.trajetId(),
                        StatutReclamation.RESOLUE
                );

        for (Reclamation r : liste) {

            // Éviter de traiter deux fois la même réclamation
            if (Boolean.TRUE.equals(r.getPrioritaire())) {
                continue;
            }

            r.setPrioritaire(true);
            repo.save(r);

            reclamations.changerStatut(
                    r.getIdReclamation(),
                    r.getStatut(),
                    "Trajet annulé : réclamation rendue prioritaire. Motif : "
                            + evenement.motif()
            );
        }
    }
}
