package org.example.chitchat.core.message.history;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.domain.common.exception.NotFoundException;
import org.example.chitchat.domain.message.ChatMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultMessageHistoryUseCase implements MessageHistoryUseCase{
	public static final int DEFAULT_LIMIT = 50;
	public static final int MAX_LIMIT = 100;

	private final MessageGateway messageGateway;
	private final RoomMembership roomMembership;

	@Override
	public void execute(MessageHistoryRequest request, MessageHistoryPresenter presenter){
		if(request == null){
			throw new NotFoundException("Room not found");
		}
		roomMembership.requireMember(request.roomId(), request.userId());
		int limit = resolveLimit(request.limit());
		List<ChatMessage> rows = request.before() == null || request.before().isBlank()
				? messageGateway.findLatest(request.roomId(), limit + 1)
				: messageGateway.findBefore(request.roomId(), request.before(), limit + 1);
		boolean hasMore = rows.size() > limit;
		List<ChatMessage> page = new ArrayList<>(rows.subList(0, Math.min(limit, rows.size())));
		Collections.reverse(page);
		presenter.present(new MessageHistoryResponse(page, hasMore));
	}

	private static int resolveLimit(Integer requested){
		if(requested == null || requested < 1){
			return DEFAULT_LIMIT;
		}
		return Math.min(requested, MAX_LIMIT);
	}
}
