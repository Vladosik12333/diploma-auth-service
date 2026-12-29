package by.vb.diplomaauthservice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ApiException extends RuntimeException {
	private final HttpStatus status;

	public ApiException(final HttpStatus status, final String message) {
		super(message);
		this.status = status;
	}
}
