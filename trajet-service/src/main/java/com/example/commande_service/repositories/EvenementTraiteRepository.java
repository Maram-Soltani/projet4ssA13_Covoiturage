package com.example.commande_service.repositories;

import com.example.commande_service.entities.EvenementTraite;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvenementTraiteRepository extends JpaRepository<EvenementTraite, String> {
}