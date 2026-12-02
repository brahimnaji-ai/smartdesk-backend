package ai.brahim.smartdesk.shared.web;

import ai.brahim.smartdesk.ticket.domain.InvalidTicketOperationException;
import ai.brahim.smartdesk.ticket.service.TicketOperationException;
import ai.brahim.smartdesk.notification.service.NotificationNotFoundException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import jakarta.validation.ConstraintViolationException;

import java.sql.SQLException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(AdminOperationException.class)
    ResponseEntity<ApiError> handleAdminOperation(AdminOperationException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(ApiError.of(exception.getCode(), exception.getMessage()));
    }

    @ExceptionHandler(TicketOperationException.class)
    ResponseEntity<ApiError> handleTicketOperation(TicketOperationException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(ApiError.of(exception.getCode(), exception.getMessage()));
    }

    @ExceptionHandler(NotificationNotFoundException.class)
    ResponseEntity<ApiError> handleNotificationNotFound(NotificationNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiError.of("NOTIFICATION_NOT_FOUND", exception.getMessage()));
    }

    @ExceptionHandler(InvalidTicketOperationException.class)
    ResponseEntity<ApiError> handleInvalidTicketOperation(InvalidTicketOperationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of("INVALID_TRANSITION", exception.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
            HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> handleInvalidRequest(Exception exception) {
        return ResponseEntity.badRequest().body(ApiError.of("INVALID_REQUEST", "Request parameters are invalid"));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> handleDataAccess(DataAccessException exception) {
        SQLException sqlException = findSqlException(exception);
        int errorCode = sqlException == null ? 0 : Math.abs(sqlException.getErrorCode());
        HttpStatus status = switch (errorCode) {
            case 20002 -> HttpStatus.FORBIDDEN;
            case 20001, 20003, 20006, 20009, 20013, 20017, 20018, 20019, 20020,
                    20023, 20024, 1, 2290, 2291, 2292 -> HttpStatus.CONFLICT;
            case 20010, 20011, 20012 -> HttpStatus.NOT_FOUND;
            case 20004, 20005, 20014, 20015, 20016, 20022 -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        String code = switch (errorCode) {
            case 20001 -> "INVALID_TRANSITION";
            case 20002 -> "ACTOR_NOT_AUTHORIZED";
            case 20003 -> "TECHNICIAN_NOT_ELIGIBLE";
            case 20004 -> "REASON_REQUIRED";
            case 20005 -> "SOLUTION_REQUIRED";
            case 20006 -> "CATEGORY_INACTIVE";
            case 20009 -> "DEPENDENCIES_EXIST";
            case 20010 -> "TICKET_NOT_FOUND";
            case 20011 -> "USER_NOT_FOUND";
            case 20012 -> "CATEGORY_NOT_FOUND";
            case 20013 -> "RESOURCE_BUSY";
            case 20014 -> "INVALID_AUDIT_CONTEXT_ID";
            case 20015 -> "INVALID_PRIORITY";
            case 20016 -> "REASON_TOO_LONG";
            case 20017 -> "SAME_TECHNICIAN";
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
        String message = switch (code) {
            case "INVALID_TRANSITION" -> "The operation is not allowed in the current ticket state";
            case "ACTOR_NOT_AUTHORIZED" -> "You are not authorized for this operation";
            case "TICKET_NOT_FOUND" -> "Ticket not found";
            case "USER_NOT_FOUND" -> "User not found";
            case "CATEGORY_NOT_FOUND" -> "Category not found";
            case "PERSISTENCE_ERROR" -> "The requested operation could not be completed";
            default -> code.replace('_', ' ').toLowerCase();
        };
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }

    private static SQLException findSqlException(Throwable throwable) {
        for (Throwable current = throwable; current != null; current = current.getCause()) {
            if (current instanceof SQLException sqlException) return sqlException;
        }
        return null;
    }
}

