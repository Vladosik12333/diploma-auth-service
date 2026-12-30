package by.vb.diplomaauthservice.controller;

import by.vb.diplomaauthservice.dto.RegisterRequest;
import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
@Slf4j
public class AuthController {
	private final UserService userService;

	@GetMapping("/login")
	public String login() {
		return "login";
	}

	@GetMapping("/register")
	public String registerForm(final Model model) {
		model.addAttribute("registerRequest", new RegisterRequest(null, null));

		return "register";
	}

	@PostMapping("/register")
	public String register(@Valid @ModelAttribute final RegisterRequest registerRequest,
			final BindingResult bindingResult, final Model model) {
		if (bindingResult.hasErrors()) {
			log.info("Registration rejected. Invalid form data. fields={}",
					bindingResult.getFieldErrors().stream().map(FieldError::getField).toList());

			return "register";
		}

		try {
			userService.register(registerRequest.email(), registerRequest.password());
		} catch (final ApiException e) {
			log.info("Registration rejected. reason={}", e.getMessage());
			model.addAttribute("error", e.getMessage());

			return "register";
		}

		return "redirect:/login?registered";
	}
}
