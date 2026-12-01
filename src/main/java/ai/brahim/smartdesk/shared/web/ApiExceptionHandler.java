package ai.brahim.smartdesk.shared.web;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(AdminOperationException.class)
    ResponseEntity<ApiError> handleAdminOperation(AdminOperationException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(ApiError.of(exception.getCode(), exception.getMessage()));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException exception) {
        SQLException sqlException = findSqlException(exception);
        int errorCode = sqlException == null ? 0 : Math.abs(sqlException.getErrorCode());
        HttpStatus status = switch (errorCode) {
            case 20002 -> HttpStatus.FORBIDDEN;
            case 20006, 20009, 20013, 20018, 20019, 20020, 20023, 20024, 1, 2290, 2291, 2292 -> HttpStatus.CONFLICT;
            case 20011, 20012 -> HttpStatus.NOT_FOUND;
            case 20022 -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        String code = switch (errorCode) {
            case 20002 -> "ACTOR_NOT_AUTHORIZED";
            case 20006 -> "CATEGORY_INACTIVE";
            case 20009 -> "DEPENDENCIES_EXIST";
            case 20011 -> "USER_NOT_FOUND";
            case 20012 -> "CATEGORY_NOT_FOUND";
            case 20013 -> "RESOURCE_BUSY";
            case 20018 -> "INVALID_ROLE_SPECIALIZATION";
            case 20019, 1 -> "DUPLICATE_EMAIL_OR_CATEGORY_CODE";
            case 20020 -> "CATEGORY_ALREADY_INACTIVE";
            case 20022 -> "INVALID_ACCOUNT_INPUT";
            case 20023 -> "EMPLOYEE_DEACTIVATION_UNRESOLVED";
            case 20024 -> "CATEGORY_ALREADY_ACTIVE";
            case 2290 -> "INVALID_DATA";
            case 2291, 2292 -> "REFERENCE_OR_DEPENDENCY_CONFLICT";
            default -> "PERSISTENCE_ERROR";
        };
        String message = code.equals("PERSISTENCE_ERROR")
                ? "The requested operation could not be completed"
                : code.replace('_', ' ').toLowerCase();
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }

    private static SQLException findSqlException(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof SQLException sqlException) return sqlException;
        }
        return null;
    }
}

