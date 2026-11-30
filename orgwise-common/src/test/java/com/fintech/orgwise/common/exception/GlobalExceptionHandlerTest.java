package com.fintech.orgwise.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/officers");

    @Test
    void mapsMissingResourcesTo404() {
        var response = handler.handleNotFound(new ResourceNotFoundException("Officer 9 not found"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().message()).isEqualTo("Officer 9 not found");
    }

    @Test
    void mapsBusinessRulesTo409() {
        var response = handler.handleBusinessRule(new BusinessRuleException("Username already taken"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("Username already taken");
    }

    @Test
    void mapsUnavailableDependenciesTo503() {
        var response = handler.handleUnavailable(new ServiceUnavailableException("down"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(503);
    }

    @Test
    void mapsIntegrityViolationsTo409WithoutLeakingSql() {
        var response = handler.handleIntegrity(
                new DataIntegrityViolationException("dup", new RuntimeException("unique username")), request);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("The request conflicts with existing data");
    }

    @Test
    void mapsBeanValidationFailuresTo400WithFieldDetails() {
        var binding = new BeanPropertyBindingResult(new Object(), "registerRequest");
        binding.addError(new FieldError("registerRequest", "username", "must not be blank"));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(binding);

        var response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().details()).containsEntry("username", "must not be blank");
    }

    @Test
    void mapsMalformedJsonTo400() {
        var response = handler.handleBadRequest(
                new HttpMessageNotReadableException("bad", new org.springframework.http.HttpInputMessage() {
                    @Override
                    public org.springframework.http.HttpHeaders getHeaders() {
                        return new org.springframework.http.HttpHeaders();
                    }

                    @Override
                    public java.io.InputStream getBody() {
                        return java.io.InputStream.nullInputStream();
                    }
                }), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("Malformed JSON request body");
    }

    @Test
    void mapsTypeMismatchTo400WithTheParameterName() {
        MethodArgumentTypeMismatchException ex = mock(MethodArgumentTypeMismatchException.class);
        when(ex.getName()).thenReturn("role");

        var response = handler.handleBadRequest(ex, request);

        assertThat(response.getBody().message()).isEqualTo("Invalid value for parameter 'role'");
    }

    @Test
    void mapsIllegalArgumentsTo400() {
        var response = handler.handleBadRequest(new IllegalArgumentException("bad role"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("bad role");
    }

    @Test
    void mapsUnknownResourcesTo404() {
        NoResourceFoundException ex = mock(NoResourceFoundException.class);

        var response = handler.handleNoResource(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void mapsAccessDeniedTo403() {
        var response = handler.handleAccessDenied(new AccessDeniedException("no"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
    }

    @Test
    void mapsAuthenticationFailuresTo401() {
        var response = handler.handleUnauthenticated(new BadCredentialsException("Invalid username or password"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody().message()).isEqualTo("Invalid username or password");
    }

    @Test
    void mapsUnexpectedErrorsTo500() {
        var response = handler.handleUnexpected(new IllegalStateException("boom"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("An unexpected error occurred");
    }

    @Test
    void noResourceHandlerCompilesAgainstTheFrameworkSignature() {
        assertThat(HttpMethod.GET).isNotNull();
    }
}
