package org.example.reservation.repositories;

import org.example.reservation.entities.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.example.reservation.entities.enums.StatutReservation;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByPassagerId(Long passagerId);
    List<Reservation> findByTrajetId(Long trajetId);
    boolean existsByTrajetIdAndPassagerIdAndStatutIn(Long trajetId, Long passagerId,
                                                     java.util.Collection<StatutReservation> statuts);
}