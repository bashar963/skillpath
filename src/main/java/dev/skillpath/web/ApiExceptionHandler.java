package dev.skillpath.web;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

/**
 * Spring MVC already answers with RFC 9457 problem details; this adds what a client needs to
 * fix its request: every invalid field, or the JSON field that could not be read.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	/** One invalid field of a request body, for example {@code goal.title: must not be blank}. */
	record FieldProblem(String field, String message) {
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problems = ex.getBindingResult().getFieldErrors().stream()
				.map(error -> new FieldProblem(error.getField(), messageOf(error)));
		return handleExceptionInternal(ex, listing(ex.getBody(), problems), headers, status, request);
	}

	/** A {@code sort} parameter that names no property of what is listed is the client's mistake. */
	@ExceptionHandler
	ProblemDetail handleUnknownSortProperty(PropertyReferenceException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"Cannot sort by '%s'".formatted(ex.getPropertyName()));
	}

	/** Invalid query or path parameters, for example {@code hoursPerWeek=0}. */
	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var problems = ex.getParameterValidationResults().stream()
				.flatMap(result -> result.getResolvableErrors().stream()
						.map(error -> new FieldProblem(result.getMethodParameter().getParameterName(), messageOf(error))));
		return handleExceptionInternal(ex, listing(ex.getBody(), problems), headers, status, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		var body = ProblemDetail.forStatusAndDetail(status, readFailure(ex));
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	/**
	 * Names the field but not Jackson's own message, which can mention internal class names.
	 */
	private static String readFailure(HttpMessageNotReadableException ex) {
		if (ex.getMostSpecificCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
			return "Missing or invalid value for '%s'".formatted(path(jackson.getPath()));
		}
		return "Request body is not valid JSON";
	}

	private static String path(List<JacksonException.Reference> references) {
		var path = new StringBuilder();
		for (var reference : references) {
			if (reference.getPropertyName() != null) {
				path.append(path.isEmpty() ? "" : ".").append(reference.getPropertyName());
			}
			else if (reference.getIndex() >= 0) {
				path.append('[').append(reference.getIndex()).append(']');
			}
		}
		return path.toString();
	}

	/** Puts every problem, sorted by field, in the detail and in an {@code errors} array. */
	private static ProblemDetail listing(ProblemDetail body, Stream<FieldProblem> problems) {
		var sorted = problems.sorted(Comparator.comparing(FieldProblem::field)).toList();
		body.setDetail(sorted.stream()
				.map(p -> p.field() + " " + p.message())
				.collect(Collectors.joining("; ")));
		body.setProperty("errors", sorted);
		return body;
	}

	private static String messageOf(MessageSourceResolvable error) {
		return error.getDefaultMessage() == null ? "is invalid" : error.getDefaultMessage();
	}
}
