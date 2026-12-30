
package tn.esprit.reclamation.service;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.entity.SuiviReclamation;

import tn.esprit.reclamation.enums.StatutReclamation;
import tn.esprit.reclamation.enums.TypeReclamation;

import tn.esprit.reclamation.messaging.*;
import tn.esprit.reclamation.repository.ReclamationRepository;
import tn.esprit.reclamation.repository.SuiviRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ReclamationService {

    private final ReclamationRepository repo;
    private final SuiviRepository suiviRepo;
    private final VerificationService verification;
    private final ApplicationEventPublisher events;

    // CREATE
    public Reclamation create(Reclamation r) {

        if (r == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La reclamation est obligatoire"
            );
        }

        verification.verifier(r);

        r.setIdReclamation(null);
        r.setDateCreation(LocalDateTime.now());
        r.setStatut(StatutReclamation.EN_ATTENTE);

        Reclamation saved = repo.save(r);

        tracer(
                saved,
                null,
                saved.getStatut(),
                "Creation de la reclamation"
        );

        String priorite =
                saved.getType() == TypeReclamation.PROBLEME_PAIEMENT
                        ? "HAUTE"
                        : "NORMALE";

        // F5 : Notification après création
        events.publishEvent(new EvenementSortant(
                "reclamation.created",
                new ReclamationCreatedEvent(
                        saved.getIdReclamation(),
                        saved.getUtilisateurId(),
                        saved.getTitre(),
                        saved.getType().name(),
                        priorite
                )
        ));

        return saved;
    }

    // DECISION : ACCEPTER OU REJETER
    public Reclamation decider(
            Long id,
            boolean acceptee,
            String commentaire) {

        Reclamation r = findById(id);

        if (r.getAcceptee() != null) {
            throw refus("Reclamation deja traitee");
        }

        if (r.getStatut() != StatutReclamation.EN_ATTENTE) {
            throw refus(
                    "Seule une reclamation EN_ATTENTE peut etre traitee"
            );
        }

        r.setAcceptee(acceptee);

        changerStatut(
                id,
                StatutReclamation.RESOLUE,
                (acceptee ? "Acceptee" : "Rejetee")
                        + (commentaire == null ? "" : " : " + commentaire)
        );

        // F6 : Notification du passager après décision
        events.publishEvent(new EvenementSortant(
                "reclamation.decision."
                        + (acceptee ? "accepted" : "rejected"),
                new ReclamationDecisionEvent(
                        UUID.randomUUID().toString(),
                        id,
                        r.getUtilisateurId(),
                        acceptee ? "ACCEPTEE" : "REJETEE",
                        acceptee ? null : commentaire
                )
        ));

        // F7 : Mise à jour réputation uniquement
        // si une réclamation concernant le comportement du conducteur
        // est acceptée.
        if (acceptee
                && r.getType() == TypeReclamation.COMPORTEMENT_CONDUCTEUR
                && r.getConducteurId() != null) {

            events.publishEvent(new EvenementSortant(
                    "reclamation.driver.accepted",
                    new DriverComplaintAcceptedEvent(
                            UUID.randomUUID().toString(),
                            id,
                            r.getConducteurId()
                    )
            ));
        }

        return repo.save(r);
    }

    // READ ALL
    @Transactional(readOnly = true)
    public List<Reclamation> findAll() {
        return repo.findAll();
    }

    // READ BY ID
    @Transactional(readOnly = true)
    public Reclamation findById(Long id) {

        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reclamation introuvable id = " + id
                ));
    }

    // READ BY STATUS
    @Transactional(readOnly = true)
    public List<Reclamation> findByStatut(
            StatutReclamation statut) {

        return repo.findByStatut(statut);
    }

    // READ BY USER
    @Transactional(readOnly = true)
    public List<Reclamation> findByUtilisateur(Long userId) {
        return repo.findByUtilisateurId(userId);
    }

    // UPDATE
    public Reclamation update(Long id, Reclamation data) {

        if (data == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Les donnees sont obligatoires"
            );
        }

        Reclamation r = findById(id);

        if (r.getAcceptee() != null) {
            throw refus(
                    "Impossible de modifier une reclamation deja traitee"
            );
        }

        if (data.getType() != r.getType()
                && data.getType() == TypeReclamation.PROBLEME_PAIEMENT) {

            throw refus(
                    "Utilisez /paiement pour un probleme de paiement"
            );
        }

        r.setTitre(data.getTitre());
        r.setDescription(data.getDescription());
        r.setType(data.getType());

        return repo.save(r);
    }

    // CHANGE STATUS
    public Reclamation changerStatut(
            Long id,
            StatutReclamation nouveau,
            String commentaire) {

        if (nouveau == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nouveau statut est obligatoire"
            );
        }

        Reclamation r = findById(id);

        tracer(r, r.getStatut(), nouveau, commentaire);

        r.setStatut(nouveau);

        return repo.save(r);
    }

    // DELETE
    public void delete(Long id) {
        repo.delete(findById(id));
    }

    // GET TRACKING HISTORY
    @Transactional(readOnly = true)
    public List<SuiviReclamation> suivis(Long id) {

        findById(id);

        return suiviRepo
                .findByReclamation_IdReclamationOrderByDateSuiviAsc(id);
    }

    // SAVE TRACKING
    private void tracer(
            Reclamation r,
            StatutReclamation ancien,
            StatutReclamation nouveau,
            String commentaire) {

        SuiviReclamation suivi = new SuiviReclamation();

        suivi.setAncienStatut(ancien);
        suivi.setNouveauStatut(nouveau);
        suivi.setCommentaire(commentaire);
        suivi.setDateSuivi(LocalDateTime.now());
        suivi.setReclamation(r);

        suiviRepo.save(suivi);
    }

    // ERROR 409
    private ResponseStatusException refus(String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
