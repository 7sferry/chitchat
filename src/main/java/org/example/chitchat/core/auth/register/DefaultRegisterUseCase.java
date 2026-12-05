package org.example.chitchat.core.auth.register;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.user.UserGateway;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.common.exception.InvalidInputException;
import org.example.chitchat.domain.user.DisplayName;
import org.example.chitchat.domain.user.RawPassword;
import org.example.chitchat.domain.user.User;
import org.example.chitchat.domain.user.Username;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRegisterUseCase implements RegisterUseCase{
	private final UserGateway userGateway;
	private final PasswordTool passwordTool;
	private final IdGenerator idGenerator;

	@Override
	public void execute(RegisterRequest request, RegisterPresenter presenter){
		if(request == null){
			throw new InvalidInputException("Request body is required");
		}
		Username username = new Username(request.username());
		DisplayName displayName = new DisplayName(request.displayName());
		RawPassword rawPassword = new RawPassword(request.password());
		if(userGateway.existsByUsername(username.value())){
			throw new ConflictException("Username is already taken");
		}
		User user = userGateway.save(User.register(idGenerator.generateId(), username, displayName,
				passwordTool.hash(rawPassword)));
		presenter.present(new RegisterResponse(user.id(), user.username(), user.displayName()));
	}
}
