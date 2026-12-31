package org.serwin.auth_server.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.nats.client.Connection;
import io.nats.client.Message;
import io.nats.client.Nats;
import io.nats.client.Options;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.serwin.auth_server.util.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class NatsService {

    @Value("${nats.url:nats://localhost:4222}")
    private String natsUrl;

    @Value("${nats.username:}")
    private String natsUsername;

    @Value("${nats.password:}")
    private String natsPassword;

    @Value("${spring.profiles.active:dev}")
    private String env;

    @Value("${nats.prefix:dev.v1}")
    private String natsPrefix;

    private final ObjectMapper objectMapper;
    private Connection natsConnection;

    private final JwtUtil jwtUtil;

    @Value("${nats.prefix}")
    private String subjectPrefix;

    @PostConstruct
    public void init() {
        try {
            Options.Builder builder = new Options.Builder()
                    .server(natsUrl)
                    .connectionName("auth-server")
                    .maxReconnects(-1)
                    .reconnectWait(Duration.ofSeconds(2));

            if (natsUsername != null && !natsUsername.isEmpty()) {
                builder.userInfo(natsUsername, natsPassword);
            }

            natsConnection = Nats.connect(builder.build());
            log.info("Connected to NATS at {} with environment prefix: {}", natsUrl, env);

        } catch (IOException | InterruptedException e) {
            log.error("Failed to connect to NATS: {}", e.getMessage());
        }
    } 
 
    /**
     * High-level publish method using the standardized scheme:
     * <env>.auth.v1.<domain>.<action>
     */
    public boolean publish(String subj, Object payload) {
        if (natsConnection == null || natsConnection.getStatus() != Connection.Status.CONNECTED) {
            log.warn("NATS not connected, skipping publish to domain: {}", natsPrefix+subj);
            return false;
        }
        log.debug("Publishing event to subject: {} ", subj);
        String subject = String.format("%s",subj);
        try {
            String json = objectMapper.writeValueAsString(payload);
            natsConnection.publish(subject, json.getBytes());
            log.debug("Published NATS event to subject: {}", subject);
            return true;
        } catch (Exception e) {
            log.error("Failed to publish to subject {}: {}", subject, e.getMessage());
            return false;
        }
    }

    /**
     * Synchronous request-reply method.
     */
    public <T> T request(String subject, Object payload, Class<T> responseType) {
        log.warn("---> {} with this payload {}",  subject, payload);
        if (natsConnection == null || natsConnection.getStatus() != Connection.Status.CONNECTED) {
            log.warn("NATS not connected, skipping request to subject: {}", subject);
            return null;
        }

        try {
            byte[] data = objectMapper.writeValueAsBytes(payload);
            java.util.concurrent.CompletableFuture<Message> future = natsConnection.request(subject, data);
            Message reply = future.get(5, java.util.concurrent.TimeUnit.SECONDS);

            if (reply != null && reply.getData() != null) {
                return objectMapper.readValue(reply.getData(), responseType);
            }
        } catch (Exception e) {
            log.error("NATS request failed for subject {}: {}", subject, e.getMessage());
        }
        return null;
    }

    /**
     * Get the current environment prefix for topics
     */
    public String getEnv() {
        return env;
    }

    /**
     * Direct connection access for the listener
     */
    public Connection getConnection() {
        return natsConnection;
    }
}
