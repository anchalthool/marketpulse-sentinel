package com.marketpulse.sentinel.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMax;

public record ReplayRequestDto(

        @NotBlank(message = "Replay mode is required")
        String mode,

        @Positive(
                message = "Speed multiplier must be positive"
        )
        @DecimalMax(
                value = "100.0",
                message = "Speed multiplier cannot exceed 100"
        )
        Double speedMultiplier

) {
}