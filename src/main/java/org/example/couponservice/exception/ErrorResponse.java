package org.example.couponservice.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

@Getter
@AllArgsConstructor
@Builder
public class ErrorResponse {
    private final int status;
    private final String message;
    private final Instant timestamp;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(hidden = true)
    private final Map<String, String> errors;
}
