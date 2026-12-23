package com.cs7.hcm.errors;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

@RestControllerAdvice
class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleApp(AppException ex) {
        return respond(ex.status(), ex.code());
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(new ErrorResponse(firstMessage(ex.getBindingResult())));
    }

    // The only typed path variable in the API is the numeric id.
    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return respond(HttpStatusCode.valueOf(400), ErrorCode.ID_MUST_BE_NUMBER);
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return respond(HttpStatusCode.valueOf(400), ErrorCode.INVALID_REQUEST);
    }

    // The import is the only upload in the API.
    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleTooLarge(MaxUploadSizeExceededException ex) {
        return respond(HttpStatusCode.valueOf(413), ErrorCode.IMPORT_FILE_TOO_LARGE);
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleBadUpload(MultipartException ex) {
        return respond(HttpStatusCode.valueOf(400), ErrorCode.INVALID_REQUEST);
    }

    @ExceptionHandler
    ResponseEntity<ErrorResponse> handleOther(Exception ex) {
        // Spring's own web exceptions (unknown path, wrong method or media type) know their status.
        if (ex instanceof org.springframework.web.ErrorResponse web && web.getStatusCode().is4xxClientError()) {
            return respond(web.getStatusCode(), ErrorCode.INVALID_REQUEST);
        }
        log.error("Unhandled error", ex);
        return respond(HttpStatusCode.valueOf(500), ErrorCode.INTERNAL_SERVER_ERROR);
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatusCode status, ErrorCode code) {
        return ResponseEntity.status(status).body(new ErrorResponse(code.message()));
    }

    // Bean Validation reports violations in no fixed order; show the topmost form field's one.
    private static String firstMessage(BindingResult result) {
        Object target = result.getTarget();
        List<String> order = target == null || !target.getClass().isRecord()
                ? List.of()
                : Arrays.stream(target.getClass().getRecordComponents()).map(c -> c.getName()).toList();
        return result.getFieldErrors().stream()
                .min(Comparator.comparingInt((FieldError e) -> order.indexOf(e.getField())))
                .map(FieldError::getDefaultMessage)
                .orElse(ErrorCode.INVALID_REQUEST.message());
    }
}
