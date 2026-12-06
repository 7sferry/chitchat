package org.example.chitchat.core.room;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.core.constant.CacheKey;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.domain.common.exception.NotFoundException;

import java.time.Duration;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@RequiredArgsConstructor
public class DefaultRoomMembership implements RoomMembership{
	private final RoomGateway roomGateway;
	private final CacheHandler cacheHandler;

	@Override
	public boolean isMember(String roomId, String userId){
		if(isBlank(roomId) || isBlank(userId)){
			return false;
		}
		String key = CacheKey.member(roomId, userId);
		if(cacheHandler.get(key).isPresent()){
			return true;
		}
		boolean member = roomGateway.isMember(roomId, userId);
		if(member){
			cacheHandler.set(key, "1", Duration.ofSeconds(CacheKey.MEMBER_CACHE_SECONDS));
		}
		return member;
	}

	@Override
	public void requireMember(String roomId, String userId){
		if(!isMember(roomId, userId)){
			throw new NotFoundException("Room not found");
		}
	}

	@Override
	public void forget(String roomId, String userId){
		cacheHandler.delete(CacheKey.member(roomId, userId));
	}

	private static boolean isBlank(String value){
		return value == null || value.isBlank();
	}
}
