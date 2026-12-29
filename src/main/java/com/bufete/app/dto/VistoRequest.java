package com.bufete.app.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VistoRequest {

    @NotNull
    private Long hastaId;
}
