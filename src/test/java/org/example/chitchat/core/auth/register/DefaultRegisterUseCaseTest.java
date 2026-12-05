package org.example.chitchat.core.auth.register;

import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.user.HashedPassword;
import org.example.chitchat.domain.user.RawPassword;
import org.example.chitchat.domain.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.BDDSoftAssertions.thenSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRegisterUseCaseTest{
	@Mock
	private UserGateway userGateway;
	@Mock
	private PasswordTool passwordTool;
	@Mock
	private IdGenerator idGenerator;
	@InjectMocks
	private DefaultRegisterUseCase useCase;
	@Captor
	private ArgumentCaptor<User> userCaptor;
	@Captor
	private ArgumentCaptor<RegisterResponse> responseCaptor;

	@Test
	void registersANormalizedUsernameWithAHashedPassword(){
		RegisterPresenter presenter = mock(RegisterPresenter.class);
		given(userGateway.existsByUsername("budi.s")).willReturn(false);
		given(idGenerator.generateId()).willReturn("01JBUDI");
		given(passwordTool.hash(any(RawPassword.class))).willReturn(new HashedPassword("argon2-budi"));
		given(userGateway.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));

		useCase.execute(new RegisterRequest("  Budi.S ", " Budi Santoso ", "rahasia123"), presenter);

		then(userGateway).should().save(userCaptor.capture());
		then(presenter).should().present(responseCaptor.capture());
		thenSoftly(softly -> {
			softly.then(userCaptor.getValue().username()).isEqualTo("budi.s");
			softly.then(userCaptor.getValue().displayName()).isEqualTo("Budi Santoso");
			softly.then(userCaptor.getValue().password()).isEqualTo("argon2-budi");
			softly.then(responseCaptor.getValue()).isEqualTo(new RegisterResponse("01JBUDI", "budi.s", "Budi Santoso"));
		});
	}

	@Test
	void rejectsATakenUsername(){
		RegisterPresenter presenter = mock(RegisterPresenter.class);
		given(userGateway.existsByUsername("angel")).willReturn(true);

		assertThatThrownBy(() -> useCase.execute(new RegisterRequest("angel", "Angel", "password99"), presenter))
				.isInstanceOf(ConflictException.class);
		then(userGateway).should(never()).save(any(User.class));
	}

	@Test
	void rejectsAShortPasswordBeforeTouchingTheGateway(){
		RegisterPresenter presenter = mock(RegisterPresenter.class);

		assertThatThrownBy(() -> useCase.execute(new RegisterRequest("robert", "Robert", "short"), presenter))
				.isInstanceOf(InvalidInputException.class);
		then(userGateway).should(never()).existsByUsername(anyString());
	}

	@Test
	void rejectsAnInvalidUsername(){
		RegisterPresenter presenter = mock(RegisterPresenter.class);

		assertThatThrownBy(() -> useCase.execute(new RegisterRequest("no spaces!", "Dewi", "password99"), presenter))
				.isInstanceOf(InvalidInputException.class);
	}
}
