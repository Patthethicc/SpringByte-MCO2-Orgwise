package com.fintech.orgwise.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CommonExceptionTest {

    @Test
    void resourceNotFoundKeepsItsMessage() {
        assertThat(new ResourceNotFoundException("missing").getMessage()).isEqualTo("missing");
    }

    @Test
    void businessRuleKeepsMessageAndCause() {
        var cause = new IllegalStateException("root");
        var ex = new BusinessRuleException("rule", cause);

        assertThat(ex.getMessage()).isEqualTo("rule");
        assertThat(ex.getCause()).isSameAs(cause);
        assertThat(new BusinessRuleException("simple").getCause()).isNull();
    }

    @Test
    void serviceUnavailableKeepsMessageAndCause() {
        var cause = new RuntimeException("timeout");
        var ex = new ServiceUnavailableException("down", cause);

        assertThat(ex.getMessage()).isEqualTo("down");
        assertThat(ex.getCause()).isSameAs(cause);
        assertThat(new ServiceUnavailableException("simple").getCause()).isNull();
    }
}
