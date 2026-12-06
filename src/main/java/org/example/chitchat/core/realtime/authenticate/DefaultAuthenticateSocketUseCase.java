package org.example.chitchat.core.realtime.authenticate;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.domain.common.exception.ForbiddenException;
import org.example.chitchat.domain.common.exception.UnauthorizedException;
import org.example.chitchat.domain.session.AccessGrant;

import java.time.Instant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultAuthenticateSocketUseCase implements AuthenticateSocketUseCase{
	private final TokenRevocation tokenRevocation;

	@Override
	public void execute(AuthenticateSocketRequest request, AuthenticateSocketPresenter presenter){
		AccessGrant presented = request == null ? null : request.presented();
		if(presented == null || presented.principal() == null || presented.tokenId() == null
				|| presented.isExpired(Instant.now())){
			throw new UnauthorizedException("Access token is invalid or has expired");
		}
		if(request.currentUserId() != null && !request.currentUserId().equals(presented.principal().userId())){
			throw new ForbiddenException("Access token belongs to another user");
		}
		if(tokenRevocation.isRevoked(presented.tokenId())){
			presenter.presentRevoked();
			return;
		}
		presenter.present(presented);
		if(tokenRevocation.isRevoked(presented.tokenId())){
			presenter.presentRevoked();
		}
	}
}
