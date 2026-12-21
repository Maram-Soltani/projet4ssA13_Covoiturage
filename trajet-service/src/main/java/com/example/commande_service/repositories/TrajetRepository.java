package com.example.commande_service.repositories;

import com.example.commande_service.entities.Trajet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrajetRepository extends JpaRepository<Trajet, Long> {
}
