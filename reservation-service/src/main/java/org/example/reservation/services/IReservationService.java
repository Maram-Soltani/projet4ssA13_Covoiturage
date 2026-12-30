package org.example.reservation.services;

import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.dto.ReclamationRequest;
import org.example.reservation.dto.ReservationRequest;
import org.example.reservation.entities.Reservation;

import java.util.List;

public interface IReservationService {
    Reservation ajouterReservation(ReservationRequest request);
    Reservation modifierReservation(long idReservation, ReservationRequest request);
    List<Reservation> consulterReservations();
    Reservation consulterReservationById(long idReservation);
    List<Reservation> consulterReservationsByPassager(long passagerId);
    List<Reservation> consulterReservationsByTrajet(long trajetId);
    void supprimerReservationById(long idReservation);

    Reservation confirmerReservation(long idReservation, long acteurId);
    Reservation refuserReservation(long idReservation, long acteurId);
    Reservation terminerReservation(long idReservation, long acteurId);
    Reservation annulerReservation(long idReservation, AnnulationRequest request);


    void signalerReclamation(long idReservation, ReclamationRequest request);


}