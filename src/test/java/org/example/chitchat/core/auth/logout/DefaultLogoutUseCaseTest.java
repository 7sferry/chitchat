package org.example.chitchat.core.auth.logout;

import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.TokenProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultLogoutUseCaseTest{
	@Mock
	private SessionGateway sessionGateway;
	@Mock
	private SessionCache sessionCache;
	@Mock
	private TokenProcessor tokenProcessor;
	@InjectMocks
	private DefaultLogoutUseCase useCase;

	@Test
	void deletesTheSessionAndItsCache(){
		LogoutPresenter presenter = mock(LogoutPresenter.class);
		given(tokenProcessor.hashToken("raw-maya")).willReturn("hash-maya");

		useCase.execute(new LogoutRequest("raw-maya"), presenter);

		then(sessionGateway).should().deleteById("hash-maya");
		then(sessionCache).should().forget("hash-maya");
		then(presenter).should().present();
	}

	@Test
	void stillPresentsWithoutACookie(){
		LogoutPresenter presenter = mock(LogoutPresenter.class);

		useCase.execute(new LogoutRequest(null), presenter);

		then(sessionGateway).shouldHaveNoInteractions();
		then(presenter).should().present();
	}
}
