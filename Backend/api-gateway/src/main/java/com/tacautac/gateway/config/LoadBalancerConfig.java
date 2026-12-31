package com.tacautac.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Random pour seance-service, Round Robin pour les autres.
 * RandomLoadBalancerConfig ne doit pas porter @Configuration, sinon Random s'applique partout.
 */
@Configuration
@LoadBalancerClient(name = "seance-service", configuration = RandomLoadBalancerConfig.class)
public class LoadBalancerConfig {
}
