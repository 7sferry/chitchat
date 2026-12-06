package org.example.chitchat.web.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.chitchat.core.tools.TokenRevocation;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Slf4j
@Component
@RequiredArgsConstructor
public class SocketExpirySweeper{
	private final ChatSessionRegistry registry;
	private final TokenRevocation tokenRevocation;

	@Scheduled(fixedDelay = 1000)
	public void closeExpiredSockets(){
		registry.closeExpired(Instant.now());
	}

	@Scheduled(fixedDelay = 5000)
	public void closeRevokedSockets(){
		Set<String> tokenIds = registry.tokenIds();
		if(tokenIds.isEmpty()){
			return;
		}
		try{
			tokenRevocation.revokedAmong(tokenIds).forEach(registry::closeRevoked);
		} catch(RuntimeException e){
			log.warn("failed to check revoked socket tokens", e);
		}
	}
}
