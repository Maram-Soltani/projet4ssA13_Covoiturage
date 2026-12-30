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
public class ReponseService {

    private final ReponseRepository repo;
    private final ReclamationService reclamationService;

    public Reponse create(Long reclamationId, Reponse rep) {
        if (rep == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La reponse est obligatoire");
        }
        Reclamation rec = reclamationService.findById(reclamationId);
        rep.setIdReponse(null);
        rep.setDateReponse(LocalDateTime.now());
        rep.setReclamation(rec);
        return repo.save(rep);
    }

    @Transactional(readOnly = true)
    public List<Reponse> findByReclamation(Long reclamationId) {
        reclamationService.findById(reclamationId);
        return repo.findByReclamation_IdReclamation(reclamationId);
    }

    @Transactional(readOnly = true)
    public List<Reponse> findAll() {
        return repo.findAll();
    }

    @Transactional(readOnly = true)
    public Reponse findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Reponse introuvable id = " + id));
    }

    public Reponse update(Long id, Reponse data) {
        if (data == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les donnees sont obligatoires");
        }
        Reponse r = findById(id);
        r.setContenu(data.getContenu());
        r.setAuteurId(data.getAuteurId());
        return repo.save(r);
    }

    public void delete(Long id) {
        repo.delete(findById(id));
    }
}
