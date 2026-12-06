package org.example.chitchat.core.constant;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public final class CacheKey{
	public static final String SESSION = "chitchat:session:refresh:";
	public static final String ACCESS = "chitchat:session:access:";
	public static final String ROTATED = "chitchat:session:rotated:";
	public static final String ROTATING = "chitchat:session:rotating:";
	public static final String MEMBER = "chitchat:room:member:";
	public static final String REVOKED_TOKEN = "chitchat:auth:revoked:";
	public static final String TICKET = "chitchat:ws:ticket:";
	public static final long SESSION_CACHE_MAX_SECONDS = 3 * 3600;
	public static final long ACCESS_CACHE_EARLY_EXPIRY_SECONDS = 45;
	public static final long ROTATION_GRACE_SECONDS = 60;
	public static final long ROTATION_LOCK_SECONDS = 30;
	public static final long MEMBER_CACHE_SECONDS = 600;

	private CacheKey(){
	}

	public static String member(String roomId, String userId){
		return MEMBER + roomId + ":" + userId;
	}
}
