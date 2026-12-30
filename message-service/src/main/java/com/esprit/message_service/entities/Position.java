package com.esprit.message_service.entities;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document("positions") @Data
public class Position {
    @Id private String id;
    private Long trajetId;
    private String utilisateurId;
    private Double latitude;
    private Double longitude;
    private LocalDateTime expireAt;
}