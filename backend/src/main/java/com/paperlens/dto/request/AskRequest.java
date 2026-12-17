package com.paperlens.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AskRequest(@NotBlank @Size(max = AskRequest.MAX_QUESTION_LENGTH) String question) {

    public static final int MAX_QUESTION_LENGTH = 1000;
}