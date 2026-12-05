package org.example.chitchat.core.realtime.redeem;

import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.mock;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRedeemTicketUseCaseTest{
	@Mock
	private CacheHandler cacheHandler;
	@InjectMocks
	private DefaultRedeemTicketUseCase useCase;

	@Test
	void consumesAValidTicketOnce(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		AuthPrincipal hendra = new AuthPrincipal("01JHENDRA", "hendra", "Hendra");
		willReturn(Optional.of(hendra)).given(cacheHandler).getAndDelete(CacheKey.TICKET + "t-hendra", AuthPrincipal.class);

		useCase.execute(new RedeemTicketRequest("t-hendra"), presenter);

		then(presenter).should().present(hendra);
	}

	@Test
	void rejectsAnUnknownTicket(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);
		willReturn(Optional.empty()).given(cacheHandler).getAndDelete(CacheKey.TICKET + "t-stale", AuthPrincipal.class);

		useCase.execute(new RedeemTicketRequest("t-stale"), presenter);

		then(presenter).should().presentRejected();
	}

	@Test
	void rejectsAMissingTicketWithoutHittingRedis(){
		RedeemTicketPresenter presenter = mock(RedeemTicketPresenter.class);

		useCase.execute(new RedeemTicketRequest(""), presenter);

		then(presenter).should().presentRejected();
		then(cacheHandler).shouldHaveNoInteractions();
	}
}
