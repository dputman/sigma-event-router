package io.sigmax.eventrouter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

/**
 * Sigma-X event router.
 *
 * <p>Ingests events over HTTP, publishes them to Kafka, and a listener routes each event to a
 * configured downstream webhook over Apache HttpClient. Delivery state and idempotency are tracked
 * in Redis; unroutable / undeliverable events land on a dead-letter topic.
 *
 * <p>Extends {@link SpringBootServletInitializer} so the application also bootstraps when deployed
 * as a WAR to an external servlet container (Tomcat 9), in addition to running as an executable
 * WAR via {@code main}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class EventRouterApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(EventRouterApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(EventRouterApplication.class, args);
    }
}
