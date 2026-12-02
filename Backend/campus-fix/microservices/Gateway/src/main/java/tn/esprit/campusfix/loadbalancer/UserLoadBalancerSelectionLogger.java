package tn.esprit.campusfix.loadbalancer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.CompletionContext;
import org.springframework.cloud.client.loadbalancer.LoadBalancerLifecycle;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.cloud.client.loadbalancer.RequestDataContext;
import org.springframework.cloud.client.loadbalancer.Response;
import org.springframework.cloud.loadbalancer.core.ReactorServiceInstanceLoadBalancer;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;

public class UserLoadBalancerSelectionLogger implements LoadBalancerLifecycle<Object, Object, ServiceInstance> {

    private static final Logger log = LoggerFactory.getLogger(UserLoadBalancerSelectionLogger.class);

    private final String serviceId;
    private final LoadBalancerClientFactory factory;

    public UserLoadBalancerSelectionLogger(String serviceId, LoadBalancerClientFactory factory) {
        this.serviceId = serviceId;
        this.factory = factory;
    }

    @Override
    public boolean supports(Class requestContextClass, Class responseClass, Class serverTypeClass) {
        return ServiceInstance.class.isAssignableFrom(serverTypeClass);
    }

    @Override
    public void onStart(Request<Object> request) {
    }

    @Override
    public void onStartRequest(Request<Object> request, Response<ServiceInstance> response) {
        if (response == null || !response.hasServer()) {
            return;
        }
        ReactorServiceInstanceLoadBalancer loadBalancer =
                factory.getInstance(serviceId, ReactorServiceInstanceLoadBalancer.class);
        String algorithm = loadBalancer == null ? "Unknown" : loadBalancer.getClass().getSimpleName();
        ServiceInstance instance = response.getServer();
        String path = "";
        if (request != null && request.getContext() instanceof RequestDataContext context
                && context.getClientRequest() != null) {
            path = context.getClientRequest().getUrl().getPath();
        }
        log.info("Load balancing service={} algorithm={} instance={}:{} path={}",
                serviceId, algorithm, instance.getHost(), instance.getPort(), path);
    }

    @Override
    public void onComplete(CompletionContext<Object, ServiceInstance, Object> completionContext) {
    }
}
