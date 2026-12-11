package com.auth.mfa.totp.model;

import com.auth.mfa.totp.security.TotpSecretEncryptionConverter;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "totp_credentials")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TotpCredential {

    @Id
    @Column(length = 100)
    private String subject;

    @Convert(converter = TotpSecretEncryptionConverter.class)
    @Column(nullable = false)
    private String secret;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
