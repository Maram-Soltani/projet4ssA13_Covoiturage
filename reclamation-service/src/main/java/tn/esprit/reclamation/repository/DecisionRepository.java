
package tn.esprit.reclamation.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.esprit.reclamation.entity.Decision;

import java.util.Optional;

@Repository
public interface DecisionRepository extends JpaRepository<Decision, Long> {

    Optional<Decision> findByReclamation_IdReclamation(Long id);
}
