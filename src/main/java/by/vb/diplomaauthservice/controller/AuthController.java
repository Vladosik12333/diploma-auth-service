package by.vb.diplomaauthservice.controller;

import by.vb.diplomaauthservice.dto.RegisterRequest;
import by.vb.diplomaauthservice.exception.ApiException;
import by.vb.diplomaauthservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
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
	public String register(@Valid @ModelAttribute final RegisterRequest registerRequest, final Model model) {
		try {
			userService.register(registerRequest.email(), registerRequest.password());
		} catch (final ApiException e) {
			log.info("Registration rejected. reason={}", e.getMessage());
			model.addAttribute("error", e.getMessage());

			return "register";
		}

		return "redirect:/login?registered";
	}

	@ExceptionHandler(BindException.class)
	public String handleInvalidForm(final BindException exception, final Model model) {
		model.addAllAttributes(exception.getBindingResult().getModel());

		return "register";
	}
}
