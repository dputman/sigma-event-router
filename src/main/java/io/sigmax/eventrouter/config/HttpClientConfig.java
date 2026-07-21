package io.sigmax.eventrouter.config;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures a pooled, timeout-bounded classic Apache {@link CloseableHttpClient} used to forward
 * routed events to downstream webhooks.
 */
@Configuration
public class HttpClientConfig {

    @Bean(destroyMethod = "close")
    public CloseableHttpClient downstreamHttpClient(RouterProperties properties) {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(100);
        connectionManager.setDefaultMaxPerRoute(20);

        RouterProperties.Downstream downstream = properties.getDownstream();
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(downstream.getConnectTimeoutMs())
                .setSocketTimeout(downstream.getResponseTimeoutMs())
                .setConnectionRequestTimeout(downstream.getConnectTimeoutMs())
                .build();

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .build();
    }
}
