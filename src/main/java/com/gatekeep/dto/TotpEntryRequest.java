package com.gatekeep.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TotpEntryRequest {

    @NotBlank
    @Size(max = 128)
    private String label;

    @NotBlank
    @Size(max = 1024)
    private String encryptedSecret;

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public String getEncryptedSecret() { return encryptedSecret; }
    public void setEncryptedSecret(String encryptedSecret) { this.encryptedSecret = encryptedSecret; }
}
