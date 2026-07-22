package io.sigmax.eventrouter.routing;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.sigmax.eventrouter.config.RouterProperties;
import io.sigmax.eventrouter.domain.DeliveryStatus;
import io.sigmax.eventrouter.domain.EventEnvelope;
import io.sigmax.eventrouter.messaging.EventProducer;
import io.sigmax.eventrouter.persistence.EventJournalService;
import io.sigmax.eventrouter.persistence.EventStateRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

@ExtendWith(MockitoExtension.class)
class EventRoutingServiceTest {

    @Mock
    private DownstreamClient downstreamClient;
    @Mock
    private EventStateRepository stateRepository;
    @Mock
    private EventJournalService journalService;
    @Mock
    private EventProducer producer;

    private RouterProperties properties;

    @BeforeEach
    void setUp() {
        properties = new RouterProperties();
        properties.getDownstream().setMaxAttempts(3);
        RouterProperties.Route route = new RouterProperties.Route();
        route.setType("order.created");
        route.setUrl("http://downstream.local/hooks/orders");
        properties.setRoutes(List.of(route));
    }

    private EventRoutingService service() {
        return new EventRoutingService(properties, downstreamClient, stateRepository, journalService,
                producer, new SimpleMeterRegistry());
    }

    private EventEnvelope event(String type) {
        return new EventEnvelope("evt-1", type, "orders-svc", JsonNodeFactory.instance.nullNode(), Instant.EPOCH);
    }

    @Test
    void deliversOnFirstSuccessfulResponse() throws Exception {
        when(downstreamClient.deliver(anyString(), any())).thenReturn(202);

        service().route(event("order.created"));

        verify(downstreamClient, times(1)).deliver(anyString(), any());
        verify(stateRepository).saveStatus(eq("evt-1"), eq(DeliveryStatus.DELIVERED), eq(1),
                anyString(), isNull(), any());
        verify(journalService).record(any(), eq(DeliveryStatus.DELIVERED), eq(1), anyString(), isNull());
        verify(producer, never()).publishDeadLetter(any());
    }

    @Test
    void marksNoRouteWhenTypeUnknown() throws Exception {
        service().route(event("unknown.type"));

        verify(downstreamClient, never()).deliver(anyString(), any());
        verify(stateRepository).saveStatus(eq("evt-1"), eq(DeliveryStatus.NO_ROUTE), eq(0),
                isNull(), anyString(), any());
    }

    @Test
    void deadLettersAfterExhaustingAttempts() throws Exception {
        when(downstreamClient.deliver(anyString(), any())).thenReturn(500);

        service().route(event("order.created"));

        verify(downstreamClient, times(3)).deliver(anyString(), any());
        verify(producer).publishDeadLetter(any());
        verify(stateRepository).saveStatus(eq("evt-1"), eq(DeliveryStatus.DEAD_LETTERED), eq(3),
                anyString(), anyString(), any());
        verify(journalService).record(any(), eq(DeliveryStatus.DEAD_LETTERED), eq(3), anyString(), anyString());
    }
}
