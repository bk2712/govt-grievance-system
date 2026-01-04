package com.example.demo.service;

import org.springframework.stereotype.Service;
import org.springframework.util.PropertyPlaceholderHelper;

import java.util.Map;

@Service
public class TemplateServiceImpl {
    private static final PropertyPlaceholderHelper PLACEHOLDER_HELPER =
            new PropertyPlaceholderHelper("${", "}");

    public static String resolve(String template, Map<String, String> values) {
        return PLACEHOLDER_HELPER.replacePlaceholders(template, values::get);
    }
}
