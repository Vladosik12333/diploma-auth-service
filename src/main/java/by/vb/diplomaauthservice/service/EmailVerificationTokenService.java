package by.vb.diplomaauthservice.service;

import by.vb.diplomaauthservice.entity.User;

public interface EmailVerificationTokenService {
	String createToken(User user);

	User verifyToken(String token);
}
