package com.example.api_gateway;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class FallbackController {

    // appelé par forward:/fallback/reclamation, forward:/fallback/trajet, ...
    @RequestMapping("/fallback/{ms}")
    public ResponseEntity<Map<String, Object>> fallback(@PathVariable String ms) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "service", ms,
                "message", "Le microservice " + ms + " est momentanément indisponible. Réessayez plus tard.",
                "fallback", true,
                "timestamp", LocalDateTime.now().toString()));
    }
}