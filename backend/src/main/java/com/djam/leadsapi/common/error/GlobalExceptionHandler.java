package com.djam.leadsapi.common.error;

import com.djam.leadsapi.common.error.ApiExceptions.DomainProblemException;
import com.djam.leadsapi.common.web.CorrelationIdFilter;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    public record FieldViolation(String field, String message) {
    }

    @ExceptionHandler(DomainProblemException.class)
    public ResponseEntity<ProblemDetail> handleDomainProblem(DomainProblemException ex, HttpServletRequest request) {
        ProblemDetail pd = buildProblem(ex.status(), ex.type(), ex.title(), ex.getMessage(), request);
        return problemResponse(ex.status(), pd);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ProblemDetail> handleOptimisticLock(Exception ex, HttpServletRequest request) {
        ProblemDetail pd = buildProblem(
                HttpStatus.CONFLICT,
                URI.create("urn:problem-type:leads-api:concurrent-modification"),
                "Concurrent modification conflict",
                "Lead has already been claimed or modified by another advisor.",
                request);
        return problemResponse(HttpStatus.CONFLICT, pd);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ProblemDetail> handleMissingHeader(MissingRequestHeaderException ex, HttpServletRequest request) {
        if ("Idempotency-Key".equalsIgnoreCase(ex.getHeaderName())) {
            ProblemDetail pd = buildProblem(
                    HttpStatus.BAD_REQUEST,
                    URI.create("urn:problem-type:leads-api:missing-idempotency-key"),
                    "Missing Idempotency-Key header",
                    "Header 'Idempotency-Key' is mandatory on POST /api/v1/leads.",
                    request);
            return problemResponse(HttpStatus.BAD_REQUEST, pd);
        }
        ProblemDetail pd = buildProblem(
                HttpStatus.BAD_REQUEST,
                URI.create("urn:problem-type:leads-api:bad-request"),
                "Missing required header",
                "Required header '" + ex.getHeaderName() + "' is missing.",
                request);
        return problemResponse(HttpStatus.BAD_REQUEST, pd);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparing(err -> err.getField()))
                .map(err -> new FieldViolation(err.getField(), err.getDefaultMessage()))
                .toList();
        ProblemDetail pd = buildProblem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                URI.create("urn:problem-type:leads-api:validation-error"),
                "Request validation failed",
                "One or more fields failed validation constraints.",
                request);
        pd.setProperty("errors", violations);
        return problemResponse(HttpStatus.UNPROCESSABLE_CONTENT, pd);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex, HttpServletRequest request) {
        List<Map<String, String>> violations = ex.getConstraintViolations().stream()
                .map(cv -> Map.of("field", cv.getPropertyPath().toString(), "message", cv.getMessage()))
                .toList();
        ProblemDetail pd = buildProblem(
                HttpStatus.UNPROCESSABLE_CONTENT,
                URI.create("urn:problem-type:leads-api:validation-error"),
                "Request validation failed",
                "Query or parameter constraints failed.",
                request);
        pd.setProperty("errors", violations);
        return problemResponse(HttpStatus.UNPROCESSABLE_CONTENT, pd);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleMalformedInput(Exception ex, HttpServletRequest request) {
        ProblemDetail pd = buildProblem(
                HttpStatus.BAD_REQUEST,
                URI.create("urn:problem-type:leads-api:malformed-request"),
                "Malformed request payload",
                "Request payload or parameter type could not be parsed.",
                request);
        return problemResponse(HttpStatus.BAD_REQUEST, pd);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ProblemDetail pd = buildProblem(
                HttpStatus.FORBIDDEN,
                URI.create("urn:problem-type:leads-api:access-denied"),
                "Resource access denied",
                "You do not have permission to modify this resource.",
                request);
        return problemResponse(HttpStatus.FORBIDDEN, pd);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("unhandled_exception path={}", request.getRequestURI(), ex);
        ProblemDetail pd = buildProblem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                URI.create("urn:problem-type:leads-api:internal-error"),
                "Internal server error",
                "An unexpected error occurred while processing the request.",
                request);
        return problemResponse(HttpStatus.INTERNAL_SERVER_ERROR, pd);
    }

    public static ProblemDetail buildProblem(
            HttpStatus status,
            URI type,
            String title,
            String detail,
            HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(type);
        pd.setTitle(title);
        pd.setInstance(URI.create(request.getRequestURI()));
        String cid = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (cid != null) {
            pd.setProperty("correlationId", cid);
        }
        return pd;
    }

    private static ResponseEntity<ProblemDetail> problemResponse(HttpStatus status, ProblemDetail pd) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(pd);
    }
}
