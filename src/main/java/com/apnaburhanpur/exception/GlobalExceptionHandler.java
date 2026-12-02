package com.apnaburhanpur.exception;

import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private ResponseEntity<Map<String, String>> err(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("error", msg));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(ResourceNotFoundException e) {
        return err(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> api(ApiException e) {
        return err(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> badJson(Exception e) {
        return err(HttpStatus.BAD_REQUEST, "Galat ya khali data bheja gaya");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> tooBig(Exception e) {
        return err(HttpStatus.PAYLOAD_TOO_LARGE, "Photo 3 MB se chhoti honi chahiye");
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<Map<String, String>> noPart(Exception e) {
        return err(HttpStatus.BAD_REQUEST, "Photo (file) nahi mili");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> badParam(Exception e) {
        return err(HttpStatus.BAD_REQUEST, "Galat value bheji gayi");
    }

    // Browser mein POST wala link kholne par ab Whitelabel page nahi, saaf message aayega
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, String>> wrongMethod(HttpRequestMethodNotSupportedException e) {
        return err(HttpStatus.METHOD_NOT_ALLOWED,
                "Ye link browser mein khol kar nahi chalta (" + e.getMethod() + " allowed nahi). Website ke andar se use karein.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<Map<String, String>> wrongType(Exception e) {
        return err(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Galat data type bheja gaya");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, String>> noResource(Exception e) {
        return err(HttpStatus.NOT_FOUND, "Ye page ya file nahi mili");
    }

    // Baaki koi bhi anjaan error: 500 + saaf JSON (asli wajah STS Console mein dikhegi)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> other(Exception e) {
        log.error("Unexpected error", e);
        return err(HttpStatus.INTERNAL_SERVER_ERROR, "Server mein gadbad hui, thodi der baad try karein");
    }
}
