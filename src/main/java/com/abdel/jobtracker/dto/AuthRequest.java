package com.abdel.jobtracker.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

/** Credentials for registration and login. Constraints in the {@link Registration} group do not apply to login. */
public record AuthRequest(
        @NotBlank(groups = Registration.class) @Size(max = 100, groups = Registration.class) String name,
        @NotBlank @Email(groups = Registration.class) @Size(max = 254, groups = Registration.class) String email,
        @NotBlank @Size(min = 8, groups = Registration.class) String password) {

    private static final int BCRYPT_MAX_BYTES = 72;

    public interface Registration {
    }

    @AssertTrue(message = "password must be at most 72 bytes long", groups = Registration.class)
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES;
    }
}
