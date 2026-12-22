package com.notiflow.templates.domain;

import com.notiflow.shared.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TemplateContentTest {

    @Test
    void replacesVariablesInSubjectAndBody() {
        TemplateContent content = new TemplateContent("Order {{id}}", "Hi {{ name }}, order {{id}} is ready");

        assertThat(content.render(Map.of("id", "7", "name", "Ana", "unused", "x")))
                .isEqualTo(new TemplateContent("Order 7", "Hi Ana, order 7 is ready"));
    }

    @Test
    void insertsValuesLiterally() {
        TemplateContent content = new TemplateContent(null, "{{a}}");

        assertThat(content.render(Map.of("a", "$1 \\ {{b}}")).body()).isEqualTo("$1 \\ {{b}}");
    }

    @Test
    void reportsEveryMissingVariable() {
        TemplateContent content = new TemplateContent("{{b}}", "{{a}} {{b}} {{c}}");

        assertThatThrownBy(() -> content.render(Map.of("c", "x")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Missing template variables: a, b");
    }
}
