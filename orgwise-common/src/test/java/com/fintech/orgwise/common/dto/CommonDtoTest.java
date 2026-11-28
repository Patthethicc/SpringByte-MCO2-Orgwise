package com.fintech.orgwise.common.dto;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CommonDtoTest {

    @Test
    void okEnvelopeMarksSuccessAndStampsTheTime() {
        ApiResponseDTO<String> response = ApiResponseDTO.ok("done", "value");

        assertThat(response.success()).isTrue();
        assertThat(response.message()).isEqualTo("done");
        assertThat(response.data()).isEqualTo("value");
        assertThat(response.timestamp()).isNotNull();
    }

    @Test
    void okEnvelopeAcceptsNullData() {
        assertThat(ApiResponseDTO.ok("empty", null).data()).isNull();
    }

    @Test
    void pageResponseMapsContentAndMetadata() {
        var page = new PageImpl<>(List.of(1, 2), PageRequest.of(1, 2), 5);

        PageResponseDTO<String> response = PageResponseDTO.from(page, n -> "n" + n);

        assertThat(response.content()).containsExactly("n1", "n2");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void errorResponseCarriesStatusAndPath() {
        var error = new com.fintech.orgwise.common.exception.ErrorResponseDTO(
                java.time.Instant.now(), 409, "Conflict", "taken", "/api/v1/auth/register", null);

        assertThat(error.status()).isEqualTo(409);
        assertThat(error.path()).isEqualTo("/api/v1/auth/register");
    }
}
