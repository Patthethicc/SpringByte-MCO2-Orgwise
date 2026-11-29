package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.expense.client.*;
import com.fintech.orgwise.expense.client.dto.*;
import com.fintech.orgwise.expense.dto.*;
import com.fintech.orgwise.expense.entity.*;
import com.fintech.orgwise.expense.exception.*;
import com.fintech.orgwise.expense.repository.*;
import com.fintech.orgwise.expense.security.*;
import com.fintech.orgwise.expense.service.*;
import com.fintech.orgwise.expense.support.Fixtures;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.util.*;
import static com.fintech.orgwise.expense.support.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class IdentityClientFallbackFactoryTest {
    static IdentityClient fallback(Throwable cause) {
        return new IdentityClientFallbackFactory().create(cause);
    }

    static java.util.stream.Stream<Throwable> outages() {
        return java.util.stream.Stream.of(new RuntimeException("refused"),
                new java.util.concurrent.TimeoutException(), mock(feign.FeignException.ServiceUnavailable.class));
    }

    @ParameterizedTest
    @MethodSource("outages")
    void createReturnsNullOnOutage(Throwable cause) {
        assertNull(fallback(cause).getOfficer("ana"));
    }

    @Test
    void createDoesNotHideRealAnswers() {
        assertThrows(ResourceNotFoundException.class, () -> fallback(mock(feign.FeignException.NotFound.class)).getOfficer("x"));
        assertThrows(AccessDeniedException.class, () -> fallback(mock(feign.FeignException.Unauthorized.class)).getOfficer("x"));
        assertThrows(AccessDeniedException.class, () -> fallback(mock(feign.FeignException.Forbidden.class)).getOfficer("x"));
    }
}
