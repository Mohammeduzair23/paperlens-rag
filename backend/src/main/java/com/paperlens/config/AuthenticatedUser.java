package com.paperlens.config;

import java.util.UUID;

/** The signed-in user, as carried in the JWT. Controllers receive it via @AuthenticationPrincipal. */
public record AuthenticatedUser(UUID id, String email) {
}