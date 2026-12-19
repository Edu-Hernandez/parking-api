package com.edu.parking_api.members.application.dto;

import java.util.UUID;

public record ResetMemberPasswordCommand(
        UUID companyId,
        UUID userId,
        String newPassword
) {}
