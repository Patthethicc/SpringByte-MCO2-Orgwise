package com.fintech.orgwise.gateway.filter;

import java.net.URI;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import reactor.core.publisher.Mono;

class InternalPathBlockFilterTest {

    private final InternalPathBlockFilter filter = new InternalPathBlockFilter();

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/internal",
            "/api/v1/internal/",
            "/api/v1/internal/treasury/aggregate",
            "/api/v1/treasury/internal/aggregate",
            "/api/v1/%69nternal/treasury/aggregate",
            "/api/v1/internal;section=treasury/aggregate",
            "/API/V1/INTERNAL/treasury"
    })
    void blocksInternalSegmentsBeforeInvokingTheChain(String path) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(HttpMethod.GET, URI.create(path)));
        WebFilterChain chain = mock(WebFilterChain.class);

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        verifyNoInteractions(chain);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/v1/treasury",
            "/openapi/identity-service.json",
            "/api/v1/reports/internal-audit",
            "/api/v1/reports?category=internal"
    })
    void forwardsPathsWithoutAnInternalSegment(String path) {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(HttpMethod.GET, URI.create(path)));
        WebFilterChain chain = mock(WebFilterChain.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        filter.filter(exchange, chain).block();

        verify(chain).filter(exchange);
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }
}
