package tn.esprit.campusfix.loadbalancer;

import java.util.Set;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerLifecycle;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

// Hors du component scan de Gateway : cette configuration s'applique au seul client "user".
@Configuration(proxyBeanMethods = false)
public class UserLoadBalancerConfiguration {

    // Avec "round-robin", ce bean est absent et le choix par defaut de Spring est conserve.
    @Bean
    @ConditionalOnProperty(prefix = "gateway.user.load-balancer", name = "strategy",
            havingValue = "random", matchIfMissing = true)
    public ReactorServiceInstanceLoadBalancer userRandomLoadBalancer(
            Environment environment, LoadBalancerClientFactory factory) {
        String serviceId = environment.getRequiredProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new RandomLoadBalancer(
                factory.getLazyProvider(serviceId, ServiceInstanceListSupplier.class), serviceId);
    }

    @Bean
    public LoadBalancerLifecycle<Object, Object, ServiceInstance> userLoadBalancerSelectionLogger(
            Environment environment, LoadBalancerClientFactory factory) {
        String strategy = environment.getProperty("gateway.user.load-balancer.strategy", "random");
        if (!Set.of("random", "round-robin").contains(strategy)) {
            throw new IllegalArgumentException(
                    "gateway.user.load-balancer.strategy doit valoir random ou round-robin");
        }
        String serviceId = environment.getRequiredProperty(LoadBalancerClientFactory.PROPERTY_NAME);
        return new UserLoadBalancerSelectionLogger(serviceId, factory);
    }
}
