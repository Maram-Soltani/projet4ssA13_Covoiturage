package com.esprit.message_service.entities;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document("blocages") @Data
public class Blocage {
    @Id
    private String id;
    private String bloqueurId;
    private String bloqueId;
    private LocalDateTime date = LocalDateTime.now();
}
