package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.realtime.ticket.IssueTicketRequest;
import org.example.chitchat.core.realtime.ticket.IssueTicketResponse;
import org.example.chitchat.core.realtime.ticket.IssueTicketUseCase;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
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
	public ResponseEntity<IssueTicketResponse> issue(@AuthenticationPrincipal AuthPrincipal principal){
		ResponseHolder<IssueTicketResponse> holder = new ResponseHolder<>();
		issueTicketUseCase.execute(new IssueTicketRequest(principal), holder::set);
		return ResponseEntity.ok(holder.get());
	}
}
