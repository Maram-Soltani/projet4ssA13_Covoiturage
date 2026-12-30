
package tn.esprit.reclamation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import tn.esprit.reclamation.dto.PaiementDto;

import java.util.List;

@FeignClient(name = "${services.paiement:paiement-service}")
public interface PaiementClient {

    @GetMapping("/api/v1/portefeuilles/{utilisateurId}/transactions")
    List<PaiementDto> getTransactionsByUtilisateur(
            @PathVariable("utilisateurId") Long utilisateurId
    );
}
