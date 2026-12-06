package org.example.chitchat.core.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.tools.InviteCodeGenerator;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.room.InviteCode;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultInviteCodeIssuer implements InviteCodeIssuer{
	private static final int MAX_ATTEMPTS = 5;

	private final RoomGateway roomGateway;
	private final InviteCodeGenerator inviteCodeGenerator;

	@Override
	public InviteCode issue(){
		for(int attempt = 0; attempt < MAX_ATTEMPTS; attempt++){
			InviteCode code = new InviteCode(inviteCodeGenerator.generate());
			if(!roomGateway.existsByInviteCode(code.value())){
				return code;
			}
		}
		throw new ConflictException("Could not allocate an invite code, try again");
	}
}
