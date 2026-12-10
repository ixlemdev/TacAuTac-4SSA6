package com.tacautac.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

/**
 * Partie 3, question 3 : strategie Random appliquee uniquement a seance-service.
 * Les autres services gardent la strategie par defaut (Round Robin).
 *
 * Attention : la classe donnee dans "configuration" (RandomLoadBalancerConfig) ne porte PAS @Configuration.
 * Si elle l'avait, le scan de Spring l'enregistrerait dans le contexte principal
 * et Random s'appliquerait a tous les services.
 */
@Configuration
@LoadBalancerClient(name = "seance-service", configuration = RandomLoadBalancerConfig.class)
public class LoadBalancerConfig {
}
