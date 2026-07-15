package com.gatekeep.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ConfigController {

    @Value("${app.sitename}")
    private String sitename;

    @GetMapping("/api/config")
    public Map<String, String> config() {
        return Map.of("sitename", sitename);
    }
}
