package com.example.democyber.controller;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> home() {
        return Map.of(
                "application", "democyber",
                "status", "UP",
                "message", "Welcome to Democyber DevSecOps API"
        );
    }
}
