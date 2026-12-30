package tn.esprit.reclamation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.reclamation.entity.*;
import tn.esprit.reclamation.repository.*;
import java.time.LocalDateTime;
import java.util.List;
import tn.esprit.reclamation.enums.ResultatDecision;

@Service
@RequiredArgsConstructor
@Transactional
public class DecisionService {

    private final DecisionRepository repo;
    private final ReclamationService reclamationService;

    public Decision create(Long reclamationId, Decision d) {
        if (d == null || d.getResultat() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Decision et resultat obligatoires");
        }
        Reclamation rec = reclamationService.findById(reclamationId);
        if (repo.findByReclamation_IdReclamation(reclamationId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette reclamation a deja une decision");
        }
        boolean acceptee = d.getResultat() != ResultatDecision.REJET;
        if (rec.getAcceptee() != null && rec.getAcceptee() != acceptee) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Resultat contraire a la decision deja prise");
        }
        d.setIdDecision(null);
        d.setMontantRembourse(null);
        d.setStatutRemboursement(null);
        d.setDateDecision(LocalDateTime.now());
        d.setReclamation(rec);

        Decision saved = repo.save(d);
        if (rec.getAcceptee() == null) {
            reclamationService.decider(reclamationId, acceptee, d.getDescription());
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Decision> findAll() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Decision findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Decision introuvable avec id : " + id));
    }

    @Transactional(readOnly = true)
    public Decision findByReclamation(Long reclamationId) {
        return repo.findByReclamation_IdReclamation(reclamationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucune decision pour reclamation id : " + reclamationId));
    }

    public Decision update(Long id, Decision data) {
        if (data == null || data.getResultat() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Donnees et resultat obligatoires");
        }
        Decision d = findById(id);
        if ((d.getResultat() == ResultatDecision.REJET) != (data.getResultat() == ResultatDecision.REJET)
                || (d.getStatutRemboursement() != null && d.getResultat() != data.getResultat())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce resultat ne peut plus etre change");
        }
        d.setDescription(data.getDescription());
        d.setResultat(data.getResultat());
        d.setResponsableId(data.getResponsableId());
        return repo.save(d);
    }

    public void delete(Long id) {
        Decision d = findById(id);
        Reclamation rec = d.getReclamation();
        if (rec != null) {
            rec.setDecision(null);
        }
        repo.delete(d);
    }
}
