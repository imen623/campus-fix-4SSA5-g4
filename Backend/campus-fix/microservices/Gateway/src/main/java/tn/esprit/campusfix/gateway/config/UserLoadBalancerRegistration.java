package tn.esprit.campusfix.gateway.config;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;
import tn.esprit.campusfix.loadbalancer.UserLoadBalancerConfiguration;

@Configuration(proxyBeanMethods = false)
@LoadBalancerClient(name = "user", configuration = UserLoadBalancerConfiguration.class)
public class UserLoadBalancerRegistration {
}
