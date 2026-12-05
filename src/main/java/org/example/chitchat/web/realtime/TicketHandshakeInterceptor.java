package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.realtime.redeem.RedeemTicketPresenter;
import org.example.chitchat.core.realtime.redeem.RedeemTicketRequest;
import org.example.chitchat.core.realtime.redeem.RedeemTicketUseCase;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class TicketHandshakeInterceptor implements HandshakeInterceptor{
	public static final String PRINCIPAL_ATTRIBUTE = "chitchat.principal";
	private static final String TICKET_PARAM = "ticket";

	private final RedeemTicketUseCase redeemTicketUseCase;

	@Override
	public boolean beforeHandshake(ServerHttpRequest request, @NonNull ServerHttpResponse response, @NonNull WebSocketHandler wsHandler,
	                               @NonNull Map<String, Object> attributes){
		String ticket = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams().getFirst(TICKET_PARAM);
		HandshakePresenter presenter = new HandshakePresenter();
		redeemTicketUseCase.execute(new RedeemTicketRequest(ticket), presenter);
		if(presenter.principal == null){
			response.setStatusCode(HttpStatus.UNAUTHORIZED);
			return false;
		}
		attributes.put(PRINCIPAL_ATTRIBUTE, presenter.principal);
		return true;
	}

	@Override
	public void afterHandshake(@NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response, @NonNull WebSocketHandler wsHandler,
	                           Exception exception){
	}

	private static final class HandshakePresenter implements RedeemTicketPresenter{
		private AuthPrincipal principal;

		@Override
		public void present(AuthPrincipal principal){
			this.principal = principal;
		}

		@Override
		public void presentRejected(){
			this.principal = null;
		}
	}
}
