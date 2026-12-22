package com.covoiturage.paiement.repository;

import com.covoiturage.paiement.entity.Portefeuille;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PortefeuilleRepository extends JpaRepository<Portefeuille, Long> {
    Optional<Portefeuille> findByUtilisateurId(Long utilisateurId);
}
