package com.fintech.orgwise.gateway;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fintech.orgwise.common.security.JwtUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.hamcrest.Matchers.containsInAnyOrder;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.cloud.config.enabled=false")
@ActiveProfiles("test")
class GatewayRoutingIntegrationTest {

    private static final JsonMapper JSON = new JsonMapper();
    private static final String SPA_ORIGIN = "http://localhost:3000";
    private static final String TEST_LOGIN = """
            {"username":"finance","password":"test-password"}
            """;
    private static final Map<String, String> DOCUMENTED_PATHS = Map.of(
            "identity-service", "/api/v1/auth/login",
            "event-service", "/api/v1/events",
            "expense-service", "/api/v1/expenses",
            "treasury-service", "/api/v1/treasury",
            "reporting-service", "/api/v1/reports/summary");
    private static final Map<String, HttpServer> UPSTREAMS = new LinkedHashMap<>();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtUtil jwtUtil;

    @Value("${jwt.secret}")
    private String signingSecret;

    private WebTestClient client;

    @DynamicPropertySource
    static void registerFixtureInstances(DynamicPropertyRegistry registry) {
        DOCUMENTED_PATHS.forEach((service, apiPath) -> {
            HttpServer upstream = fakeUpstream(service, apiPath);
            UPSTREAMS.put(service, upstream);
            registry.add("spring.cloud.discovery.client.simple.instances." + service + "[0].uri",
                    () -> "http://127.0.0.1:" + upstream.getAddress().getPort());
        });
    }

    @AfterAll
    static void stopFixtureInstances() {
        UPSTREAMS.values().forEach(upstream -> upstream.stop(0));
    }

    @BeforeEach
    void connectToGateway() {
        client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    @ParameterizedTest
    @CsvSource({
            "/api/v1/auth/me, identity-service",
            "/api/v1/officers/me, identity-service",
            "/api/v1/admin/officers, identity-service",
            "/api/v1/events, event-service",
            "/api/v1/expenses, expense-service",
            "/api/v1/treasury, treasury-service",
            "/api/v1/transfers?status=COMPLETED&page=2, treasury-service",
            "/api/v1/reports/events/7, reporting-service"
    })
    void selectsServiceByPathAndPreservesTheRequest(String path, String service) {
        String token = jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L);

        client.get().uri(path).headers(headers -> headers.setBearerAuth(token)).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.service").isEqualTo(service)
                .jsonPath("$.uri").isEqualTo(path)
                .jsonPath("$.authorization").isEqualTo("Bearer " + token);
    }

    @ParameterizedTest
    @CsvSource({
            "login, 200",
            "register, 201"
    })
    void routesPublicAuthPostsToIdentity(String endpoint, int status) {
        String path = "/api/v1/auth/" + endpoint;

        client.post().uri(path).contentType(MediaType.APPLICATION_JSON).bodyValue(TEST_LOGIN).exchange()
                .expectStatus().isEqualTo(status)
                .expectBody()
                .jsonPath("$.service").isEqualTo("identity-service")
                .jsonPath("$.uri").isEqualTo(path)
                .jsonPath("$.method").isEqualTo("POST")
                .jsonPath("$.requestBody").isEqualTo(TEST_LOGIN)
                .jsonPath("$.authorization").doesNotExist();
    }

    @Test
    void challengesMissingTokenOnTheTreasuryApi() {
        client.get().uri("/api/v1/treasury").exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
    }

    @Test
    void rejectsExpiredToken() {
        String expired = Jwts.builder()
                .setSubject("finance")
                .claim(JwtUtil.ROLE_CLAIM, "FINANCE_HEAD")
                .claim(JwtUtil.OFFICER_ID_CLAIM, 3L)
                .setExpiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(signingSecret)), SignatureAlgorithm.HS256)
                .compact();

        client.get().uri("/api/v1/treasury").headers(headers -> headers.setBearerAuth(expired)).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void rejectsTokenSignedByAnotherKey() {
        String untrusted = Jwts.builder()
                .setSubject("finance")
                .claim(JwtUtil.ROLE_CLAIM, "FINANCE_HEAD")
                .claim(JwtUtil.OFFICER_ID_CLAIM, 3L)
                .setExpiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.secretKeyFor(SignatureAlgorithm.HS256), SignatureAlgorithm.HS256)
                .compact();

        client.get().uri("/api/v1/treasury").headers(headers -> headers.setBearerAuth(untrusted)).exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void preservesTheUpstreamRoleDecision() {
        String token = jwtUtil.generateToken("associate", "ASSOCIATE", 4L);

        client.get().uri("/api/v1/treasury").headers(headers -> headers.setBearerAuth(token)).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.service").isEqualTo("treasury-service");
    }

    @Test
    void blocksInternalPathsEvenWithAValidToken() {
        String token = jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L);

        client.get().uri("/api/v1/internal/treasury/aggregate")
                .headers(headers -> headers.setBearerAuth(token)).exchange()
                .expectStatus().isNotFound().expectBody().isEmpty();
    }

    @Test
    void blocksInternalSegmentsWithinAnOtherwisePublicRoute() {
        String token = jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L);
        var internalPath = URI.create("http://localhost:" + port + "/api/v1/treasury/%69nternal/aggregate");

        client.get().uri(internalPath).headers(headers -> headers.setBearerAuth(token)).exchange()
                .expectStatus().isNotFound().expectBody().isEmpty();
    }

    @Test
    void allowsSpaPreflightWithoutAToken() {
        client.options().uri("/api/v1/treasury")
                .header(HttpHeaders.ORIGIN, SPA_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization")
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, SPA_ORIGIN)
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS, "authorization");
    }

    @Test
    void deniesUnlistedPreflightOrigin() {
        client.options().uri("/api/v1/treasury")
                .header(HttpHeaders.ORIGIN, "https://unlisted.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization")
                .exchange().expectStatus().isForbidden()
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN);
    }

    @Test
    void addsCorsHeaderOnAuthorizedSpaRequest() {
        String token = jwtUtil.generateToken("finance", "FINANCE_HEAD", 3L);

        client.get().uri("/api/v1/treasury")
                .header(HttpHeaders.ORIGIN, SPA_ORIGIN)
                .headers(headers -> headers.setBearerAuth(token))
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, SPA_ORIGIN);
    }

    @Test
    void swaggerUiAdvertisesAllFiveServiceDocuments() {
        client.get().uri("/swagger-ui.html").exchange()
                .expectStatus().is3xxRedirection()
                .expectHeader().valueMatches(HttpHeaders.LOCATION, ".*/swagger-ui/index.html.*");
        client.get().uri("/swagger-ui/index.html").exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_HTML);
        client.get().uri("/v3/api-docs/swagger-config").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.urls[*].url").value(containsInAnyOrder(
                        "/openapi/identity-service.json",
                        "/openapi/event-service.json",
                        "/openapi/expense-service.json",
                        "/openapi/treasury-service.json",
                        "/openapi/reporting-service.json"));
    }

    @ParameterizedTest
    @CsvSource({
            "identity-service, /api/v1/auth/login",
            "event-service, /api/v1/events",
            "expense-service, /api/v1/expenses",
            "treasury-service, /api/v1/treasury",
            "reporting-service, /api/v1/reports/summary"
    })
    void servesPublicDocumentationForEachService(String service, String operationPath) {
        client.get().uri("/openapi/" + service + ".json").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.info.title").isEqualTo(service)
                .jsonPath("$.servers[0].url").isEqualTo("/")
                .jsonPath("$.paths['" + operationPath + "']").exists()
                .jsonPath("$.paths['/api/v1/internal/fixture']").doesNotExist();
    }

    private static HttpServer fakeUpstream(String service, String documentedPath) {
        try {
            HttpServer upstream = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            upstream.createContext("/v3/api-docs", request -> {
                ObjectNode response = JSON.createObjectNode().put("openapi", "3.1.0");
                response.putObject("info").put("title", service).put("version", "test");
                response.putArray("servers").addObject().put("url", "http://internal.example");
                var paths = response.putObject("paths");
                paths.putObject(documentedPath);
                paths.putObject("/api/v1/internal/fixture");
                respond(request, 200, response);
            });
            upstream.createContext("/", request -> {
                String authorization = request.getRequestHeaders().getFirst(HttpHeaders.AUTHORIZATION);
                String path = request.getRequestURI().getPath();
                ObjectNode response = JSON.createObjectNode()
                        .put("service", service)
                        .put("uri", request.getRequestURI().toString())
                        .put("method", request.getRequestMethod())
                        .put("authorization", authorization)
                        .put("requestBody", new String(request.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

                int status = 200;
                if ("/api/v1/auth/register".equals(path)) {
                    status = 201;
                } else if ("/api/v1/treasury".equals(path) && authorization != null
                        && parseFixtureRole(authorization).equals("ASSOCIATE")) {
                    status = 403;
                }
                respond(request, status, response);
            });
            upstream.start();
            return upstream;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String parseFixtureRole(String authorization) {
        // The gateway already verified the signature. The fixture reads the role only to
        // model the service collaboration and return a distinct upstream response.
        String payload = authorization.split("\\.")[1];
        return JSON.readTree(Decoders.BASE64URL.decode(payload)).get(JwtUtil.ROLE_CLAIM).asString();
    }

    private static void respond(HttpExchange request, int status, ObjectNode response) throws IOException {
        byte[] body = JSON.writeValueAsBytes(response);
        request.getResponseHeaders().set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        request.sendResponseHeaders(status, body.length);
        try (var output = request.getResponseBody()) {
            output.write(body);
        }
    }
}
