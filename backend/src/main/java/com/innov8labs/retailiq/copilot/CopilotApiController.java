package com.innov8labs.retailiq.copilot;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/copilot")
@CrossOrigin(origins = "${retailiq.frontend-origin:http://localhost:5173}")
public class CopilotApiController {
    private final CopilotContextService context;
    private final CopilotChatService chat;

    public CopilotApiController(CopilotContextService context, CopilotChatService chat) {
        this.context = context;
        this.chat = chat;
    }

    @GetMapping("/context")
    public CopilotContext getContext(@PathVariable UUID merchantId) {
        return context.build(merchantId);
    }

    @PostMapping("/chat")
    public CopilotChatService.ChatResponse chat(@PathVariable UUID merchantId,
            @Valid @RequestBody CopilotChatRequest request) {
        List<CopilotChatService.ChatTurn> history = request.history() == null ? List.of()
                : request.history().stream()
                    .filter(turn -> "user".equals(turn.role()) || "assistant".equals(turn.role()))
                    .map(turn -> new CopilotChatService.ChatTurn(turn.role(), turn.content()))
                    .toList();
        return chat.chat(merchantId, request.message(), history);
    }
}
