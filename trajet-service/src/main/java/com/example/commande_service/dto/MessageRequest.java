package com.example.commande_service.dto;

public record MessageRequest(String conversationId, String expediteurId, String contenu) {}