package com.example.jwt.dto;

import com.example.jwt.model.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Registration data with role selection")
public class RegisterRequest {

    @NotBlank
    @Schema(description = "Unique username", example = "jan")
    private String username;

    @NotBlank
    @Schema(description = "User password", example = "haslo123")
    private String password;

    @NotNull
    @Schema(description = "Account role", example = "USER", allowableValues = {"USER", "ADMIN", "SUPER_USER"})
    private Role role;
}
