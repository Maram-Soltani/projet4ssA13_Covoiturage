package com.example.api_gateway;


import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.DefaultResponse;
import org.springframework.cloud.client.loadbalancer.EmptyResponse;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.NoopServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weighted Round Robin (version "smooth", comme nginx).
 * Le poids est lu dans les metadata Eureka de l'instance : metadata "weight" (défaut = 1).
 * Ex : poids 3 et 1  ->  sur 4 requêtes, 3 vont à l'instance A et 1 à l'instance B.
 */
public class WeightedLoadBalancer implements ReactorServiceInstanceLoadBalancer {

    private final ObjectProvider<ServiceInstanceListSupplier> supplierProvider;
    private final String serviceId;
    private final Map<String, Integer> current = new HashMap<>();

    public WeightedLoadBalancer(ObjectProvider<ServiceInstanceListSupplier> supplierProvider, String serviceId) {
        this.supplierProvider = supplierProvider;
        this.serviceId = serviceId;
    }

    @Override
    public Mono<Response<ServiceInstance>> choose(Request request) {
        ServiceInstanceListSupplier supplier = supplierProvider.getIfAvailable(NoopServiceInstanceListSupplier::new);
        return supplier.get(request).next().map(this::pick);
    }

    private synchronized Response<ServiceInstance> pick(List<ServiceInstance> instances) {
        if (instances.isEmpty()) {
            return new EmptyResponse();
        }
        int total = 0;
        ServiceInstance best = null;
        int bestValue = Integer.MIN_VALUE;
        for (ServiceInstance si : instances) {
            int w = weightOf(si);
            total += w;
            int value = current.merge(key(si), w, Integer::sum);
            if (value > bestValue) { bestValue = value; best = si; }
        }
        current.merge(key(best), -total, Integer::sum);
        return new DefaultResponse(best);
    }

    private static String key(ServiceInstance si) { return si.getHost() + ":" + si.getPort(); }

    private static int weightOf(ServiceInstance si) {
        try {
            return Math.max(1, Integer.parseInt(si.getMetadata().getOrDefault("weight", "1")));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
