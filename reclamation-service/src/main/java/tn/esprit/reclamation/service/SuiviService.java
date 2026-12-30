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

@Service
@RequiredArgsConstructor
@Transactional
public class SuiviService {

    private final SuiviRepository repo;
    private final ReclamationService reclamationService;

    public SuiviReclamation create(Long reclamationId, SuiviReclamation s) {
        if (s == null || s.getNouveauStatut() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau statut est obligatoire");
        }
        Reclamation rec = reclamationService.findById(reclamationId);
        s.setIdSuivi(null);
        s.setDateSuivi(LocalDateTime.now());
        s.setReclamation(rec);
        return repo.save(s);
    }

    @Transactional(readOnly = true)
    public List<SuiviReclamation> findAll() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public SuiviReclamation findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Suivi introuvable id = " + id));
    }

    public SuiviReclamation update(Long id, SuiviReclamation data) {
        if (data == null || data.getNouveauStatut() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le nouveau statut est obligatoire");
        }
        SuiviReclamation s = findById(id);
        s.setAncienStatut(data.getAncienStatut());
        s.setNouveauStatut(data.getNouveauStatut());
        s.setCommentaire(data.getCommentaire());
        return repo.save(s);
    }

    public void delete(Long id) {
        repo.delete(findById(id));
    }
}
