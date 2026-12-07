package com.djam.leadsapi.common.error;

import java.net.URI;
import org.springframework.http.HttpStatus;

public final class ApiExceptions {

    private ApiExceptions() {
    }

    public abstract static class DomainProblemException extends RuntimeException {
        private final HttpStatus status;
        private final URI type;
        private final String title;

        protected DomainProblemException(HttpStatus status, String typeSlug, String title, String detail) {
            super(detail);
            this.status = status;
            this.type = URI.create("urn:problem-type:leads-api:" + typeSlug);
            this.title = title;
        }

        public HttpStatus status() {
            return status;
        }

        public URI type() {
            return type;
        }

        public String title() {
            return title;
        }
    }

    public static final class MissingIdempotencyKeyException extends DomainProblemException {
        public MissingIdempotencyKeyException(String detail) {
            super(HttpStatus.BAD_REQUEST, "missing-idempotency-key", "Missing Idempotency-Key header", detail);
        }
    }

    public static final class InvalidCursorException extends DomainProblemException {
        public InvalidCursorException(String detail) {
            super(HttpStatus.BAD_REQUEST, "invalid-cursor", "Invalid pagination cursor", detail);
        }
    }

    public static final class AuthenticationFailedException extends DomainProblemException {
        public AuthenticationFailedException(String detail) {
            super(HttpStatus.UNAUTHORIZED, "authentication-required", "Authentication required", detail);
        }
    }

    public static final class ResourceAccessDeniedException extends DomainProblemException {
        public ResourceAccessDeniedException(String detail) {
            super(HttpStatus.FORBIDDEN, "access-denied", "Resource access denied", detail);
        }
    }

    public static final class ResourceNotFoundException extends DomainProblemException {
        public ResourceNotFoundException(String detail) {
            super(HttpStatus.NOT_FOUND, "resource-not-found", "Resource not found", detail);
        }
    }

    public static final class ConcurrentModificationException extends DomainProblemException {
        public ConcurrentModificationException(String detail) {
            super(HttpStatus.CONFLICT, "concurrent-modification", "Concurrent modification conflict", detail);
        }
    }

    public static final class DuplicateResourceException extends DomainProblemException {
        public DuplicateResourceException(String detail) {
            super(HttpStatus.CONFLICT, "duplicate-resource", "Duplicate resource conflict", detail);
        }
    }

    public static final class InvalidStatusTransitionException extends DomainProblemException {
        public InvalidStatusTransitionException(String detail) {
            super(HttpStatus.CONFLICT, "invalid-status-transition", "Invalid lead status transition", detail);
        }
    }

    public static final class IdempotencyPayloadMismatchException extends DomainProblemException {
        public IdempotencyPayloadMismatchException(String detail) {
            super(HttpStatus.UNPROCESSABLE_CONTENT, "idempotency-payload-mismatch",
                    "Idempotency-Key payload mismatch", detail);
        }
    }

    public static final class DomainValidationException extends DomainProblemException {
        public DomainValidationException(String detail) {
            super(HttpStatus.UNPROCESSABLE_CONTENT, "validation-error", "Request validation failed", detail);
        }
    }
}
