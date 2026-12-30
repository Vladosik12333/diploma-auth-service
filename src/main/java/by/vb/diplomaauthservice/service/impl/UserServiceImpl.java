package by.vb.diplomaauthservice.service.impl;

import by.vb.diplomaauthservice.constant.KafkaConstants;
import by.vb.diplomaauthservice.dto.event.UserRegisteredEvent;
import by.vb.diplomaauthservice.entity.User;
import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.repository.UserRepository;
import by.vb.diplomaauthservice.dto.AuthUser;
import by.vb.diplomaauthservice.service.EmailVerificationTokenService;
import by.vb.diplomaauthservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {
	private final UserRepository userRepository;
	private final EmailVerificationTokenService emailVerificationTokenService;
	private final PasswordEncoder passwordEncoder;
	private final KafkaTemplate<String, Object> kafkaTemplate;

	@Value("${auth.verification-url}")
	private String verificationUrl;

	@Override
	@Transactional
	public void register(final String email, final String password) {
		final String normalizedEmail = email.trim().toLowerCase();

		if (userRepository.existsByEmail(normalizedEmail)) {
			throw new ApiException(HttpStatus.CONFLICT, "This email is already registered");
		}

		final User user = new User();

		user.setEmail(normalizedEmail);
		user.setPasswordHash(passwordEncoder.encode(password));

		final User savedUser = userRepository.save(user);

		sendVerificationLink(savedUser, emailVerificationTokenService.createToken(savedUser));

		log.info("Registered user. userId={}", savedUser.getId());
	}

	@Override
	@Transactional
	public void resendVerification(final String email) {
		final Optional<User> user = userRepository.findByEmail(email.trim().toLowerCase())
				.filter(found -> !found.isEmailVerified());

		if (user.isEmpty()) {
			log.info("Skipped resending verification link, no unverified user.");

			return;
		}

		final String token = emailVerificationTokenService.createToken(user.get());

		sendVerificationLink(user.get(), token);

		log.info("Resent verification link. userId={}", user.get().getId());
	}

	@Override
	@Transactional
	public void verifyEmail(final String token) {
		final User user = emailVerificationTokenService.verifyToken(token);

		user.setEmailVerified(true);

		log.info("Verified email. userId={}", user.getId());
	}

	@Override
	public UserDetails loadUserByUsername(final String email) {
		final User user = userRepository.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));

		return new AuthUser(user.getId(), user.getEmail(), user.getPasswordHash(), user.isEmailVerified());
	}

	private void sendVerificationLink(final User user, final String token) {
		final String verificationLink = UriComponentsBuilder.fromUriString(verificationUrl)
				.queryParam("token", token)
				.toUriString();

		kafkaTemplate.send(KafkaConstants.USER_EVENTS_TOPIC, String.valueOf(user.getId()),
				new UserRegisteredEvent(UUID.randomUUID(), user.getId(), user.getEmail(), verificationLink));
	}
}
