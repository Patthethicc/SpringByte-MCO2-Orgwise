package com.fintech.orgwise.gateway.filter;

import java.util.regex.Pattern;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

/** Rejects internal-service URLs before CORS, authentication or route selection. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InternalPathBlockFilter implements WebFilter {

    private static final Pattern INTERNAL_SEGMENT = Pattern.compile("(?:^|/)internal(?:[/;]|$)",
            Pattern.CASE_INSENSITIVE);

    /**
     * Checks the decoded URL path for an internal segment, including one with path parameters.
     * Completes these requests locally with 404 and passes all other requests to the next filter.
     *
     * @param exchange current request and response
     * @param chain filters and handlers after this check
     * @return completion of the rejection or the remaining filter chain
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (isInternalPath(exchange.getRequest().getURI().getPath())) {
            exchange.getResponse().setStatusCode(HttpStatus.NOT_FOUND);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    /**
     * Checks whether an application path has an internal-service segment.
     *
     * @param path decoded HTTP path or OpenAPI path template
     * @return true if the path contains an internal segment
     */
    public static boolean isInternalPath(String path) {
        return INTERNAL_SEGMENT.matcher(path).find();
    }
}
