package io.sigmax.eventrouter.routing;

import io.sigmax.eventrouter.domain.EventEnvelope;
import java.io.IOException;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Forwards a routed event to a downstream URL over Apache HttpClient. Any 2xx is treated as success.
 */
@Component
public class DownstreamClient {

    private static final Logger log = LoggerFactory.getLogger(DownstreamClient.class);

    private final CloseableHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public DownstreamClient(CloseableHttpClient downstreamHttpClient, ObjectMapper objectMapper) {
        this.httpClient = downstreamHttpClient;
        this.objectMapper = objectMapper;
    }

    /**
     * @return the downstream HTTP status code (caller decides success/retry)
     */
    public int deliver(String url, EventEnvelope envelope) throws IOException {
        HttpPost post = new HttpPost(url);
        post.setHeader("X-Sigma-Event-Id", envelope.id());
        post.setHeader("X-Sigma-Event-Type", envelope.type());
        post.setEntity(new StringEntity(objectMapper.writeValueAsString(envelope), ContentType.APPLICATION_JSON));

        try (CloseableHttpResponse response = httpClient.execute(post)) {
            int code = response.getStatusLine().getStatusCode();
            EntityUtils.consume(response.getEntity());
            log.debug("Downstream {} responded {} for event {}", url, code, envelope.id());
            return code;
        }
    }
}
