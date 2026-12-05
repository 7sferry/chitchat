package org.example.chitchat.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/************************
 * Made by [MR Ferry™]  *
 * on Desember 2026     *
 ************************/

@ConfigurationProperties("app.token")
public record TokenProperties(String privateKey, String publicKey, long accessDurationInSeconds,
                              long refreshDurationInSeconds, long rotationDurationBeforeExpireInSeconds,
                              String cookiePath, boolean cookieSecure){
}
