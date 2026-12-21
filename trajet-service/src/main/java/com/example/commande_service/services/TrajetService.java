package com.example.commande_service.services;

import com.example.commande_service.clients.MessageClient;
import com.example.commande_service.clients.ReservationClient;
import com.example.commande_service.dto.ConversationDto;
import com.example.commande_service.dto.MessageRequest;
import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.EtapeTrajet;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.repositories.TrajetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrajetService {

    private final TrajetRepository trajetRepository;
    private final ReservationClient reservationClient;   // à ajouter
    private final MessageClient messageClient;

    @Transactional
    public Trajet ajouter(Trajet trajet) {
        trajet.setId(null);
        trajet.setPlacesRestantes(trajet.getPlacesTotal());
        if (trajet.getEtapes() != null) {
            trajet.getEtapes().forEach(e -> e.setTrajet(trajet));
        }
        return trajetRepository.save(trajet);
    }

    public List<Trajet> lister() {
        return trajetRepository.findAll();
    }

    public Trajet consulter(Long id) {
        return trajetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Trajet introuvable : " + id));
    }

    @Transactional
    public Trajet modifier(Long id, Trajet data) {
        Trajet t = consulter(id);
        t.setConducteurId(data.getConducteurId());
        t.setVehiculeId(data.getVehiculeId());
        t.setVilleDepart(data.getVilleDepart());
        t.setVilleArrivee(data.getVilleArrivee());
        t.setLatDepart(data.getLatDepart());
        t.setLngDepart(data.getLngDepart());
        t.setLatArrivee(data.getLatArrivee());
        t.setLngArrivee(data.getLngArrivee());
        t.setDateDepart(data.getDateDepart());
        t.setPrixParPlace(data.getPrixParPlace());
        t.setPlacesTotal(data.getPlacesTotal());
        t.setPlacesRestantes(Math.min(t.getPlacesRestantes(), data.getPlacesTotal()));

        t.getEtapes().clear();
        if (data.getEtapes() != null) {
            for (EtapeTrajet e : data.getEtapes()) {
                e.setId(null);
                e.setTrajet(t);
                t.getEtapes().add(e);
            }
        }
        return trajetRepository.save(t);
    }

    public void supprimer(Long id) {
        trajetRepository.delete(consulter(id));
    }

    @Transactional
    public Trajet publier(Long id) { Trajet t = consulter(id); t.publier(); return t; }

    @Transactional
    public Trajet reserver(Long id, int places) { Trajet t = consulter(id); t.reserverPlaces(places); return t; }

    @Transactional
    public Trajet liberer(Long id, int places) { Trajet t = consulter(id); t.libererPlaces(places); return t; }

    @Transactional
    public Trajet demarrer(Long id) { Trajet t = consulter(id); t.demarrer(); return t; }

    @Transactional
    public Trajet terminer(Long id) { Trajet t = consulter(id); t.terminer(); return t; }

    @Transactional
    public Trajet annuler(Long id) { Trajet t = consulter(id); t.annuler(); return t; }
    public Trajet signalerRetard(Long trajetId, int minutes) {
        if (minutes <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Retard invalide");
        }
        Trajet t = consulter(trajetId);
        if (!"PLANIFIE".equals(String.valueOf(t.getStatut()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Trajet non planifié");
        }
        boolean aDesPassagers = reservationClient.parTrajet(trajetId).stream()
                .anyMatch(r -> "CONFIRMEE".equals(r.statut()));

        t.setDateDepart(t.getDateDepart().plusMinutes(minutes));
        Trajet enregistre = trajetRepository.save(t);

        if (aDesPassagers) {
            try {
                ConversationDto conv = messageClient.conversations().stream()
                        .filter(c -> String.valueOf(trajetId).equals(c.trajetId())
                                && "ACTIVE".equals(c.statut()))
                        .findFirst()
                        .orElseThrow();
                messageClient.envoyer(new MessageRequest(conv.id(),
                        String.valueOf(t.getConducteurId()),
                        "Retard de " + minutes + " min"));
            } catch (Exception e) {
                // le retard reste enregistré ; à noter dans l'alerte
                System.out.println("Message non envoyé : " + e.getMessage());
            }
        }
        return enregistre;
    }
}
