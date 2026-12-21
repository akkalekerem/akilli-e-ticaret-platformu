package com.eticaret.pattern.search;

import com.eticaret.dto.SmartSearchResponse.Hit;

import java.util.List;

/** Bir arama stratejisinin cevabı. mode: AI ya da RULES. */
public record SearchResult(String mode, String summary, List<Hit> items) {
}
