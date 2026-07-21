package io.sigmax.eventrouter.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration bound from the {@code router.*} tree in application.yml.
 */
@ConfigurationProperties(prefix = "router")
public class RouterProperties {

    private Topics topics = new Topics();
    private Duration statusTtl = Duration.ofHours(24);
    private List<Route> routes = new ArrayList<>();
    private Downstream downstream = new Downstream();

    public Topics getTopics() {
        return topics;
    }

    public void setTopics(Topics topics) {
        this.topics = topics;
    }

    public Duration getStatusTtl() {
        return statusTtl;
    }

    public void setStatusTtl(Duration statusTtl) {
        this.statusTtl = statusTtl;
    }

    public List<Route> getRoutes() {
        return routes;
    }

    public void setRoutes(List<Route> routes) {
        this.routes = routes;
    }

    public Downstream getDownstream() {
        return downstream;
    }

    public void setDownstream(Downstream downstream) {
        this.downstream = downstream;
    }

    /** Kafka topic names. */
    public static class Topics {
        private String inbound = "events.inbound";
        private String deadletter = "events.deadletter";

        public String getInbound() {
            return inbound;
        }

        public void setInbound(String inbound) {
            this.inbound = inbound;
        }

        public String getDeadletter() {
            return deadletter;
        }

        public void setDeadletter(String deadletter) {
            this.deadletter = deadletter;
        }
    }

    /** A single event-type -> downstream URL mapping. */
    public static class Route {
        private String type;
        private String url;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }
    }

    /** Outbound HTTP behaviour. */
    public static class Downstream {
        private int connectTimeoutMs = 2000;
        private int responseTimeoutMs = 5000;
        private int maxAttempts = 3;

        public int getConnectTimeoutMs() {
            return connectTimeoutMs;
        }

        public void setConnectTimeoutMs(int connectTimeoutMs) {
            this.connectTimeoutMs = connectTimeoutMs;
        }

        public int getResponseTimeoutMs() {
            return responseTimeoutMs;
        }

        public void setResponseTimeoutMs(int responseTimeoutMs) {
            this.responseTimeoutMs = responseTimeoutMs;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }
    }
}
