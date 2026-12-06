package dev.skillpath.web;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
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
import tools.jackson.core.exc.StreamReadException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.exc.InvalidTypeIdException;

/**
 * Spring MVC already answers with RFC 9457 problem details; this adds what a client needs to
 * fix its request: every invalid field, or the JSON field that could not be read. An error no
 * handler expects is logged and answered with a 500 problem, never a stack trace.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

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

	/**
	 * Anything no other handler knows is a bug on the server's side: log it with its stack trace
	 * and answer with a problem that gives nothing internal away.
	 */
	@ExceptionHandler
	ProblemDetail handleUnexpected(Exception ex) {
		log.error("Unexpected error while handling a request", ex);
		var problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Something went wrong on our side. The error has been logged.");
		problem.setTitle("Internal error");
		return problem;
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
	 * Names the field and, for an enum, the allowed values, but not Jackson's own message, which
	 * can mention internal class names.
	 */
	private static String readFailure(HttpMessageNotReadableException ex) {
		return switch (ex.getMostSpecificCause()) {
			case InvalidTypeIdException e -> "Missing or unknown 'type' for '%s'".formatted(where(e));
			case InvalidFormatException e when e.getTargetType() != null && e.getTargetType().isEnum() ->
					"Invalid value '%s' for '%s': must be one of %s".formatted(e.getValue(), where(e),
							Arrays.stream(e.getTargetType().getEnumConstants()).map(Object::toString)
									.collect(Collectors.joining(", ")));
			case StreamReadException _ -> "Request body is not valid JSON";
			case JacksonException e when !e.getPath().isEmpty() ->
					"Missing or invalid value for '%s'".formatted(where(e));
			case JacksonException _ -> "Request body must be a JSON object with the documented fields";
			default -> "Request body is missing";
		};
	}

	/** The JSON path of the failure, or {@code body} for the request body itself. */
	private static String where(JacksonException ex) {
		return ex.getPath().isEmpty() ? "body" : path(ex.getPath());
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
