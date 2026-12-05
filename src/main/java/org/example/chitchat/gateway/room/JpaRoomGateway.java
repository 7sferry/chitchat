package org.example.chitchat.gateway.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.domain.common.exception.ConflictException;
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
		entity.setUpdatedAt(Instant.now());
		try{
			return construct(roomRepository.saveAndFlush(entity));
		} catch(DataIntegrityViolationException e){
			throw new ConflictException("Invite code collided, try again");
		}
	}

	@Override
	public Optional<Room> findById(String roomId){
		return roomRepository.findById(roomId).map(JpaRoomGateway::construct);
	}

	@Override
	public Optional<Room> findByInviteCode(String inviteCode){
		return roomRepository.findByInviteCode(inviteCode).map(JpaRoomGateway::construct);
	}

	@Override
	public boolean existsByInviteCode(String inviteCode){
		return roomRepository.existsByInviteCode(inviteCode);
	}

	@Override
	public List<Room> findByMember(String userId){
		return roomRepository.findByMember(userId).stream().map(JpaRoomGateway::construct).toList();
	}

	@Override
	public boolean addMember(String roomId, String userId, Instant joinedAt){
		RoomMemberJpa entity = new RoomMemberJpa();
		entity.setId(idGenerator.generateId());
		entity.setRoomId(roomId);
		entity.setUserId(userId);
		entity.setJoinedAt(joinedAt);
		try{
			memberRepository.saveAndFlush(entity);
			return true;
		} catch(DataIntegrityViolationException e){
			return false;
		}
	}

	@Override
	public void removeMember(String roomId, String userId){
		memberRepository.deleteMember(roomId, userId);
	}

	@Override
	public boolean isMember(String roomId, String userId){
		return memberRepository.existsByRoomIdAndUserId(roomId, userId);
	}

	@Override
	public List<RoomMember> findMembers(String roomId){
		return memberRepository.findMembers(roomId);
	}

	@Override
	public Optional<RoomMember> findMember(String roomId, String userId){
		return memberRepository.findMember(roomId, userId);
	}

	private static Room construct(RoomJpa entity){
		return new Room(entity.getId(), entity.getName(), entity.getOwnerId(), entity.getInviteCode(),
				entity.getCreatedAt());
	}
}
