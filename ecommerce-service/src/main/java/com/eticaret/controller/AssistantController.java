package com.eticaret.controller;

import com.eticaret.ai.AiAssistant;
import com.eticaret.dto.SmartSearchRequest;
import com.eticaret.dto.SmartSearchResponse;
import com.eticaret.service.SmartSearchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Alışveriş asistanı: yapay zekânın durumu ve doğal dille arama. */
@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AiAssistant ai;
    private final SmartSearchService smartSearchService;

    public AssistantController(AiAssistant ai, SmartSearchService smartSearchService) {
        this.ai = ai;
        this.smartSearchService = smartSearchService;
    }

    /** Arayüz bu bilgiyle "Yapay zekâ: Gemini" ya da "Kurallı mod" rozetini gösterir. */
    @GetMapping("/status")
    public AiAssistant.AiStatus status() {
        return ai.status();
    }

    /** Örnek gövde: {"query": "okul için 35 bine kadar bilgisayar ve yanına çanta"} */
    @PostMapping("/search")
    public SmartSearchResponse search(@Valid @RequestBody SmartSearchRequest request) {
        return smartSearchService.search(request.query());
    }
}
