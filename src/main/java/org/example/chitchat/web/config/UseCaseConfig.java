package org.example.chitchat.web.config;

import org.example.chitchat.core.auth.login.DefaultLoginUseCase;
import org.example.chitchat.core.auth.login.LoginUseCase;
import org.example.chitchat.core.auth.logout.DefaultLogoutUseCase;
import org.example.chitchat.core.auth.logout.LogoutUseCase;
import org.example.chitchat.core.auth.refresh.DefaultRefreshUseCase;
import org.example.chitchat.core.auth.refresh.RefreshUseCase;
import org.example.chitchat.core.auth.register.DefaultRegisterUseCase;
import org.example.chitchat.core.auth.register.RegisterUseCase;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.message.history.DefaultMessageHistoryUseCase;
import org.example.chitchat.core.message.history.MessageHistoryUseCase;
import org.example.chitchat.core.message.read.DefaultMarkReadUseCase;
import org.example.chitchat.core.message.read.MarkReadUseCase;
import org.example.chitchat.core.message.send.DefaultSendMessageUseCase;
import org.example.chitchat.core.message.send.SendMessageUseCase;
import org.example.chitchat.core.message.typing.DefaultTypingUseCase;
import org.example.chitchat.core.message.typing.TypingUseCase;
import org.example.chitchat.core.realtime.authenticate.AuthenticateSocketUseCase;
import org.example.chitchat.core.realtime.authenticate.DefaultAuthenticateSocketUseCase;
import org.example.chitchat.core.realtime.redeem.DefaultRedeemTicketUseCase;
import org.example.chitchat.core.realtime.redeem.RedeemTicketUseCase;
import org.example.chitchat.core.realtime.ticket.DefaultIssueTicketUseCase;
import org.example.chitchat.core.realtime.ticket.IssueTicketUseCase;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.room.admin.DefaultSetAdminUseCase;
import org.example.chitchat.core.room.admin.SetAdminUseCase;
import org.example.chitchat.core.room.delete.DefaultDeleteRoomUseCase;
import org.example.chitchat.core.room.delete.DeleteRoomUseCase;
import org.example.chitchat.core.room.create.CreateRoomUseCase;
import org.example.chitchat.core.room.create.DefaultCreateRoomUseCase;
import org.example.chitchat.core.room.detail.DefaultRoomDetailUseCase;
import org.example.chitchat.core.room.detail.RoomDetailUseCase;
import org.example.chitchat.core.room.invite.DefaultRegenerateInviteUseCase;
import org.example.chitchat.core.room.invite.RegenerateInviteUseCase;
import org.example.chitchat.core.room.join.DefaultJoinRoomUseCase;
import org.example.chitchat.core.room.join.JoinRoomUseCase;
import org.example.chitchat.core.room.leave.DefaultLeaveRoomUseCase;
import org.example.chitchat.core.room.leave.LeaveRoomUseCase;
import org.example.chitchat.core.room.list.DefaultListRoomsUseCase;
import org.example.chitchat.core.room.list.ListRoomsUseCase;
import org.example.chitchat.core.room.request.DefaultListJoinRequestsUseCase;
import org.example.chitchat.core.room.request.DefaultListMyJoinRequestsUseCase;
import org.example.chitchat.core.room.request.DefaultResolveJoinRequestUseCase;
import org.example.chitchat.core.room.request.ListJoinRequestsUseCase;
import org.example.chitchat.core.room.request.ListMyJoinRequestsUseCase;
import org.example.chitchat.core.room.request.ResolveJoinRequestUseCase;
import org.example.chitchat.core.room.settings.DefaultUpdateRoomSettingsUseCase;
import org.example.chitchat.core.room.settings.UpdateRoomSettingsUseCase;
import org.example.chitchat.core.room.subscribe.DefaultSubscribeRoomUseCase;
import org.example.chitchat.core.room.subscribe.SubscribeRoomUseCase;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.AccessTokenReader;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.core.user.UserGateway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Configuration
public class UseCaseConfig{

	@Bean
	RegisterUseCase registerUseCase(UserGateway userGateway, PasswordTool passwordTool, IdGenerator idGenerator){
		return new DefaultRegisterUseCase(userGateway, passwordTool, idGenerator);
	}

	@Bean
	LoginUseCase loginUseCase(UserGateway userGateway, SessionGateway sessionGateway, SessionCache sessionCache,
	                          PasswordTool passwordTool, TokenProcessor tokenProcessor){
		return new DefaultLoginUseCase(userGateway, sessionGateway, sessionCache, passwordTool, tokenProcessor);
	}

	@Bean
	RefreshUseCase refreshUseCase(UserGateway userGateway, SessionGateway sessionGateway, SessionCache sessionCache,
	                              CacheHandler cacheHandler, TokenProcessor tokenProcessor){
		return new DefaultRefreshUseCase(userGateway, sessionGateway, sessionCache, cacheHandler, tokenProcessor);
	}

	@Bean
	LogoutUseCase logoutUseCase(SessionGateway sessionGateway, SessionCache sessionCache, TokenProcessor tokenProcessor,
	                            AccessTokenReader accessTokenReader, TokenRevocation tokenRevocation){
		return new DefaultLogoutUseCase(sessionGateway, sessionCache, tokenProcessor, accessTokenReader, tokenRevocation);
	}

	@Bean
	IssueTicketUseCase issueTicketUseCase(CacheHandler cacheHandler, TokenProcessor tokenProcessor,
	                                      TokenRevocation tokenRevocation, WsProperties properties){
		return new DefaultIssueTicketUseCase(cacheHandler, tokenProcessor, tokenRevocation, properties.ticketDurationInSeconds());
	}

	@Bean
	RedeemTicketUseCase redeemTicketUseCase(CacheHandler cacheHandler, TokenRevocation tokenRevocation){
		return new DefaultRedeemTicketUseCase(cacheHandler, tokenRevocation);
	}

	@Bean
	AuthenticateSocketUseCase authenticateSocketUseCase(TokenRevocation tokenRevocation){
		return new DefaultAuthenticateSocketUseCase(tokenRevocation);
	}

	@Bean
	CreateRoomUseCase createRoomUseCase(RoomGateway roomGateway, InviteCodeIssuer inviteCodeIssuer, IdGenerator idGenerator){
		return new DefaultCreateRoomUseCase(roomGateway, inviteCodeIssuer, idGenerator);
	}

	@Bean
	ListRoomsUseCase listRoomsUseCase(RoomGateway roomGateway){
		return new DefaultListRoomsUseCase(roomGateway);
	}

	@Bean
	RoomDetailUseCase roomDetailUseCase(RoomGateway roomGateway, RoomMembership roomMembership){
		return new DefaultRoomDetailUseCase(roomGateway, roomMembership);
	}

	@Bean
	JoinRoomUseCase joinRoomUseCase(RoomGateway roomGateway, RoomNotifier roomNotifier, IdGenerator idGenerator){
		return new DefaultJoinRoomUseCase(roomGateway, roomNotifier, idGenerator);
	}

	@Bean
	DeleteRoomUseCase deleteRoomUseCase(RoomGateway roomGateway, RoomMembership roomMembership, ChatPublisher chatPublisher){
		return new DefaultDeleteRoomUseCase(roomGateway, roomMembership, chatPublisher);
	}

	@Bean
	SetAdminUseCase setAdminUseCase(RoomGateway roomGateway, RoomMembership roomMembership, ChatPublisher chatPublisher){
		return new DefaultSetAdminUseCase(roomGateway, roomMembership, chatPublisher);
	}

	@Bean
	UpdateRoomSettingsUseCase updateRoomSettingsUseCase(RoomGateway roomGateway, RoomMembership roomMembership,
	                                                    ChatPublisher chatPublisher){
		return new DefaultUpdateRoomSettingsUseCase(roomGateway, roomMembership, chatPublisher);
	}

	@Bean
	ListJoinRequestsUseCase listJoinRequestsUseCase(RoomGateway roomGateway, RoomMembership roomMembership){
		return new DefaultListJoinRequestsUseCase(roomGateway, roomMembership);
	}

	@Bean
	ListMyJoinRequestsUseCase listMyJoinRequestsUseCase(RoomGateway roomGateway){
		return new DefaultListMyJoinRequestsUseCase(roomGateway);
	}

	@Bean
	ResolveJoinRequestUseCase resolveJoinRequestUseCase(RoomGateway roomGateway, RoomMembership roomMembership,
	                                                    RoomNotifier roomNotifier, ChatPublisher chatPublisher){
		return new DefaultResolveJoinRequestUseCase(roomGateway, roomMembership, roomNotifier, chatPublisher);
	}

	@Bean
	RegenerateInviteUseCase regenerateInviteUseCase(RoomGateway roomGateway, RoomMembership roomMembership,
	                                                InviteCodeIssuer inviteCodeIssuer){
		return new DefaultRegenerateInviteUseCase(roomGateway, roomMembership, inviteCodeIssuer);
	}

	@Bean
	LeaveRoomUseCase leaveRoomUseCase(RoomGateway roomGateway, RoomMembership roomMembership, MessageGateway messageGateway,
	                                  ChatPublisher chatPublisher, IdGenerator idGenerator){
		return new DefaultLeaveRoomUseCase(roomGateway, roomMembership, messageGateway, chatPublisher, idGenerator);
	}

	@Bean
	SubscribeRoomUseCase subscribeRoomUseCase(RoomMembership roomMembership){
		return new DefaultSubscribeRoomUseCase(roomMembership);
	}

	@Bean
	SendMessageUseCase sendMessageUseCase(MessageGateway messageGateway, RoomMembership roomMembership,
	                                      ChatPublisher chatPublisher, IdGenerator idGenerator){
		return new DefaultSendMessageUseCase(messageGateway, roomMembership, chatPublisher, idGenerator);
	}

	@Bean
	TypingUseCase typingUseCase(RoomMembership roomMembership, ChatPublisher chatPublisher){
		return new DefaultTypingUseCase(roomMembership, chatPublisher);
	}

	@Bean
	MarkReadUseCase markReadUseCase(MessageGateway messageGateway, RoomGateway roomGateway, RoomMembership roomMembership,
	                                ChatPublisher chatPublisher){
		return new DefaultMarkReadUseCase(messageGateway, roomGateway, roomMembership, chatPublisher);
	}

	@Bean
	MessageHistoryUseCase messageHistoryUseCase(MessageGateway messageGateway, RoomMembership roomMembership){
		return new DefaultMessageHistoryUseCase(messageGateway, roomMembership);
	}
}
