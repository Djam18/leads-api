package bj.acc.api.users;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = {AccountsController.class, AccountLinkController.class})
class AccountErrors {

    @ExceptionHandler(AccountProblem.class)
    ResponseEntity<ErrorResponse> handle(AccountProblem problem) {
        return ResponseEntity.status(problem.status()).cacheControl(CacheControl.noStore())
                .body(new ErrorResponse(problem.code(), problem.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErrorResponse> invalid() {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(new ErrorResponse("ACCOUNT_INVALID_REQUEST", "Vérifiez les champs saisis."));
    }

    record ErrorResponse(String code, String message) {}
}
