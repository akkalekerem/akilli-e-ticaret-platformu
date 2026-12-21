package com.eticaret.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Kullanıcının kendi cümlesiyle yazdığı istek, ör. "okul için 20 bine kadar bilgisayar". */
public record SmartSearchRequest(@NotBlank(message = "Ne aradığınızı yazın") @Size(max = 300) String query) {
}
