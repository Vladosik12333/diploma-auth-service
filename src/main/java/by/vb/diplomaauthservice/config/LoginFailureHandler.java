package by.vb.diplomaauthservice.config;

import by.vb.diplomaauthservice.constant.UserConstants;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class LoginFailureHandler extends SimpleUrlAuthenticationFailureHandler {
	public LoginFailureHandler() {
		super("/login?error");
	}

	@Override
	public void onAuthenticationFailure(final HttpServletRequest request, final HttpServletResponse response,
			final AuthenticationException exception) throws IOException, ServletException {
		if (exception instanceof DisabledException) {
			request.getSession().setAttribute(UserConstants.UNVERIFIED_EMAIL_ATTRIBUTE, request.getParameter("username"));
			getRedirectStrategy().sendRedirect(request, response, "/login?unverified");

			return;
		}

		super.onAuthenticationFailure(request, response, exception);
	}
}
