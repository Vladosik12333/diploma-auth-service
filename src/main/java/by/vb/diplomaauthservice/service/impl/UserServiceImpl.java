package by.vb.diplomaauthservice.service.impl;

import by.vb.diplomaauthservice.entity.User;
import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.repository.UserRepository;
import by.vb.diplomaauthservice.dto.AuthUser;
import by.vb.diplomaauthservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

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

		log.info("Registered user. userId={}", savedUser.getId());
	}

	@Override
	public UserDetails loadUserByUsername(final String email) {
		final User user = userRepository.findByEmail(email.trim().toLowerCase())
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));

		return new AuthUser(user.getId(), user.getEmail(), user.getPasswordHash());
	}
}
