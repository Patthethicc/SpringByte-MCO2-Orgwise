# API gateway verification

Run `./mvnw -pl api-gateway -am verify`. The route integration suite starts the gateway and gives it HTTP fixtures through Spring’s simple discovery client. Postman folder 02 checks the same paths with group services registered in Eureka.

| Behavior | Cases and expected results | Test source |
| --- | --- | --- |
| Routing | All five domain destinations resolve by service ID. Method, query, path and bearer header survive forwarding. Unknown routes return 404 and unavailable backends return 503. | GatewayRoutingIntegrationTest, ApiGatewayApplicationTest |
| Authentication | Public login and registration proceed. Missing, expired and wrong-key JWTs return 401. A valid JWT preserves the domain service’s own 403. | JwtAuthenticationFilterTest, GatewayRoutingIntegrationTest |
| Internal paths | Authenticated requests to internal paths return 404. Internal segments within public prefixes and case variants are blocked. Public paths and lookalike segments proceed. | InternalPathBlockFilterTest, GatewayRoutingIntegrationTest |
| CORS | The configured SPA origin can preflight without a token and receives the allow-origin header on ordinary requests. Unlisted origins fail preflight. | GatewayRoutingIntegrationTest |
| Swagger and health | Five domain documents appear in Swagger. Returned specs use the gateway origin and omit internal paths. An unavailable spec returns 503. Health is public. | ApiGatewayApplicationTest, GatewayRoutingIntegrationTest |
