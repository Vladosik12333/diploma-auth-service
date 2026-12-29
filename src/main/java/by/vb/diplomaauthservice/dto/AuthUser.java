package by.vb.diplomaauthservice.dto;

import lombok.Getter;
import lombok.ToString;
import org.springframework.security.core.userdetails.User;

import java.util.List;

@Getter
@ToString(callSuper = true)
public class AuthUser extends User {
	private final Long id;

	public AuthUser(final Long id, final String email, final String passwordHash, final boolean emailVerified) {
		super(email, passwordHash, emailVerified, true, true, true, List.of());
		this.id = id;
	}
}
