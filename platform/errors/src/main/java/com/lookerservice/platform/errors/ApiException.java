package com.lookerservice.platform.errors;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * Throw this when a request cannot be done, for example
 * {@code throw ApiException.notFound("provider_not_found", "This provider does not exist.")}.
 * The website and app react to the code, which must not change; the message is for people.
 */
public class ApiException extends ErrorResponseException {

	public ApiException(HttpStatus status, String code, String message) {
		super(status, problem(status, code, message), null);
	}

	/** The request is understood but breaks a rule. */
	public static ApiException invalid(String code, String message) {
		return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, code, message);
	}

	public static ApiException forbidden(String code, String message) {
		return new ApiException(HttpStatus.FORBIDDEN, code, message);
	}

	public static ApiException notFound(String code, String message) {
		return new ApiException(HttpStatus.NOT_FOUND, code, message);
	}

	/** The request clashes with what is already stored, such as a phone number in use. */
	public static ApiException conflict(String code, String message) {
		return new ApiException(HttpStatus.CONFLICT, code, message);
	}

	/** The same thing was tried too often. Tells the client how long to wait. */
	public static ApiException tooManyRequests(Duration wait) {
		var ex = new ApiException(HttpStatus.TOO_MANY_REQUESTS, "too_many_requests",
				"You have tried this too many times. Please wait and try again.");
		ex.getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, wait.toSeconds())));
		return ex;
	}

	private static ProblemDetail problem(HttpStatus status, String code, String message) {
		var problem = ProblemDetail.forStatusAndDetail(status, message);
		problem.setProperty("code", code);
		return problem;
	}

}
