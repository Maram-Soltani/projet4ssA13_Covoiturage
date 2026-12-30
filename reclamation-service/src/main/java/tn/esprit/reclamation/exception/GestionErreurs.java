package tn.esprit.reclamation.exception;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GestionErreurs {
    @ExceptionHandler(FeignException.NotFound.class)
    public ProblemDetail introuvable(FeignException.NotFound e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND,
                "Ressource introuvable dans un autre microservice");
    }

    @ExceptionHandler(FeignException.class)
    public ProblemDetail indisponible(FeignException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Un microservice ne repond pas correctement");
    }
}
