package by.vb.diplomaauthservice.service.impl;

import by.vb.diplomaauthservice.constant.UserConstants;
import by.vb.diplomaauthservice.entity.EmailVerificationToken;
import by.vb.diplomaauthservice.entity.User;
import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.exception.TokenLimitException;
import by.vb.diplomaauthservice.repository.EmailVerificationTokenRepository;
import by.vb.diplomaauthservice.service.EmailVerificationTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class EmailVerificationTokenServiceImpl implements EmailVerificationTokenService {
	private final EmailVerificationTokenRepository emailVerificationTokenRepository;

	@Override
	@Transactional
	public String createToken(final User user) {

		final Optional<EmailVerificationToken> actualToken =
				emailVerificationTokenRepository.findByUserId(user.getId());

		if (actualToken.isPresent() && actualToken.get().getCreatedAt().plus(UserConstants.TOKEN_RESEND_INTERVAL).isAfter(Instant.now())) {
			throw new TokenLimitException();
		}

		actualToken.ifPresent(emailVerificationTokenRepository::delete);

		final EmailVerificationToken verificationToken = new EmailVerificationToken();

		verificationToken.setUser(user);
		verificationToken.setToken(UUID.randomUUID().toString());
		verificationToken.setExpiresAt(Instant.now().plus(UserConstants.TOKEN_TIME_TO_LIVE));

		emailVerificationTokenRepository.save(verificationToken);

		log.info("Created email verification token. userId={}", user.getId());

		return verificationToken.getToken();
	}

	@Override
	@Transactional
	public User verifyToken(final String token) {
		final EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByToken(token)
				.filter(found -> found.getExpiresAt().isAfter(Instant.now()))
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This link is invalid or has expired"));

		final User user = verificationToken.getUser();

		emailVerificationTokenRepository.delete(verificationToken);

		log.info("Verified email verification token. userId={}", user.getId());

		return user;
	}
}
