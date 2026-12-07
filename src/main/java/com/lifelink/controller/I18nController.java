package com.lifelink.controller;

import com.lifelink.service.I18nService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/i18n")
@Tag(name = "I18n", description = "UI message bundles")
public class I18nController {

    private final I18nService i18nService;

    public I18nController(I18nService i18nService) {
        this.i18nService = i18nService;
    }

    @GetMapping("/messages")
    @Operation(summary = "Get the UI message bundle for a language (en, ur)")
    public ResponseEntity<Map<String, String>> messages(
            @RequestParam(defaultValue = "en") String lang) {
        return ResponseEntity.ok(i18nService.messages(lang));
    }

    @GetMapping("/languages")
    @Operation(summary = "List available languages")
    public ResponseEntity<Map<String, Map<String, String>>> languages() {
        return ResponseEntity.ok(i18nService.all());
    }
}
