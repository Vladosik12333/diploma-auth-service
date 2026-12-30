package by.vb.diplomaauthservice.constant;

import java.time.Duration;

public final class UserConstants {
	public static final int EMAIL_MAX_LENGTH = 255;
	public static final int PASSWORD_MIN_LENGTH = 8;
	public static final int PASSWORD_MAX_LENGTH = 72;
	public static final Duration TOKEN_TIME_TO_LIVE = Duration.ofHours(24);
	public static final Duration TOKEN_RESEND_INTERVAL = Duration.ofMinutes(2);
}
