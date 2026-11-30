package com.example.ccm.shared.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("ccm.security")
public record SecurityProperties(String jwtSecret, int accessTokenMinutes) {
}
