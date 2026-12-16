package com.marketpulse.sentinel.api.exception;

import com.marketpulse.sentinel.replay.IncidentNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.ServletWebRequest;

import org.springframework.web.servlet.mvc.method.annotation
        .ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URI;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;

import java.time.Instant;

import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler
        extends ResponseEntityExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class
            );

    // =========================================
    // Application-specific exceptions
    // =========================================

    @ExceptionHandler(UnsupportedSymbolException.class)
    public ResponseEntity<ProblemDetail> handleUnsupportedSymbol(
            UnsupportedSymbolException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.UNSUPPORTED_SYMBOL,
                "The requested symbol is not supported.",
                request
        );
    }

    @ExceptionHandler(InvalidReplayRequestException.class)
    public ResponseEntity<ProblemDetail> handleInvalidReplayRequest(
            InvalidReplayRequestException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.INVALID_REPLAY_REQUEST,
                "The replay mode or speed multiplier is invalid.",
                request
        );
    }

    @ExceptionHandler(IncidentNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleIncidentNotFound(
            IncidentNotFoundException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.INCIDENT_NOT_FOUND,
                "The requested incident does not exist.",
                request
        );
    }

    @ExceptionHandler(IncidentNotCompletedException.class)
    public ResponseEntity<ProblemDetail> handleIncompleteIncident(
            IncidentNotCompletedException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.INCIDENT_NOT_COMPLETED,
                "Only completed incidents can be replayed.",
                request
        );
    }

    @ExceptionHandler(ReplayLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleReplayLimitExceeded(
            ReplayLimitExceededException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.REPLAY_LIMIT_EXCEEDED,
                "The replay exceeds the permitted event count "
                        + "or scheduled duration.",
                request
        );
    }

    @ExceptionHandler(ReplayCapacityExceededException.class)
    public ResponseEntity<ProblemDetail> handleReplayCapacityExceeded(
            ReplayCapacityExceededException exception,
            HttpServletRequest request
    ) {

        return buildResponse(
                ErrorCode.REPLAY_CAPACITY_EXCEEDED,
                "Maximum concurrent replay executions reached. "
                        + "Try again later.",
                request
        );
    }

    // =========================================
    // Generic request validation
    // =========================================

@ExceptionHandler(InvalidRequestException.class)
public ResponseEntity<ProblemDetail> handleInvalidRequest(
        InvalidRequestException exception,
        HttpServletRequest request
) {

    return buildResponse(
            ErrorCode.INVALID_REQUEST,
            "One or more request parameters are invalid.",
            request
    );
}

    // =========================================
    // Database exceptions
    // =========================================

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<ProblemDetail> handleDatabaseException(
            SQLException exception,
            HttpServletRequest request
    ) {

        log.error(
                "Database operation failed: path={}, "
                        + "exceptionType={}, sqlState={}, vendorCode={}",
                request.getRequestURI(),
                exception.getClass().getSimpleName(),
                exception.getSQLState(),
                exception.getErrorCode()
        );

        if (isDatabaseUnavailable(exception)) {

            return buildResponse(
                    ErrorCode.DATABASE_UNAVAILABLE,
                    "The database is temporarily unavailable.",
                    request
            );
        }

        return buildResponse(
                ErrorCode.DATABASE_ERROR,
                "A database operation could not be completed.",
                request
        );
    }

    // =========================================
    // Spring MVC validation exceptions
    // =========================================

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = createProblem(
                ErrorCode.VALIDATION_FAILED,
                "One or more request fields failed validation.",
                getRequestPath(request)
        );

        List<Map<String, String>> errors =
                exception.getBindingResult()
                        .getFieldErrors()
                        .stream()
                        .map(error -> Map.of(
                                "field", error.getField(),
                                "message", "Invalid field value"
                        ))
                        .toList();

        problem.setProperty("errors", errors);

        return mvcResponse(problem, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = createProblem(
                ErrorCode.MALFORMED_JSON,
                "The request body is missing or contains invalid JSON.",
                getRequestPath(request)
        );

        return mvcResponse(problem, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = createProblem(
                ErrorCode.METHOD_NOT_ALLOWED,
                "The HTTP method is not supported by this endpoint.",
                getRequestPath(request)
        );

        return mvcResponse(problem, headers);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ProblemDetail problem = createProblem(
                ErrorCode.UNSUPPORTED_MEDIA_TYPE,
                "The request content type is not supported.",
                getRequestPath(request)
        );

        return mvcResponse(problem, headers);
    }

    // =========================================
    // Remaining Spring MVC exceptions
    // =========================================

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception exception,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request
    ) {

        ErrorCode errorCode;

        String detail;

        switch (status.value()) {

            case 400 -> {

                errorCode = ErrorCode.INVALID_REQUEST;

                detail =
                        "One or more request parameters are invalid.";
            }

            case 404 -> {

                errorCode = ErrorCode.RESOURCE_NOT_FOUND;

                detail =
                        "The requested resource does not exist.";
            }

            case 405 -> {

                errorCode = ErrorCode.METHOD_NOT_ALLOWED;

                detail =
                        "The HTTP method is not supported.";
            }

            case 415 -> {

                errorCode = ErrorCode.UNSUPPORTED_MEDIA_TYPE;

                detail =
                        "The request content type is not supported.";
            }

            default -> {

                ProblemDetail problem =
                        ProblemDetail.forStatus(status);

                problem.setTitle(
                        status.is5xxServerError()
                                ? "Server Error"
                                : "Request Failed"
                );

                problem.setDetail(
                        status.is5xxServerError()
                                ? "An unexpected server error occurred."
                                : "The request could not be completed."
                );

                problem.setType(
                        URI.create("urn:marketpulse:error:http-"
                                + status.value())
                );

                problem.setInstance(
                        URI.create(getRequestPath(request))
                );

                problem.setProperty(
                        "errorCode",
                        "HTTP_" + status.value()
                );

                problem.setProperty(
                        "timestamp",
                        Instant.now().toString()
                );

                return mvcResponse(problem, headers);
            }
        }

        ProblemDetail problem = createProblem(
                errorCode,
                detail,
                getRequestPath(request)
        );

        return mvcResponse(problem, headers);
    }

    // =========================================
    // Unexpected exceptions
    // =========================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(
            Exception exception,
            HttpServletRequest request
    ) {

        log.error(
                "Unexpected application failure: "
                        + "path={}, exceptionType={}",
                request.getRequestURI(),
                exception.getClass().getName()
        );

        return buildResponse(
                ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred.",
                request
        );
    }

    // =========================================
    // Response construction helpers
    // =========================================

    private ResponseEntity<ProblemDetail> buildResponse(
            ErrorCode errorCode,
            String detail,
            HttpServletRequest request
    ) {

        ProblemDetail problem = createProblem(
                errorCode,
                detail,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(errorCode.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    private ProblemDetail createProblem(
            ErrorCode errorCode,
            String detail,
            String path
    ) {

        ProblemDetail problem =
                ProblemDetail.forStatusAndDetail(
                        errorCode.getStatus(),
                        detail
                );

        problem.setTitle(errorCode.getTitle());

        problem.setType(errorCode.getType());

        problem.setInstance(URI.create(path));

        problem.setProperty(
                "errorCode",
                errorCode.name()
        );

        problem.setProperty(
                "timestamp",
                Instant.now().toString()
        );

        return problem;
    }

    private ResponseEntity<Object> mvcResponse(
            ProblemDetail problem,
            HttpHeaders originalHeaders
    ) {

        HttpHeaders responseHeaders = new HttpHeaders();

        responseHeaders.putAll(originalHeaders);

        responseHeaders.setContentType(
                MediaType.APPLICATION_PROBLEM_JSON
        );

        return new ResponseEntity<>(
                problem,
                responseHeaders,
                HttpStatusCode.valueOf(problem.getStatus())
        );
    }

    private String getRequestPath(WebRequest request) {

        if (request instanceof ServletWebRequest servletRequest) {

            return servletRequest
                    .getRequest()
                    .getRequestURI();
        }

        return "/";
    }

    private boolean isDatabaseUnavailable(SQLException exception) {

        String sqlState = exception.getSQLState();

        return exception instanceof SQLTransientConnectionException
                || exception instanceof SQLNonTransientConnectionException
                || exception instanceof SQLRecoverableException
                || (sqlState != null && sqlState.startsWith("08"));
    }
    @ExceptionHandler(AnalyticsNotFoundException.class)
public ResponseEntity<ProblemDetail> handleAnalyticsNotFound(
        AnalyticsNotFoundException exception,
        HttpServletRequest request
) {

    return buildResponse(
            ErrorCode.ANALYTICS_NOT_FOUND,
            "Analytics are not available for this symbol.",
            request
    );
}
}