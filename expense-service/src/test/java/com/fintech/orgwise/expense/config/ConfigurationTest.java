package com.fintech.orgwise.expense.config;

import com.fintech.orgwise.expense.ExpenseServiceApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;

import static org.junit.jupiter.api.Assertions.*;

class ConfigurationTest {
    @Test
    void openApiDeclaresBearerSecurity() {
        var api = new OpenApiConfiguration().expenseOpenApi();
        assertEquals("bearer", api.getComponents().getSecuritySchemes().get("bearerAuth").getScheme());
        assertEquals("Orgwise Expense Service", api.getInfo().getTitle());
        assertFalse(api.getSecurity().isEmpty());
    }

    @ParameterizedTest(name = "main passes {0}")
    @ValueSource(strings = {"--a=1", "--b=2", "--c=3"})
    void mainStartsTheApplication(String arg) {
        try (var spring = Mockito.mockStatic(SpringApplication.class)) {
            ExpenseServiceApplication.main(new String[]{arg});
            spring.verify(() -> SpringApplication.run(ExpenseServiceApplication.class, new String[]{arg}));
        }
    }

    @Test
    void openApiRequiresBearerOnEveryOperation() {
        var requirements = new OpenApiConfiguration().expenseOpenApi().getSecurity();
        assertEquals(1, requirements.size());
        assertTrue(requirements.get(0).containsKey("bearerAuth"));
    }

    @Test
    void openApiDescribesAJwtAndReturnsIndependentCopies() {
        var configuration = new OpenApiConfiguration();
        var first = configuration.expenseOpenApi();
        assertEquals("JWT", first.getComponents().getSecuritySchemes().get("bearerAuth").getBearerFormat());
        assertNotSame(first, configuration.expenseOpenApi());
    }
}
