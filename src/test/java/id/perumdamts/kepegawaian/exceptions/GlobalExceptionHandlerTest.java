package id.perumdamts.kepegawaian.exceptions;

import id.perumdamts.kepegawaian.dto.commons.ErrorResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void accessDeniedReturns403() {
        ResponseEntity<?> response = handler.handleAccessDenied(new AuthorizationDeniedException("Access Denied"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        ErrorResult body = assertInstanceOf(ErrorResult.class, response.getBody());
        assertEquals(403, body.getStatus());
        assertTrue(body.getErrors().contains("Access Denied"));
    }
}
