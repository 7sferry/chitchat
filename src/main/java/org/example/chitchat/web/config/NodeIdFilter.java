package org.example.chitchat.web.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
public class NodeIdFilter extends OncePerRequestFilter{
	public static final String HEADER = "X-Chitchat-Node";

	private final String nodeId;

	public NodeIdFilter(@Value("${app.node-id}") String nodeId){
		this.nodeId = nodeId;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException{
		response.setHeader(HEADER, nodeId);
		chain.doFilter(request, response);
	}
}
