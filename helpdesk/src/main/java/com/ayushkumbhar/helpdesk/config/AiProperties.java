package com.ayushkumbhar.helpdesk.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Works with any provider that offers an OpenAI-compatible chat API. An empty key turns AI off. */
@Validated
@ConfigurationProperties("app.ai")
public record AiProperties(
        @NotBlank String baseUrl, @NotNull String apiKey, @NotBlank String model, @Min(1) int dailyLimit) {

    public boolean enabled() {
        return !apiKey.isBlank();
    }
}
