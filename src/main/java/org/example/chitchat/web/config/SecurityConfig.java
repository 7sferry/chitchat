package org.example.chitchat.web.config;

import jakarta.servlet.http.HttpServletResponse;
import org.example.chitchat.web.tools.JwtTokenParser;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Configuration
public class SecurityConfig{
	private static final String[] PUBLIC_PATHS = {
			"/auth/register",
			"/auth/login",
			"/auth/refresh",
			"/auth/logout",
			"/ws",
			"/actuator/health",
			"/actuator/health/**",
			"/error"
	};

	@Bean
	JwtAuthenticationFilter jwtAuthenticationFilter(JwtTokenParser tokenParser){
		return new JwtAuthenticationFilter(tokenParser);
	}

	@Bean
	FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(JwtAuthenticationFilter filter){
		FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setEnabled(false);
		return registration;
	}

	@Bean
	SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter){
		return http.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.logout(AbstractHttpConfigurer::disable)
				.sessionManagement(configurer -> configurer.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(configurer -> configurer
						.authenticationEntryPoint((_, response, _) -> response.setStatus(HttpServletResponse.SC_UNAUTHORIZED))
						.accessDeniedHandler((_, response, _) -> response.setStatus(HttpServletResponse.SC_FORBIDDEN)))
				.authorizeHttpRequests(registry -> registry
						.requestMatchers(PUBLIC_PATHS).permitAll()
						.anyRequest().authenticated())
				.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
				.build();
	}
}
