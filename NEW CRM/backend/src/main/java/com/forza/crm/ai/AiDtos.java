package com.forza.crm.ai;

import java.util.List;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AiDtos {
    private AiDtos() {}

    public record AiActionRequest(
        @NotBlank String type,
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @Size(max = 180) String companyName,
        @Size(max = 80) String source
    ) {}

    public record AiChatRequest(
        @NotBlank(message = "Message is required.") @Size(max = 2000) String message,
        @Size(max = 40) String contextType,
        UUID contextId,
        AiActionRequest action
    ) {}

    public record AiCreatedRecord(String type, UUID id, String label, String href) {}

    public record AiChatResponse(
        String reply,
        boolean configured,
        String provider,
        String model,
        List<String> toolsUsed,
        AiCreatedRecord createdRecord
    ) {}

    public record AiStatusResponse(
        boolean configured,
        String provider,
        String model
    ) {}
}
