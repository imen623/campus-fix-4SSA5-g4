package tn.esprit.campusfix.gateway.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class InterventionCircuitBreakerConfiguration {

    private static final Logger log = LoggerFactory.getLogger(InterventionCircuitBreakerConfiguration.class);

    @Bean
    public ApplicationRunner interventionCircuitBreakerStateLogger(CircuitBreakerRegistry registry) {
        return args -> {
            CircuitBreaker circuitBreaker = registry.circuitBreaker("interventionCB");
            log.info("Circuit Breaker interventionCB : {}", circuitBreaker.getState());
            circuitBreaker.getEventPublisher().onStateTransition(event -> log.info(
                    "Circuit Breaker interventionCB : {} -> {}",
                    event.getStateTransition().getFromState(), event.getStateTransition().getToState()));
        };
    }
}
