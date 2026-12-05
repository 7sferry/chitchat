package org.example.chitchat.web.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.chitchat.web.tools.JwtTokenParser;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter{
	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtTokenParser tokenParser;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException{
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if(header != null && header.startsWith(BEARER_PREFIX)){
			tokenParser.parse(header.substring(BEARER_PREFIX.length()))
					.ifPresent(principal -> SecurityContextHolder.getContext().setAuthentication(
							new UsernamePasswordAuthenticationToken(principal, null, List.of())));
		}
		chain.doFilter(request, response);
	}
}
