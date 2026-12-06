package org.example.chitchat.web.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomView;
import org.example.chitchat.core.room.admin.SetAdminRequest;
import org.example.chitchat.core.room.admin.SetAdminUseCase;
import org.example.chitchat.core.room.delete.DeleteRoomRequest;
import org.example.chitchat.core.room.delete.DeleteRoomUseCase;
import org.example.chitchat.core.room.request.JoinRequestsResponse;
import org.example.chitchat.core.room.request.ListJoinRequestsRequest;
import org.example.chitchat.core.room.request.ListJoinRequestsUseCase;
import org.example.chitchat.core.room.request.ListMyJoinRequestsRequest;
import org.example.chitchat.core.room.request.ListMyJoinRequestsUseCase;
import org.example.chitchat.core.room.request.ResolveJoinRequestRequest;
import org.example.chitchat.core.room.request.ResolveJoinRequestUseCase;
import org.example.chitchat.core.room.settings.UpdateRoomSettingsRequest;
import org.example.chitchat.core.room.settings.UpdateRoomSettingsUseCase;
import org.example.chitchat.domain.room.RoomMember;
import org.example.chitchat.domain.session.AuthPrincipal;
import org.example.chitchat.web.tools.ResponseHolder;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
public class RoomModerationController{
	private final DeleteRoomUseCase deleteRoomUseCase;
	private final UpdateRoomSettingsUseCase updateRoomSettingsUseCase;
	private final SetAdminUseCase setAdminUseCase;
	private final ListJoinRequestsUseCase listJoinRequestsUseCase;
	private final ListMyJoinRequestsUseCase listMyJoinRequestsUseCase;
	private final ResolveJoinRequestUseCase resolveJoinRequestUseCase;

	@DeleteMapping("/{roomId}")
	public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthPrincipal principal, @PathVariable("roomId") String roomId){
		deleteRoomUseCase.execute(new DeleteRoomRequest(principal.userId(), roomId), () -> {
		});
		return ResponseEntity.noContent().build();
	}

	@Transactional
	@PatchMapping("/{roomId}")
	public ResponseEntity<RoomView> updateSettings(@AuthenticationPrincipal AuthPrincipal principal,
	                                               @PathVariable("roomId") String roomId, @RequestBody RoomSettingsBody body){
		ResponseHolder<RoomView> holder = new ResponseHolder<>();
		updateRoomSettingsUseCase.execute(new UpdateRoomSettingsRequest(principal.userId(), roomId, body.joinApproval()),
				holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@Transactional
	@PutMapping("/{roomId}/admins/{userId}")
	public ResponseEntity<RoomMember> appointAdmin(@AuthenticationPrincipal AuthPrincipal principal,
	                                               @PathVariable("roomId") String roomId,
	                                               @PathVariable("userId") String userId){
		return setAdmin(principal, roomId, userId, true);
	}

	@Transactional
	@DeleteMapping("/{roomId}/admins/{userId}")
	public ResponseEntity<RoomMember> removeAdmin(@AuthenticationPrincipal AuthPrincipal principal,
	                                              @PathVariable("roomId") String roomId,
	                                              @PathVariable("userId") String userId){
		return setAdmin(principal, roomId, userId, false);
	}

	@GetMapping("/requests")
	public ResponseEntity<JoinRequestsResponse> myRequests(@AuthenticationPrincipal AuthPrincipal principal){
		ResponseHolder<JoinRequestsResponse> holder = new ResponseHolder<>();
		listMyJoinRequestsUseCase.execute(new ListMyJoinRequestsRequest(principal.userId()), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@GetMapping("/{roomId}/requests")
	public ResponseEntity<JoinRequestsResponse> roomRequests(@AuthenticationPrincipal AuthPrincipal principal,
	                                                         @PathVariable("roomId") String roomId){
		ResponseHolder<JoinRequestsResponse> holder = new ResponseHolder<>();
		listJoinRequestsUseCase.execute(new ListJoinRequestsRequest(principal.userId(), roomId), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	@Transactional
	@PostMapping("/{roomId}/requests/{requestId}/approve")
	public ResponseEntity<Void> approve(@AuthenticationPrincipal AuthPrincipal principal,
	                                    @PathVariable("roomId") String roomId, @PathVariable("requestId") String requestId){
		return resolve(principal, roomId, requestId, true);
	}

	@Transactional
	@PostMapping("/{roomId}/requests/{requestId}/reject")
	public ResponseEntity<Void> reject(@AuthenticationPrincipal AuthPrincipal principal,
	                                   @PathVariable("roomId") String roomId, @PathVariable("requestId") String requestId){
		return resolve(principal, roomId, requestId, false);
	}

	private ResponseEntity<RoomMember> setAdmin(AuthPrincipal principal, String roomId, String userId, boolean admin){
		ResponseHolder<RoomMember> holder = new ResponseHolder<>();
		setAdminUseCase.execute(new SetAdminRequest(principal.userId(), roomId, userId, admin), holder::set);
		return ResponseEntity.ok(holder.get());
	}

	private ResponseEntity<Void> resolve(AuthPrincipal principal, String roomId, String requestId, boolean approve){
		resolveJoinRequestUseCase.execute(new ResolveJoinRequestRequest(principal.userId(), roomId, requestId, approve),
				() -> {
				});
		return ResponseEntity.noContent().build();
	}
}
