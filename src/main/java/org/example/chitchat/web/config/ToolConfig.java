package org.example.chitchat.web.config;

import com.password4j.Argon2Function;
import com.password4j.types.Argon2;
import lombok.SneakyThrows;
import org.example.chitchat.core.message.MessageGateway;
import org.example.chitchat.core.room.DefaultInviteCodeIssuer;
import org.example.chitchat.core.room.DefaultRoomMembership;
import org.example.chitchat.core.room.DefaultRoomNotifier;
import org.example.chitchat.core.room.InviteCodeIssuer;
import org.example.chitchat.core.room.RoomGateway;
import org.example.chitchat.core.room.RoomMembership;
import org.example.chitchat.core.room.RoomNotifier;
import org.example.chitchat.core.session.DefaultSessionCache;
import org.example.chitchat.core.session.SessionCache;
import org.example.chitchat.core.session.SessionGateway;
import org.example.chitchat.core.tools.CacheHandler;
import org.example.chitchat.core.tools.ChatPublisher;
import org.example.chitchat.core.tools.IdGenerator;
import org.example.chitchat.core.tools.InviteCodeGenerator;
import org.example.chitchat.core.tools.PasswordTool;
import org.example.chitchat.core.tools.TokenProcessor;
import org.example.chitchat.core.tools.TokenRevocation;
import org.example.chitchat.gateway.cache.RedisCacheHandler;
import org.example.chitchat.gateway.realtime.RedisChatPublisher;
import org.example.chitchat.gateway.realtime.RedisTokenRevocation;
import org.example.chitchat.web.tools.Argon2PasswordTool;
import org.example.chitchat.web.tools.JwtTokenParser;
import org.example.chitchat.web.tools.JwtTokenProcessor;
import org.example.chitchat.web.tools.SecureInviteCodeGenerator;
import org.example.chitchat.web.tools.UlidIdGenerator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password4j.Argon2Password4jPasswordEncoder;
import tools.jackson.databind.ObjectMapper;

import java.security.KeyFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Configuration
@EnableConfigurationProperties({TokenProperties.class, WsProperties.class})
public class ToolConfig{
	private static final String KEY_ALGORITHM = "Ed25519";

	@Bean
	IdGenerator idGenerator(){
		return new UlidIdGenerator();
	}

	@Bean
	InviteCodeGenerator inviteCodeGenerator(){
		return new SecureInviteCodeGenerator();
	}

	@Bean
	PasswordTool passwordTool(){
		return new Argon2PasswordTool(new Argon2Password4jPasswordEncoder(
				Argon2Function.getInstance(15360, 2, 1, 32, Argon2.ID)));
	}

	@SneakyThrows
	@Bean
	TokenProcessor tokenProcessor(TokenProperties properties){
		KeyFactory keyFactory = KeyFactory.getInstance(KEY_ALGORITHM);
		return new JwtTokenProcessor(
				keyFactory.generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(properties.privateKey()))),
				properties.accessDurationInSeconds(),
				properties.refreshDurationInSeconds(),
				properties.rotationDurationBeforeExpireInSeconds());
	}

	@SneakyThrows
	@Bean
	JwtTokenParser jwtTokenParser(TokenProperties properties){
		return new JwtTokenParser(KeyFactory.getInstance(KEY_ALGORITHM)
				.generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(properties.publicKey()))));
	}

	@Bean
	CacheHandler cacheHandler(StringRedisTemplate redisTemplate, ObjectMapper objectMapper){
		return new RedisCacheHandler(redisTemplate, objectMapper);
	}

	@Bean
	ChatPublisher chatPublisher(StringRedisTemplate redisTemplate, ObjectMapper objectMapper){
		return new RedisChatPublisher(redisTemplate, objectMapper);
	}

	@Bean
	TokenRevocation tokenRevocation(StringRedisTemplate redisTemplate){
		return new RedisTokenRevocation(redisTemplate);
	}

	@Bean
	SessionCache sessionCache(SessionGateway sessionGateway, CacheHandler cacheHandler, TokenProcessor tokenProcessor){
		return new DefaultSessionCache(sessionGateway, cacheHandler, tokenProcessor);
	}

	@Bean
	RoomMembership roomMembership(RoomGateway roomGateway, CacheHandler cacheHandler){
		return new DefaultRoomMembership(roomGateway, cacheHandler);
	}

	@Bean
	RoomNotifier roomNotifier(RoomGateway roomGateway, MessageGateway messageGateway, ChatPublisher chatPublisher,
	                          IdGenerator idGenerator){
		return new DefaultRoomNotifier(roomGateway, messageGateway, chatPublisher, idGenerator);
	}

	@Bean
	InviteCodeIssuer inviteCodeIssuer(RoomGateway roomGateway, InviteCodeGenerator inviteCodeGenerator){
		return new DefaultInviteCodeIssuer(roomGateway, inviteCodeGenerator);
	}
}
