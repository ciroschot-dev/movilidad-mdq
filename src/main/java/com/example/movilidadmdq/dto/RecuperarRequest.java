package com.example.movilidadmdq.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Pedido de un enlace para elegir una contraseña nueva (RF30). */
public record RecuperarRequest(
        @Schema(description = "Email de la cuenta", example = "juan@mail.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no es válido")
        String email
) {}
