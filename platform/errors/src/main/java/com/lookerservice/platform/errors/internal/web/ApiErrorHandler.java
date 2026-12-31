package com.lookerservice.platform.errors.internal.web;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every error into the same JSON shape (RFC 9457), always with a "code". */
@RestControllerAdvice
class ApiErrorHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problem = problem(HttpStatus.BAD_REQUEST, "validation_failed", "Some fields are missing or not valid.");
		problem.setProperty("fields", ex.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
				.toList());
		return handleExceptionInternal(ex, problem, headers, status, request);
	}

	@ExceptionHandler
	ResponseEntity<Object> notSignedIn(AuthenticationException ex, WebRequest request) {
		var headers = new HttpHeaders();
		headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
		return handleExceptionInternal(ex, problem(HttpStatus.UNAUTHORIZED, "not_signed_in", "Please sign in to continue."),
				headers, HttpStatus.UNAUTHORIZED, request);
	}

	@ExceptionHandler
	ResponseEntity<Object> notAllowed(AccessDeniedException ex, WebRequest request) {
		return handleExceptionInternal(ex, problem(HttpStatus.FORBIDDEN, "not_allowed", "You are not allowed to do this."),
				new HttpHeaders(), HttpStatus.FORBIDDEN, request);
	}

	/** Anything unexpected: keep the details in the log and out of the response. */
	@ExceptionHandler
	ResponseEntity<Object> unexpected(Exception ex, WebRequest request) {
		log.error("Unexpected error for {}", request.getDescription(false), ex);
		return handleExceptionInternal(ex, problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error",
				"Something went wrong on our side. Please try again."),
				new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR, request);
	}

	/** Gives Spring's own errors, such as unreadable JSON, a code too. */
	@Override
	protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		if (body instanceof ProblemDetail problem
				&& (problem.getProperties() == null || !problem.getProperties().containsKey("code"))) {
			var known = HttpStatus.resolve(status.value());
			problem.setProperty("code", known == null ? "error" : known.name().toLowerCase(Locale.ROOT));
		}
		return super.createResponseEntity(body, headers, status, request);
	}

	private static ProblemDetail problem(HttpStatus status, String code, String message) {
		var problem = ProblemDetail.forStatusAndDetail(status, message);
		problem.setProperty("code", code);
		return problem;
	}

}
