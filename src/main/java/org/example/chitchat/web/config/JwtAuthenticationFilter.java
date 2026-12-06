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
	public static final String ACCESS_GRANT_ATTRIBUTE = "chitchat.accessGrant";
	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtTokenParser tokenParser;

	public static String bearerToken(String header){
		return header != null && header.startsWith(BEARER_PREFIX) ? header.substring(BEARER_PREFIX.length()) : null;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException{
		tokenParser.read(bearerToken(request.getHeader(HttpHeaders.AUTHORIZATION))).ifPresent(grant -> {
			SecurityContextHolder.getContext().setAuthentication(
					new UsernamePasswordAuthenticationToken(grant.principal(), null, List.of()));
			request.setAttribute(ACCESS_GRANT_ATTRIBUTE, grant);
		});
		chain.doFilter(request, response);
	}
}
