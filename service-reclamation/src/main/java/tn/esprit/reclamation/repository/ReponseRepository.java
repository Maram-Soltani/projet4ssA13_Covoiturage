package tn.esprit.reclamation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.reclamation.entity.Reponse;
import java.util.List;

public interface ReponseRepository extends JpaRepository<Reponse, Long> {
    List<Reponse> findByReclamation_IdReclamation(Long id);
}
