package io.sigmax.eventrouter.api;

import io.sigmax.eventrouter.config.RouterProperties;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the effective routing table for operability.
 */
@RestController
@RequestMapping("/api/v1/routes")
public class RouteController {

    private final RouterProperties properties;

    public RouteController(RouterProperties properties) {
        this.properties = properties;
    }

    @GetMapping
    public List<Map<String, String>> routes() {
        return properties.getRoutes().stream()
                .map(route -> Map.of("type", route.getType(), "url", route.getUrl()))
                .collect(Collectors.toList());
    }
}
