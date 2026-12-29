package by.vb.diplomaauthservice.controller;

import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
@Slf4j
public class EmailVerificationController {
	private final UserService userService;

	@Value("${auth.client-url}")
	private String clientUrl;

	@GetMapping("/verify")
	public String verify(@RequestParam final String token, final Model model) {
		try {
			userService.verifyEmail(token);
		} catch (final ApiException e) {
			log.info("Email verification rejected. reason={}", e.getMessage());
			model.addAttribute("error", e.getMessage());
		}

		model.addAttribute("clientUrl", clientUrl);

		return "verify";
	}
}
