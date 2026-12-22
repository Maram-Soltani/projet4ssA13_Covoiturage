package com.covoiturage.paiement.repository;

import com.covoiturage.paiement.entity.Retrait;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RetraitRepository extends JpaRepository<Retrait, Long> { }
