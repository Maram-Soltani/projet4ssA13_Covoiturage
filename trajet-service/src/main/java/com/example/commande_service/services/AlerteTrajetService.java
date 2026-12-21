package com.example.commande_service.services;

import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.AlerteTrajet;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.repositories.AlerteTrajetRepository;
import com.example.commande_service.repositories.TrajetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AlerteTrajetService {

    private final AlerteTrajetRepository repository;
    private final TrajetRepository trajetRepository;

    public AlerteTrajet ajouter(AlerteTrajet a) { a.setId(null); return repository.save(a); }

    public List<AlerteTrajet> lister() { return repository.findAll(); }

    public AlerteTrajet consulter(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Alerte introuvable : " + id));
    }

    public AlerteTrajet modifier(Long id, AlerteTrajet data) {
        consulter(id);
        data.setId(id);
        return repository.save(data);
    }

    public void supprimer(Long id) { repository.delete(consulter(id)); }

    public List<Trajet> trajetsCorrespondants(Long id) {
        AlerteTrajet a = consulter(id);
        return trajetRepository.findAll().stream().filter(a::correspond).toList();
    }
}
