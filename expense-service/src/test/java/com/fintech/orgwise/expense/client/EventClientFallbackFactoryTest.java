package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.common.exception.ServiceUnavailableException;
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

class EventClientFallbackFactoryTest {
    static <X extends Throwable> X call(Throwable cause, Class<X> expected) {
        EventClient fallback = new EventClientFallbackFactory().create(cause);
        return assertThrows(expected, () -> fallback.getEvent(3L));
    }

    static java.util.stream.Stream<Throwable> outages() {
        return java.util.stream.Stream.of(new RuntimeException("refused"),
                new java.util.concurrent.TimeoutException(), mock(feign.FeignException.InternalServerError.class));
    }

    @ParameterizedTest
    @MethodSource("outages")
    void createFailsClosedOnOutage(Throwable cause) {
        call(cause, ServiceUnavailableException.class);
    }

    @Test
    void createKeepsNotFound() {
        call(mock(feign.FeignException.NotFound.class), ResourceNotFoundException.class);
    }
}
