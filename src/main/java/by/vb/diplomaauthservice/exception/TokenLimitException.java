package by.vb.diplomaauthservice.exception;

import org.springframework.http.HttpStatus;

public class TokenLimitException extends ApiException {
	public TokenLimitException(String message) {
		super(HttpStatus.BAD_REQUEST, message);
	}

	public TokenLimitException() {
		super(HttpStatus.BAD_REQUEST, "Reached limit for email verification tokens issuance.");
	}
}
