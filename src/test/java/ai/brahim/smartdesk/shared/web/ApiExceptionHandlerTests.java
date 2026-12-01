package ai.brahim.smartdesk.shared.web;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTests {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsInactiveSpecializationCategoryToConflictWithoutExposingOracleText() {
        DataAccessException exception = oracleFailure(20006, "raw oracle detail");

        var response = handler.handleDataAccess(exception);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("CATEGORY_INACTIVE", response.getBody().code());
        assertEquals(false, response.getBody().message().contains("raw oracle detail"));
    }

    @Test
    void mapsDependencyConflictToStableBusinessError() {
        var response = handler.handleDataAccess(oracleFailure(20009, "ticket dependency"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("DEPENDENCIES_EXIST", response.getBody().code());
    }

    @Test
    void mapsDuplicateEmailToConflict() {
        var response = handler.handleDataAccess(oracleFailure(20019, "duplicate email"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("DUPLICATE_EMAIL_OR_CATEGORY_CODE", response.getBody().code());
    }

    @Test
    void mapsUnresolvedEmployeeDeactivationToConflict() {
        var response = handler.handleDataAccess(oracleFailure(20023, "policy pending"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("EMPLOYEE_DEACTIVATION_UNRESOLVED", response.getBody().code());
    }

    private static DataAccessException oracleFailure(int errorCode, String message) {
        SQLException sqlException = new SQLException(message, "72000", errorCode);
        return new org.springframework.jdbc.UncategorizedSQLException("operation", "call", sqlException);
    }
}

