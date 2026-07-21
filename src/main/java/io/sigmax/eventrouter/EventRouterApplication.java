package io.sigmax.eventrouter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Sigma-X next-gen event router.
 *
 * <p>Ingests events over HTTP, publishes them to Kafka, and a listener routes each event to a
 * configured downstream webhook over Apache HttpClient. Delivery state and idempotency are tracked
 * in Redis; unroutable / undeliverable events land on a dead-letter topic.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class EventRouterApplication {

    public static void main(String[] args) {
        SpringApplication.run(EventRouterApplication.class, args);
    }
}
