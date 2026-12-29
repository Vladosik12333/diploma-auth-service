package by.vb.diplomaauthservice.dto;

import by.vb.diplomaauthservice.constant.UserConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
		@NotBlank @Email @Size(max = UserConstants.EMAIL_MAX_LENGTH) String email,
		@NotBlank @Size(min = UserConstants.PASSWORD_MIN_LENGTH, max = UserConstants.PASSWORD_MAX_LENGTH) String password
) {
}
