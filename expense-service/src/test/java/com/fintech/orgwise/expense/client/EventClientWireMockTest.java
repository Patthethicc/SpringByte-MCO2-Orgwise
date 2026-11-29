package com.fintech.orgwise.expense.client;

import com.fintech.orgwise.common.exception.ResourceNotFoundException;
import com.fintech.orgwise.common.exception.ServiceUnavailableException;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.*;
import org.springframework.web.context.request.*;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

/** Real Feign clients against a stub server. */
@SpringBootTest
class EventClientWireMockTest {
    static final WireMockServer server = new WireMockServer(0);
    static {
        server.start();
    }

    @Autowired EventClient events;
    @Autowired IdentityClient identity;

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry registry) {
        registry.add("orgwise.clients.event-service.url", server::baseUrl);
        registry.add("orgwise.clients.identity-service.url", server::baseUrl);
    }

    @AfterAll
    static void stop() {
        server.stop();
    }

    @AfterEach
    void reset() {
        server.resetAll();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void getEventReadsBodyIgnoresExtrasAndForwardsToken() {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer abc");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        server.stubFor(get("/api/v1/internal/events/3")
                .willReturn(okJson("{\"id\":3,\"name\":\"F\",\"plannedBudget\":10.50,\"extra\":1}")));
        assertEquals("10.50", events.getEvent(3L).plannedBudget().toPlainString());
        server.verify(getRequestedFor(urlEqualTo("/api/v1/internal/events/3"))
                .withHeader("Authorization", equalTo("Bearer abc")));
    }

    @Test
    void getEventMaps404() {
        server.stubFor(get(anyUrl()).willReturn(notFound()));
        assertThrows(ResourceNotFoundException.class, () -> events.getEvent(3L));
    }

    @Test
    void getEventFailsClosedOnErrorAndTimeout() {
        server.stubFor(get(anyUrl()).willReturn(serverError()));
        assertThrows(ServiceUnavailableException.class, () -> events.getEvent(3L));
        server.stubFor(get(anyUrl()).willReturn(ok().withFixedDelay(3000)));
        assertThrows(ServiceUnavailableException.class, () -> events.getEvent(3L));
    }

    @Test
    void getOfficerReadsBodyAndFallsBackOnError() {
        server.stubFor(get("/api/v1/internal/officers/ana").willReturn(okJson(
                "{\"id\":7,\"username\":\"ana\",\"fullName\":\"Ana\",\"role\":\"ASSOCIATE\",\"active\":true}")));
        assertEquals("Ana", identity.getOfficer("ana").fullName());
        server.stubFor(get(anyUrl()).willReturn(serverError()));
        assertNull(identity.getOfficer("bob"));
    }

    @Test
    void getOfficerCallsTheUsernamePathAndForwardsTheToken() {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer abc");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        server.stubFor(get(anyUrl()).willReturn(okJson(
                "{\"id\":7,\"username\":\"ana\",\"role\":\"ASSOCIATE\",\"active\":false,\"email\":\"a@x.com\"}")));
        assertFalse(identity.getOfficer("ana").active());
        server.verify(getRequestedFor(urlEqualTo("/api/v1/internal/officers/ana"))
                .withHeader("Authorization", equalTo("Bearer abc")));
    }

    @Test
    void getOfficerKeepsUnknownOfficerAsNotFound() {
        server.stubFor(get(anyUrl()).willReturn(notFound()));
        assertThrows(com.fintech.orgwise.common.exception.ResourceNotFoundException.class,
                () -> identity.getOfficer("ghost"));
    }
}
