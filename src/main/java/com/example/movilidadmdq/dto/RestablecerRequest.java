package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contraseña nueva con el código del enlace que llegó por mail (RF30). Misma regla que el registro. */
public record RestablecerRequest(
        @Schema(description = "Código del enlace del mail")
        @NotBlank(message = "Falta el código del enlace")
        String token,

        @Schema(description = "Contraseña nueva", example = "surfbody2333")
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
        String password
) {}
