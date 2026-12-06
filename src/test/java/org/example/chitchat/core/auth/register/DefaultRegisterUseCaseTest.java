package org.example.chitchat.core.auth.register;

import org.assertj.core.api.BDDSoftAssertions;
import org.assertj.core.api.junit.jupiter.InjectSoftAssertions;
import org.assertj.core.api.junit.jupiter.SoftAssertionsExtension;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith({MockitoExtension.class, SoftAssertionsExtension.class})
class DefaultRegisterUseCaseTest{
	@InjectSoftAssertions
	private BDDSoftAssertions softly;
	@Mock
	private UserGateway userGateway;
	@Mock
	private PasswordTool passwordTool;
	@Mock
	private IdGenerator idGenerator;
	@Mock
	private RegisterPresenter presenter;
	@InjectMocks
	private DefaultRegisterUseCase useCase;
	@Captor
	private ArgumentCaptor<User> userCaptor;
	@Captor
	private ArgumentCaptor<RegisterResponse> responseCaptor;

	@Test
	void givenValidDetails_whenRegistering_thenStoresANormalizedUsernameAndAHashedPassword(){
		willReturn(false).given(userGateway).existsByUsername("budi.s");
		willReturn("01JBUDI").given(idGenerator).generateId();
		willReturn(new HashedPassword("argon2-budi")).given(passwordTool).hash(any(RawPassword.class));
		willAnswer(invocation -> invocation.getArgument(0)).given(userGateway).save(any(User.class));

		useCase.execute(new RegisterRequest("  Budi.S ", " Budi Santoso ", "rahasia123"), presenter);

		then(userGateway).should().save(userCaptor.capture());
		then(presenter).should().present(responseCaptor.capture());
		softly.then(userCaptor.getValue().username()).isEqualTo("budi.s");
		softly.then(userCaptor.getValue().displayName()).isEqualTo("Budi Santoso");
		softly.then(userCaptor.getValue().password()).isEqualTo("argon2-budi");
		softly.then(responseCaptor.getValue()).isEqualTo(new RegisterResponse("01JBUDI", "budi.s", "Budi Santoso"));
	}

	@Test
	void givenATakenUsername_whenRegistering_thenRejects(){
		willReturn(true).given(userGateway).existsByUsername("angel");

		softly.thenThrownBy(() -> useCase.execute(new RegisterRequest("angel", "Angel", "password99"), presenter))
				.isInstanceOf(ConflictException.class);
		then(userGateway).should(never()).save(any(User.class));
	}

	@Test
	void givenAShortPassword_whenRegistering_thenRejectsBeforeTouchingTheGateway(){
		softly.thenThrownBy(() -> useCase.execute(new RegisterRequest("robert", "Robert", "short"), presenter))
				.isInstanceOf(InvalidInputException.class);
		then(userGateway).should(never()).existsByUsername(anyString());
	}

	@Test
	void givenAnInvalidUsername_whenRegistering_thenRejects(){
		softly.thenThrownBy(() -> useCase.execute(new RegisterRequest("no spaces!", "Dewi", "password99"), presenter))
				.isInstanceOf(InvalidInputException.class);
	}
}
