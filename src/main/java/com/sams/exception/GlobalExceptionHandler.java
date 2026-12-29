package com.sams.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest req, Model model) {
        return respond(req, model, HttpStatus.NOT_FOUND, "Resource Not Found", ex.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleNoStaticResource(NoResourceFoundException ex, HttpServletRequest req, Model model) {
        return respond(req, model, HttpStatus.NOT_FOUND, "Page Not Found", "The requested page could not be found.");
    }

    @ExceptionHandler({DuplicateResourceException.class, DuplicateKeyException.class})
    public Object handleDuplicate(Exception ex, HttpServletRequest req, Model model) {
        String msg = ex instanceof DuplicateResourceException ? ex.getMessage()
                : "A record with the same unique identifier already exists.";
        return respond(req, model, HttpStatus.CONFLICT, "Duplicate Record", msg);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public Object handleBusinessRule(BusinessRuleException ex, HttpServletRequest req, Model model) {
        return respond(req, model, HttpStatus.BAD_REQUEST, "Validation / Rule Error", ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest req, Model model) {
        return respond(req, model, HttpStatus.FORBIDDEN, "Access Denied",
                ex.getMessage() != null ? ex.getMessage() : "You do not have permission to access this resource.");
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest req, Model model) {
        log.error("Unhandled error on {} {}: {}", req.getMethod(), req.getRequestURI(), ex.getMessage(), ex);
        return respond(req, model, HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected Error",
                "An unexpected error occurred while processing your request. Please try again.");
    }

    private Object respond(HttpServletRequest req, Model model, HttpStatus status, String title, String message) {
        String uri = req.getRequestURI();
        String accept = req.getHeader("Accept");
        if (uri.startsWith("/api/") || (accept != null && accept.contains("application/json") && !accept.contains("text/html"))) {
            return ResponseEntity.status(status).body(Map.of(
                    "timestamp", Instant.now().toString(),
                    "status", status.value(),
                    "error", title,
                    "message", message != null ? message : ""
            ));
        }
        model.addAttribute("statusCode", status.value());
        model.addAttribute("errorTitle", title);
        model.addAttribute("errorMessage", message);
        return "error/error";
    }
}
