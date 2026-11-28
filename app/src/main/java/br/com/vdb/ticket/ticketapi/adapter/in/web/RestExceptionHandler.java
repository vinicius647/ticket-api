package br.com.vdb.ticket.ticketapi.adapter.in.web;

import br.com.vdb.ticket.ticketapi.adapter.in.web.dto.ErrorResponseDto;
import br.com.vdb.ticket.ticketapi.domain.exception.AuthenticationException;
import br.com.vdb.ticket.ticketapi.domain.exception.ConcurrentTicketUpdateException;
import br.com.vdb.ticket.ticketapi.domain.exception.CredentialException;
import br.com.vdb.ticket.ticketapi.domain.exception.InvalidStatusChangeException;
import br.com.vdb.ticket.ticketapi.domain.exception.ParsingTokenException;
import br.com.vdb.ticket.ticketapi.domain.exception.TicketException;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import jakarta.annotation.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.HashMap;
import java.util.Map;

import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.SERVICE_BUSY;
import static br.com.vdb.ticket.ticketapi.domain.constants.TicketConstant.TOO_MANY_REQUESTS;

@ControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(TicketException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleTicketException(TicketException ex) {
        var error = new ErrorResponseDto(ex.getClass().getSimpleName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(InvalidStatusChangeException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleInvalidStatusChangeException(InvalidStatusChangeException ex) {
        var error = new ErrorResponseDto(ex.getClass().getSimpleName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
    }

    @ExceptionHandler(ConcurrentTicketUpdateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ResponseEntity<Object> handleConcurrentTicketUpdateException(ConcurrentTicketUpdateException ex) {
        var error = new ErrorResponseDto(ex.getClass().getSimpleName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    @ExceptionHandler(RequestNotPermitted.class)
    public ResponseEntity<Object> handleRequestNotPermitted(RequestNotPermitted ex) {
        var error = new ErrorResponseDto("TooManyRequestsException", TOO_MANY_REQUESTS);
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).header(HttpHeaders.RETRY_AFTER, "1").body(error);
    }

    @ExceptionHandler(BulkheadFullException.class)
    public ResponseEntity<Object> handleBulkheadFull(BulkheadFullException ex) {
        var error = new ErrorResponseDto("ServiceBusyException", SERVICE_BUSY);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(HttpHeaders.RETRY_AFTER, "1").body(error);
    }

    @ExceptionHandler(ParsingTokenException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ResponseEntity<Object> handleParsingTokenException(ParsingTokenException ex) {
        var error = new ErrorResponseDto(ex.getClass().getSimpleName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @Override
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        final Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });
        var error = new ErrorResponseDto("ValidationException", "Invalid fields", fieldErrors);
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @Override
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var error = new ErrorResponseDto("JsonParseException", "Could not parse Json");
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    @Override   // catch any other exception for standard error message
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var error = new ErrorResponseDto("InternalErrorException", ex.getMessage());
        return new ResponseEntity<>(error, headers, status);
    }

    @ExceptionHandler(CredentialException.class)
    public ResponseEntity<Object> handleCredentialException(CredentialException ex) {
        var error = new ErrorResponseDto("CredentialsException", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthenticationException(AuthenticationException ex) {
        var error = new ErrorResponseDto("AuthenticationException", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
    }

}
