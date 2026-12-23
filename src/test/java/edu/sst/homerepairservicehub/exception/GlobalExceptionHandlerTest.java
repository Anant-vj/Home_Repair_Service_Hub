package edu.sst.homerepairservicehub.exception;

import edu.sst.homerepairservicehub.dto.ErrorResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @SuppressWarnings("unchecked")
    void handleParameterValidationExtractsConstraintViolationFieldNames() {
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(path.toString()).thenReturn("searchByTag.tag");
        when(violation.getPropertyPath()).thenReturn(path);
        when(violation.getMessage()).thenReturn("tag must not be blank");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profiles/search");
        ResponseEntity<ErrorResponse> response = handler.handleParameterValidation(
                new ConstraintViolationException(Set.of(violation)),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
        assertThat(response.getBody().path()).isEqualTo("/api/profiles/search");
        assertThat(response.getBody().errors()).containsEntry("tag", "tag must not be blank");
    }

    @Test
    void handleInvalidRequestIncludesFieldErrorsOrEmptyMap() {
        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/profiles/1");

        ResponseEntity<ErrorResponse> withField = handler.handleInvalidRequest(
                new InvalidRequestException("name", "name must not be null"),
                request
        );
        assertThat(withField.getBody()).isNotNull();
        assertThat(withField.getBody().errors()).containsEntry("name", "name must not be null");

        ResponseEntity<ErrorResponse> withoutField = handler.handleInvalidRequest(
                new InvalidRequestException("Invalid payload"),
                request
        );
        assertThat(withoutField.getBody()).isNotNull();
        assertThat(withoutField.getBody().errors()).isEmpty();
    }

    @Test
    void catchAllReturnsSafeInternalServerError() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/profiles");

        ResponseEntity<ErrorResponse> response = handler.catchAll(
                new RuntimeException("database connection string leaked"),
                request
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(500);
        assertThat(response.getBody().message()).isEqualTo("Internal server error");
        assertThat(response.getBody().path()).isEqualTo("/api/profiles");
        assertThat(response.getBody().errors()).isEmpty();
    }
}
