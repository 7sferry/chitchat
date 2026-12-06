package org.example.chitchat.core.tools;

import java.time.Duration;
import java.util.Collection;
import java.util.Set;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

public interface TokenRevocation{
	void revoke(String tokenId, Duration remaining);

	boolean isRevoked(String tokenId);

	Set<String> revokedAmong(Collection<String> tokenIds);
}
