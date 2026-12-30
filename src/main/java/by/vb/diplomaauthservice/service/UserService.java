package by.vb.diplomaauthservice.service;

import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {
	void register(String email, String password);

	void verifyEmail(String token);

	void resendVerification(String email);
}
