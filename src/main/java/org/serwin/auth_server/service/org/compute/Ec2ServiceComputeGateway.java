package org.serwin.auth_server.service.org.compute;

import org.serwin.auth_server.enums.org.staff.ResourceStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class Ec2ServiceComputeGateway implements ComputeGateway {

    private final RestClient client;

    public Ec2ServiceComputeGateway(RestClient.Builder builder,
                                    @Value("${serwin.base-url.ec2}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    @Override
    public ResourceStatus start(String externalId) {
        post(externalId, "start");
        return ResourceStatus.RUNNING;
    }

    @Override
    public ResourceStatus stop(String externalId) {
        post(externalId, "stop");
        return ResourceStatus.STOPPED;
    }

    private void post(String externalId, String action) {
        // 4xx/5xx and connection failures surface as RuntimeExceptions, handled by MyComputeService
        client.post().uri("/instances/{id}/{action}", externalId, action)
                .retrieve().toBodilessEntity();
    }
}