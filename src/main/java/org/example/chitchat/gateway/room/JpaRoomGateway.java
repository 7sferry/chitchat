package org.example.chitchat.gateway.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.MemberRoom;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.common.exception.ConflictException;
import org.example.chitchat.domain.room.JoinRequest;
import org.example.chitchat.domain.room.MemberRole;
import org.example.chitchat.domain.room.Room;
import org.example.chitchat.domain.room.RoomMember;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Component
@RequiredArgsConstructor
public class JpaRoomGateway implements RoomGateway{
	private final RoomJpaRepository roomRepository;
	private final RoomMemberJpaRepository memberRepository;
	private final JoinRequestJpaRepository joinRequestRepository;
	private final IdGenerator idGenerator;

	@Override
	public Room save(Room room){
		RoomJpa entity = roomRepository.findById(room.id()).orElseGet(() -> {
			RoomJpa created = new RoomJpa();
			created.setId(room.id());
			created.setCreatedAt(room.createdAt());
			return created;
		});
		entity.setName(room.name());
		entity.setOwnerId(room.ownerId());
		entity.setInviteCode(room.inviteCode());
		entity.setJoinApproval(room.joinApproval());
		entity.setDeletedAt(room.deletedAt());
		entity.setUpdatedAt(Instant.now());
		try{
			return construct(roomRepository.saveAndFlush(entity));
		} catch(DataIntegrityViolationException e){
			throw new ConflictException("Invite code collided, try again");
		}
	}

	@Override
	public Optional<Room> findById(String roomId){
		return roomRepository.findByIdAndDeletedAtIsNull(roomId).map(JpaRoomGateway::construct);
	}

	@Override
	public Optional<Room> findByInviteCode(String inviteCode){
		return roomRepository.findByInviteCodeAndDeletedAtIsNull(inviteCode).map(JpaRoomGateway::construct);
	}

	@Override
	public boolean existsByInviteCode(String inviteCode){
		return roomRepository.existsByInviteCode(inviteCode);
	}

	@Override
	public List<MemberRoom> findByMember(String userId){
		return roomRepository.findByMember(userId).stream()
				.map(row -> new MemberRoom(construct((RoomJpa) row[0]), (MemberRole) row[1]))
				.toList();
	}

	@Override
	public boolean addMember(String roomId, String userId, Instant joinedAt, MemberRole role){
		return memberRepository.insertIfAbsent(idGenerator.generateId(), roomId, userId, joinedAt, role.name()) == 1;
	}

	@Override
	public void removeMember(String roomId, String userId){
		memberRepository.deleteMember(roomId, userId);
	}

	@Override
	public boolean isMember(String roomId, String userId){
		return memberRepository.isActiveMember(roomId, userId);
	}

	@Override
	public List<RoomMember> findMembers(String roomId){
		return memberRepository.findMembers(roomId);
	}

	@Override
	public Optional<RoomMember> findMember(String roomId, String userId){
		return memberRepository.findMember(roomId, userId);
	}

	@Override
	public boolean setRole(String roomId, String userId, MemberRole role){
		return memberRepository.setRole(roomId, userId, role.name()) == 1;
	}

	@Override
	public boolean markRead(String roomId, String userId, String messageId){
		return memberRepository.markRead(roomId, userId, messageId) == 1;
	}

	@Override
	public boolean addJoinRequest(String id, String roomId, String userId, Instant requestedAt){
		return joinRequestRepository.insertIfAbsent(id, roomId, userId, requestedAt) == 1;
	}

	@Override
	public Optional<JoinRequest> findJoinRequest(String requestId){
		return joinRequestRepository.findView(requestId);
	}

	@Override
	public Optional<JoinRequest> findJoinRequest(String roomId, String userId){
		return joinRequestRepository.findView(roomId, userId);
	}

	@Override
	public List<JoinRequest> findJoinRequests(String roomId){
		return joinRequestRepository.findByRoom(roomId);
	}

	@Override
	public List<JoinRequest> findJoinRequestsOf(String userId){
		return joinRequestRepository.findByUser(userId);
	}

	@Override
	public boolean removeJoinRequest(String requestId){
		return joinRequestRepository.deleteRequest(requestId) == 1;
	}

	private static Room construct(RoomJpa entity){
		return new Room(entity.getId(), entity.getName(), entity.getOwnerId(), entity.getInviteCode(),
				entity.isJoinApproval(), entity.getCreatedAt(), entity.getDeletedAt());
	}
}
