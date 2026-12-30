
package tn.esprit.reclamation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.enums.StatutReclamation;

import java.util.List;

@Repository
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

    // Recherche par statut
    List<Reclamation> findByStatut(StatutReclamation statut);

    // Recherche par utilisateur
    List<Reclamation> findByUtilisateurId(Long utilisateurId);

    // Vérifier l'existence d'une réclamation pour une réservation
    boolean existsByReservationId(Long reservationId);

    // Compter les réclamations d'un utilisateur
    long countByUtilisateurId(Long utilisateurId);

    // Recherche des réclamations d'un trajet sauf un statut donné
    List<Reclamation> findByTrajetIdAndStatutNot(
            Long trajetId,
            StatutReclamation statut
    );
}
