package com.notiflow.templates.domain;

import com.notiflow.shared.InvalidRequestException;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record TemplateContent(String subject, String body) {

    private static final Pattern VARIABLE = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_.-]+)\\s*}}");

    public TemplateContent render(Map<String, String> variables) {
        Set<String> missing = new TreeSet<>();
        TemplateContent rendered = new TemplateContent(
                replaceVariables(subject, variables, missing), replaceVariables(body, variables, missing));
        if (!missing.isEmpty()) {
            throw new InvalidRequestException("Missing template variables: " + String.join(", ", missing));
        }
        return rendered;
    }

    private static String replaceVariables(String text, Map<String, String> variables, Set<String> missing) {
        if (text == null) {
            return null;
        }
        return VARIABLE.matcher(text).replaceAll(match -> {
            String value = variables.get(match.group(1));
            if (value == null) {
                missing.add(match.group(1));
                return "";
            }
            return Matcher.quoteReplacement(value);
        });
    }
}
