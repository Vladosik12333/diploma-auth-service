package by.vb.diplomaauthservice.dto.event;

import java.util.UUID;

public record UserRegisteredEvent(
		UUID eventId,
		Long userId,
		String email,
		String verificationLink
) {
}
