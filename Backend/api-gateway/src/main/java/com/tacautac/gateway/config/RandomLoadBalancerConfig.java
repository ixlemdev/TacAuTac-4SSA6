package com.tacautac.gateway.config;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * Load balancer Random, utilise seulement par les services cites dans @LoadBalancerClient (voir LoadBalancerConfig).
 * Pas d'annotation @Configuration ici : voir l'explication dans LoadBalancerConfig.
 */
public class RandomLoadBalancerConfig {

    @Bean
    public ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(Environment environment,
                                                                   LoadBalancerClientFactory factory) {
        // nom du service pour lequel ce load balancer est cree (ici "seance-service")
        String name = environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        // la liste des instances vient d'Eureka ; RandomLoadBalancer en tire une au hasard a chaque requete
        return new RandomLoadBalancer(factory.getLazyProvider(name, ServiceInstanceListSupplier.class), name);
    }
}
