package tn.esprit.reclamation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.reclamation.entity.SuiviReclamation;
import java.util.List;

public interface SuiviRepository extends JpaRepository<SuiviReclamation, Long> {
    List<SuiviReclamation> findByReclamation_IdReclamationOrderByDateSuiviAsc(Long id);
}
