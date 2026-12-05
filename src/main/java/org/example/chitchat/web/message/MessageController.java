package org.example.chitchat.web.message;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.history.MessageHistoryRequest;
import org.example.chitchat.core.message.history.MessageHistoryResponse;
import org.example.chitchat.core.message.history.MessageHistoryUseCase;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RestController
@RequiredArgsConstructor
public class MessageController{
	private final MessageHistoryUseCase messageHistoryUseCase;

	@GetMapping("/rooms/{roomId}/messages")
	public ResponseEntity<MessageHistoryResponse> history(@AuthenticationPrincipal AuthPrincipal principal,
	                                                      @PathVariable("roomId") String roomId,
	                                                      @RequestParam(value = "before", required = false) String before,
	                                                      @RequestParam(value = "limit", required = false) Integer limit){
		ResponseHolder<MessageHistoryResponse> holder = new ResponseHolder<>();
		messageHistoryUseCase.execute(new MessageHistoryRequest(principal.userId(), roomId, before, limit), holder::set);
		return ResponseEntity.ok(holder.get());
	}
}
