package by.vb.diplomaauthservice.dto;

import lombok.Getter;
import org.springframework.security.core.userdetails.User;

import java.util.List;

@Getter
public class AuthUser extends User {
	private final Long id;

	public AuthUser(final Long id, final String email, final String passwordHash) {
		super(email, passwordHash, List.of());
		this.id = id;
	}
}
