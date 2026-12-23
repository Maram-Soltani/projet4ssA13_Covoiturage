package com.example.commande_service.clients;

import com.example.commande_service.dto.PeutConduireDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", fallbackFactory = UserClientFallback.class)
public interface UserClient {
    @GetMapping("/users/{id}/peut-conduire")
    PeutConduireDTO peutConduire(@PathVariable("id") Long id);
}