package com.gatekeep.dto;

import jakarta.validation.constraints.NotBlank;

public class VaultInitRequest {

    @NotBlank
    private String verifier;

    public String getVerifier() { return verifier; }
    public void setVerifier(String verifier) { this.verifier = verifier; }
}
