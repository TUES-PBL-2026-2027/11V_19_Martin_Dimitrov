package com.notiflow.templates.adapters;

import com.jayway.jsonpath.JsonPath;
import com.notiflow.shared.Channel;
import com.notiflow.shared.InvalidRequestException;
import com.notiflow.support.IntegrationTest;
import com.notiflow.support.TestBusiness;
import com.notiflow.support.TestBusinesses;
import com.notiflow.templates.application.TemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class TemplateIntegrationTest {

    static final String TEMPLATES = "/api/v1/templates";

    @Autowired
    MockMvc mvc;
    @Autowired
    TestBusinesses businesses;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    TemplateRenderer renderer;

    TestBusiness business;

    @BeforeEach
    void registerBusiness() {
        business = businesses.register();
    }

    @Test
    void createsReadsAndListsTemplates() throws Exception {
        String id = create("Welcome", false);
        create("Alert", false);

        send(get(TEMPLATES + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Welcome"))
                .andExpect(jsonPath("$.isDefault").value(false))
                .andExpect(jsonPath("$.contents.EMAIL.subject").value("Hello"))
                .andExpect(jsonPath("$.contents.EMAIL.body").value("Hi {{name}}"))
                .andExpect(jsonPath("$.contents.TELEGRAM.body").value("Hi"));
        send(get(TEMPLATES))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Alert"));
    }

    @Test
    void updateReplacesTheContents() throws Exception {
        String id = create("Welcome", true);

        send(put(TEMPLATES + "/" + id), """
                {"name": "Changed", "isDefault": true, "contents": {
                 "EMAIL": {"subject": "New", "body": "New body"}, "DISCORD": {"body": "Hey"}}}
                """).andExpect(status().isOk());

        send(get(TEMPLATES + "/" + id))
                .andExpect(jsonPath("$.name").value("Changed"))
                .andExpect(jsonPath("$.isDefault").value(true))
                .andExpect(jsonPath("$.contents.length()").value(2))
                .andExpect(jsonPath("$.contents.EMAIL.body").value("New body"))
                .andExpect(jsonPath("$.contents.DISCORD.body").value("Hey"));
    }

    @Test
    void deletesATemplate() throws Exception {
        String id = create("Welcome", false);

        send(delete(TEMPLATES + "/" + id)).andExpect(status().isNoContent());

        send(get(TEMPLATES + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void keepsOneDefaultPerBusiness() throws Exception {
        String first = create("First", true);
        String second = create("Second", true);

        send(get(TEMPLATES + "/" + first)).andExpect(jsonPath("$.isDefault").value(false));
        send(get(TEMPLATES + "/" + second)).andExpect(jsonPath("$.isDefault").value(true));
        assertThatThrownBy(() -> jdbc.update("UPDATE templates SET is_default = true WHERE business_id = ?",
                business.id())).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void rendersTheDefaultOrTheGivenTemplateOfTheBusiness() throws Exception {
        UUID id = UUID.fromString(create("Welcome", true));

        assertThat(renderer.render(business.id(), null, Channel.EMAIL, Map.of("name", "Ana")))
                .isEqualTo(new TemplateRenderer.RenderedTemplate(id, "Hello", "Hi Ana"));
        assertThat(renderer.render(business.id(), id, Channel.TELEGRAM, Map.of()).body()).isEqualTo("Hi");
        assertThatThrownBy(() -> renderer.render(businesses.register().id(), id, Channel.TELEGRAM, Map.of()))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void namesAreUniquePerBusiness() throws Exception {
        create("Welcome", false);

        send(post(TEMPLATES), body("Welcome", false)).andExpect(status().isConflict());
        business = businesses.register();
        send(post(TEMPLATES), body("Welcome", false)).andExpect(status().isCreated());
    }

    @Test
    void rejectsInvalidTemplates() throws Exception {
        send(post(TEMPLATES), "{\"name\": \"Empty\", \"contents\": {}}").andExpect(status().isBadRequest());
        send(post(TEMPLATES), "{\"name\": \"Null\", \"contents\": {\"IN_APP\": null}}")
                .andExpect(status().isBadRequest());
        send(post(TEMPLATES), "{\"name\": \"No subject\", \"contents\": {\"EMAIL\": {\"body\": \"Hi\"}}}")
                .andExpect(status().isBadRequest());
        send(post(TEMPLATES), "{\"name\": \"Unknown\", \"contents\": {\"SMS\": {\"body\": \"Hi\"}}}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void anotherBusinessCannotReachATemplate() throws Exception {
        String id = create("Welcome", true);

        business = businesses.register();

        send(get(TEMPLATES)).andExpect(jsonPath("$.length()").value(0));
        send(get(TEMPLATES + "/" + id)).andExpect(status().isNotFound());
        send(put(TEMPLATES + "/" + id), body("Stolen", true)).andExpect(status().isNotFound());
        send(delete(TEMPLATES + "/" + id)).andExpect(status().isNotFound());
    }

    private String create(String name, boolean isDefault) throws Exception {
        String response = send(post(TEMPLATES), body(name, isDefault))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private static String body(String name, boolean isDefault) {
        return """
                {"name": "%s", "isDefault": %s, "contents": {
                 "EMAIL": {"subject": "Hello", "body": "Hi {{name}}"}, "TELEGRAM": {"body": "Hi"}}}
                """.formatted(name, isDefault);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return send(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("X-API-Key", business.apiKey()));
    }
}
