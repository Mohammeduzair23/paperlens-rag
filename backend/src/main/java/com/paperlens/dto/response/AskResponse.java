package com.paperlens.dto.response;

import java.util.List;

public record AskResponse(String answer, List<String> citations) {
}
