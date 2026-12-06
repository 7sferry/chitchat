package org.example.chitchat.web.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.room.create.CreateRoomRequest;
import org.example.chitchat.core.room.create.CreateRoomUseCase;
import org.example.chitchat.core.room.detail.RoomDetailRequest;
import org.example.chitchat.core.room.detail.RoomDetailResponse;
import org.example.chitchat.core.room.detail.RoomDetailUseCase;
import org.example.chitchat.core.room.invite.RegenerateInviteRequest;
import org.example.chitchat.core.room.invite.RegenerateInviteUseCase;
import org.example.chitchat.core.room.join.JoinRoomRequest;
import org.example.chitchat.core.room.join.JoinRoomResponse;
import org.example.chitchat.core.room.join.JoinRoomUseCase;
import org.example.chitchat.core.room.leave.LeaveRoomRequest;
import org.example.chitchat.core.room.leave.LeaveRoomUseCase;
import org.example.chitchat.core.room.list.ListRoomsRequest;
import org.example.chitchat.core.room.list.ListRoomsResponse;
import org.example.chitchat.core.room.list.ListRoomsUseCase;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RestController
@RequestMapping("/rooms")
@RequiredArgsConstructor
public class RoomController{
	private final CreateRoomUseCase createRoomUseCase;
	private final ListRoomsUseCase listRoomsUseCase;
	private final RoomDetailUseCase roomDetailUseCase;
	private final JoinRoomUseCase joinRoomUseCase;
	private final RegenerateInviteUseCase regenerateInviteUseCase;
	private final LeaveRoomUseCase leaveRoomUseCase;

	@Transactional
	@PostMapping
	public ResponseEntity<RoomView> create(@AuthenticationPrincipal AuthPrincipal principal,
	                                       @RequestBody CreateRoomBody body){
		ResponseHolder<RoomView> holder = new ResponseHolder<>();
		createRoomUseCase.execute(new CreateRoomRequest(principal.userId(), body.name()), holder::set);
		return ResponseEntity.status(HttpStatus.CREATED).body(holder.get());
	}

	@GetMapping
	public ResponseEntity<ListRoomsResponse> list(@AuthenticationPrincipal AuthPrincipal principal){
		ResponseHolder<ListRoomsResponse> holder = new ResponseHolder<>();
		listRoomsUseCase.execute(new ListRoomsRequest(principal.userId()), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@GetMapping("/{roomId}")
	public ResponseEntity<RoomDetailResponse> detail(@AuthenticationPrincipal AuthPrincipal principal,
	                                                 @PathVariable("roomId") String roomId){
		ResponseHolder<RoomDetailResponse> holder = new ResponseHolder<>();
		roomDetailUseCase.execute(new RoomDetailRequest(principal.userId(), roomId), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@Transactional
	@PostMapping("/join")
	public ResponseEntity<JoinRoomResponse> join(@AuthenticationPrincipal AuthPrincipal principal,
	                                             @RequestBody JoinRoomBody body){
		ResponseHolder<JoinRoomResponse> holder = new ResponseHolder<>();
		joinRoomUseCase.execute(new JoinRoomRequest(principal.userId(), body.inviteCode()), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@PostMapping("/{roomId}/invite")
	public ResponseEntity<RoomView> regenerateInvite(@AuthenticationPrincipal AuthPrincipal principal,
	                                                 @PathVariable("roomId") String roomId){
		ResponseHolder<RoomView> holder = new ResponseHolder<>();
		regenerateInviteUseCase.execute(new RegenerateInviteRequest(principal.userId(), roomId), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@Transactional
	@PostMapping("/{roomId}/leave")
	public ResponseEntity<Void> leave(@AuthenticationPrincipal AuthPrincipal principal,
	                                  @PathVariable("roomId") String roomId){
		leaveRoomUseCase.execute(new LeaveRoomRequest(principal.userId(), roomId), () -> {
		});
		return ResponseEntity.noContent().build();
	}
}
