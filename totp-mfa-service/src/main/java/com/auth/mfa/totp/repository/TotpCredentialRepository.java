package com.auth.mfa.totp.repository;

import com.auth.mfa.totp.model.TotpCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TotpCredentialRepository extends JpaRepository<TotpCredential, String> {
}
