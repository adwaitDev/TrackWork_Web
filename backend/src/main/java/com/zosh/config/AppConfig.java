package com.zosh.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Configuration
@EnableWebSecurity
public class AppConfig {

	private final JwtTokenValidator jwtTokenValidator; // Spring injects this now

	public AppConfig(JwtTokenValidator jwtTokenValidator) {
		this.jwtTokenValidator = jwtTokenValidator;
	}

	// Reads the property above; splits into a List<String>
	@Value("${app.cors.allowed-origins}")
	private List<String> allowedOrigins;

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
				.sessionManagement(management -> management
						.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/h2-console/**").permitAll()  // ✅ Fix 1: Allow H2 console
						.requestMatchers("/api/admin/**").hasRole("ADMIN")
						.requestMatchers("/api/**").authenticated()
						.anyRequest().permitAll()
				)
				.addFilterBefore(jwtTokenValidator, BasicAuthenticationFilter.class)
				.csrf(csrf -> csrf
						.ignoringRequestMatchers("/h2-console/**")      // ✅ Fix 2: Disable CSRF for H2
						.disable()
				)
				.headers(headers -> headers
						.frameOptions(frame -> frame
								.sameOrigin()                               // ✅ Fix 3: Allow H2 iframes
						)
				)
				.cors(cors -> cors.configurationSource(corsConfigurationSource()));

		return http.build();
	}

	// temporary: prints every registered URL and HTTP method to console when the app starts.
	@Bean
	public CommandLineRunner logEndpoints(RequestMappingHandlerMapping mapping) {
		return args -> mapping.getHandlerMethods().forEach((info, method) ->
				System.out.println(info.getMethodsCondition() + " " + info.getPathPatternsCondition())
		);
	}

	private CorsConfigurationSource corsConfigurationSource() {
		return new CorsConfigurationSource() {
			@Override
			public CorsConfiguration getCorsConfiguration(HttpServletRequest request) {
				CorsConfiguration cfg = new CorsConfiguration();

				cfg.setAllowedOrigins(allowedOrigins);
				cfg.setAllowedMethods(Collections.singletonList("*"));
				cfg.setAllowCredentials(true);
				cfg.setAllowedHeaders(Collections.singletonList("*"));
				cfg.setExposedHeaders(Arrays.asList("Authorization"));
				cfg.setMaxAge(3600L);
				return cfg;
			}
		};
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}