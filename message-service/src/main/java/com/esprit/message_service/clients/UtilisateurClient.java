package com.esprit.message_service.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service")
public interface UtilisateurClient {
    @GetMapping("/users/{id}")
    void get(@PathVariable("id") String id);
}