package org.example.chitchat.core.room;

import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.chat.ChatEvent;
import org.example.chitchat.domain.message.ChatMessage;
import org.example.chitchat.domain.message.MessageKind;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.RoomMember;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willReturn;
import static org.mockito.Mockito.never;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ExtendWith(MockitoExtension.class)
class DefaultRoomNotifierTest{
	private static final Instant JOINED = Instant.parse("2026-12-06T08:00:00Z");
	private static final RoomMember BOS = new RoomMember("01JBOS", "bos", "Bos", JOINED, null, MemberRole.SUPER_ADMIN);
	private static final RoomMember WAKIL = new RoomMember("01JWAKIL", "wakil", "Wakil", JOINED, null, MemberRole.ADMIN);
	private static final RoomMember LALA = new RoomMember("01JLALA", "lala", "Lala", JOINED, null, MemberRole.MEMBER);

	@Mock
	private RoomGateway roomGateway;
	@Mock
	private MessageGateway messageGateway;
	@Mock
	private ChatPublisher chatPublisher;
	@Mock
	private IdGenerator idGenerator;
	@InjectMocks
	private DefaultRoomNotifier notifier;

	@Test
	void givenANewMember_whenAnnounced_thenAJoinedNoticeIsStoredThenPublished(){
		ChatMessage notice = new ChatMessage("01JMSGJOIN", "r-kumpul", "01JLALA", "lala", "Lala", "", JOINED, "01JMSGJOIN",
				MessageKind.JOINED);
		willReturn("01JMSGJOIN").given(idGenerator).generateId();

		notifier.announceJoined("r-kumpul", LALA);

		then(messageGateway).should().saveIfAbsent(notice);
		then(chatPublisher).should().publish(ChatEvent.memberJoined(LALA, notice));
	}

	@Test
	void givenARoomWithAdminsAndMembers_whenTellingModerators_thenOnlyTheSuperAdminAndAdminsAreTold(){
		JoinRequest request = new JoinRequest("01JREQ", "r-kumpul", "Kumpul", "01JTONO", "tono", "Tono", JOINED);
		willReturn(List.of(BOS, WAKIL, LALA)).given(roomGateway).findMembers("r-kumpul");

		notifier.toModerators("r-kumpul", ChatEvent.joinRequested(request));

		then(chatPublisher).should().publishToUser("01JBOS", ChatEvent.joinRequested(request));
		then(chatPublisher).should().publishToUser("01JWAKIL", ChatEvent.joinRequested(request));
		then(chatPublisher).should(never()).publishToUser(eq("01JLALA"), any(ChatEvent.class));
	}
}
