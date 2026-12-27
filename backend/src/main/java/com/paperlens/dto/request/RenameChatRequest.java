package com.paperlens.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameChatRequest(@NotBlank @Size(max = 120) String title) {
}