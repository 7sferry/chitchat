package org.example.chitchat.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ConfigurationProperties("app.ws")
public record WsProperties(List<String> allowedOrigins, long ticketDurationInSeconds){
}
