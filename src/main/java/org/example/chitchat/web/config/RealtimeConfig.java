package org.example.chitchat.web.config;

import lombok.RequiredArgsConstructor;
import org.example.chitchat.gateway.realtime.ChatChannel;
import org.example.chitchat.gateway.realtime.RevokedTokenChannel;
import org.example.chitchat.web.realtime.ChatWebSocketHandler;
import org.example.chitchat.web.realtime.RedisChatSubscriber;
import org.example.chitchat.web.realtime.RedisTokenRevokedSubscriber;
import org.example.chitchat.web.realtime.TicketHandshakeInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@Configuration
@EnableWebSocket
@EnableScheduling
@RequiredArgsConstructor
public class RealtimeConfig implements WebSocketConfigurer{
	private static final int MAX_TEXT_MESSAGE_BYTES = 16 * 1024;
	private static final long MAX_IDLE_MILLIS = 90_000L;

	private final ChatWebSocketHandler chatWebSocketHandler;
	private final TicketHandshakeInterceptor ticketHandshakeInterceptor;
	private final WsProperties wsProperties;

	@Override
	public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){
		registry.addHandler(chatWebSocketHandler, "/ws")
				.addInterceptors(ticketHandshakeInterceptor)
				.setAllowedOriginPatterns(wsProperties.allowedOrigins().toArray(String[]::new));
	}

	@Bean
	ServletServerContainerFactoryBean webSocketContainer(){
		ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
		container.setMaxTextMessageBufferSize(MAX_TEXT_MESSAGE_BYTES);
		container.setMaxSessionIdleTimeout(MAX_IDLE_MILLIS);
		return container;
	}

	@Bean
	RedisMessageListenerContainer chatListenerContainer(RedisConnectionFactory connectionFactory,
	                                                    RedisChatSubscriber subscriber,
	                                                    RedisTokenRevokedSubscriber revokedSubscriber){
		RedisMessageListenerContainer container = new RedisMessageListenerContainer();
		container.setConnectionFactory(connectionFactory);
		container.addMessageListener(subscriber, new PatternTopic(ChatChannel.PATTERN));
		container.addMessageListener(subscriber, new PatternTopic(ChatChannel.USER_PATTERN));
		container.addMessageListener(revokedSubscriber, new ChannelTopic(RevokedTokenChannel.NAME));
		return container;
	}
}
