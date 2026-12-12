package com.example.api_gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Component
public class CorrelationIdGlobalFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(CorrelationIdGlobalFilter.class);
    public static final String HEADER = "X-Correlation-ID";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        long start = System.currentTimeMillis();
        String incoming = exchange.getRequest().getHeaders().getFirst(HEADER);
        final String cid = (incoming == null || incoming.isBlank()) ? UUID.randomUUID().toString() : incoming;

        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(HEADER, cid)
                .build();
        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        mutatedExchange.getResponse().getHeaders().set(HEADER, cid);

        MDC.put("correlationId", cid);
        MDC.put("durationMs", "0");
        log.info("Gateway recibe {} {} asignando X-Correlation-ID={}",
                mutatedRequest.getMethod(), mutatedRequest.getURI().getPath(), cid);
        MDC.clear();

        return chain.filter(mutatedExchange).doFinally(signalType -> {
            long duration = System.currentTimeMillis() - start;
            MDC.put("correlationId", cid);
            MDC.put("durationMs", String.valueOf(duration));
            int status = mutatedExchange.getResponse().getStatusCode() != null
                    ? mutatedExchange.getResponse().getStatusCode().value() : 200;
            log.info("Gateway responde {} {} -> {}",
                    mutatedRequest.getMethod(), mutatedRequest.getURI().getPath(), status);
            MDC.clear();
        });
    }

    @Override
    public int getOrder() {
        return -1;
    }
}