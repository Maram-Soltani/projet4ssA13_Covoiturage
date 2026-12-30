package tn.esprit.reclamation.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.client.UtilisateurClient;
import tn.esprit.reclamation.client.ReservationClient;
import tn.esprit.reclamation.client.TrajetClient;
import tn.esprit.reclamation.client.PaiementClient;

import tn.esprit.reclamation.dto.UtilisateurDto;
import tn.esprit.reclamation.dto.ReservationDto;
import tn.esprit.reclamation.dto.PaiementDto;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.enums.TypeReclamation;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {

    @Mock
    private UtilisateurClient utilisateurs;

    @Mock
    private ReservationClient reservations;

    @Mock
    private TrajetClient trajets;

    @Mock
    private PaiementClient paiements;

    @InjectMocks
    private VerificationService verificationService;

    @BeforeEach
    void setUp() {
        when(utilisateurs.getUser(3L))
                .thenReturn(new UtilisateurDto(
                        3L, "Test Passager", "PASSAGER", "ACTIF"
                ));

        when(reservations.getReservation(8L))
                .thenReturn(new ReservationDto(
                        8L, 3L, 4L, "TERMINEE",
                        new BigDecimal("15.50")
                ));
    }

    private Reclamation creerReclamation() {
        Reclamation r = new Reclamation();
        r.setTitre("Probleme de paiement");
        r.setDescription("Anomalie detectee sur mon paiement");
        r.setType(TypeReclamation.PROBLEME_PAIEMENT);
        r.setUtilisateurId(3L);
        r.setReservationId(8L);
        return r;
    }

    @Test
    void paiementEchoue_reclamationAcceptee() {
        when(paiements.getTransactionsByUtilisateur(3L))
                .thenReturn(List.of(new PaiementDto(
                        10L, "PAIEMENT",
                        new BigDecimal("15.50"), "ECHOUEE", 8L
                )));

        assertDoesNotThrow(() ->
                verificationService.verifier(creerReclamation()));
    }

    @Test
    void paiementEnAttente_reclamationAcceptee() {
        when(paiements.getTransactionsByUtilisateur(3L))
                .thenReturn(List.of(new PaiementDto(
                        11L, "PAIEMENT",
                        new BigDecimal("15.50"), "EN_ATTENTE", 8L
                )));

        assertDoesNotThrow(() ->
                verificationService.verifier(creerReclamation()));
    }

    @Test
    void montantIncorrect_reclamationAcceptee() {
        when(paiements.getTransactionsByUtilisateur(3L))
                .thenReturn(List.of(new PaiementDto(
                        12L, "PAIEMENT",
                        new BigDecimal("20.00"), "VALIDEE", 8L
                )));

        assertDoesNotThrow(() ->
                verificationService.verifier(creerReclamation()));
    }

    @Test
    void paiementValideSansAnomalie_reclamationRefusee() {
        when(paiements.getTransactionsByUtilisateur(3L))
                .thenReturn(List.of(new PaiementDto(
                        13L, "PAIEMENT",
                        new BigDecimal("15.50"), "VALIDEE", 8L
                )));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verificationService.verifier(creerReclamation()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Aucun probleme detecte"));
    }

    @Test
    void aucuneTransaction_reclamationRefusee() {
        when(paiements.getTransactionsByUtilisateur(3L))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> verificationService.verifier(creerReclamation()));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("Aucune transaction"));
    }
}
