package com.example.commande_service.services;

import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.entities.TrajetRecurrent;
import com.example.commande_service.repositories.TrajetRecurrentRepository;
import com.example.commande_service.repositories.TrajetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrajetRecurrentService {

    private final TrajetRecurrentRepository repository;
    private final TrajetRepository trajetRepository;

    public TrajetRecurrent ajouter(TrajetRecurrent r) { r.setId(null); return repository.save(r); }

    public List<TrajetRecurrent> lister() { return repository.findAll(); }

    public TrajetRecurrent consulter(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Trajet recurrent introuvable : " + id));
    }

    public TrajetRecurrent modifier(Long id, TrajetRecurrent data) {
        consulter(id);
        data.setId(id);
        return repository.save(data);
    }

    public void supprimer(Long id) { repository.delete(consulter(id)); }

    @Transactional
    public List<Trajet> generer(Long id) {
        TrajetRecurrent r = consulter(id);
        return trajetRepository.saveAll(r.genererTrajets());
    }
}
