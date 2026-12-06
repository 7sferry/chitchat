package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.realtime.ticket.IssueTicketRequest;
import org.example.chitchat.core.realtime.ticket.IssueTicketResponse;
import org.example.chitchat.core.realtime.ticket.IssueTicketUseCase;
import org.example.chitchat.domain.session.AccessGrant;
import org.example.chitchat.web.config.JwtAuthenticationFilter;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RestController
@RequiredArgsConstructor
public class TicketController{
	private final IssueTicketUseCase issueTicketUseCase;

	@PostMapping("/ws-ticket")
	public ResponseEntity<IssueTicketResponse> issue(@RequestAttribute(name = JwtAuthenticationFilter.ACCESS_GRANT_ATTRIBUTE,
			required = false) AccessGrant grant){
		ResponseHolder<IssueTicketResponse> holder = new ResponseHolder<>();
		issueTicketUseCase.execute(new IssueTicketRequest(grant), holder::set);
		return ResponseEntity.ok(holder.get());
	}
}
