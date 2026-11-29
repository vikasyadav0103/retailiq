package com.innov8labs.retailiq.copilot;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CopilotChatRequest(
        @NotBlank @Size(max = 2000) String message,
        @Valid @Size(max = 6) List<ChatTurnRequest> history) {
    public record ChatTurnRequest(
            @NotBlank @Size(max = 20) String role,
            @NotBlank @Size(max = 2000) String content) {}
}
