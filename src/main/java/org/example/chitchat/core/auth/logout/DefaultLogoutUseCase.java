package org.example.chitchat.core.auth.logout;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.TokenProcessor;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultLogoutUseCase implements LogoutUseCase{
	private final SessionGateway sessionGateway;
	private final SessionCache sessionCache;
	private final TokenProcessor tokenProcessor;

	@Override
	public void execute(LogoutRequest request, LogoutPresenter presenter){
		if(request != null && request.refreshToken() != null && !request.refreshToken().isBlank()){
			String hashedRefreshToken = tokenProcessor.hashToken(request.refreshToken());
			sessionGateway.deleteById(hashedRefreshToken);
			sessionCache.forget(hashedRefreshToken);
		}
		presenter.present();
	}
}
