package com.notiflow.support;

import jakarta.servlet.http.Cookie;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.concurrent.ThreadLocalRandom;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** Behaves like a browser: keeps the session and sends the CSRF cookie back as a header. */
public class DashboardClient {

    private final MockMvc mvc;
    private MockHttpSession session = new MockHttpSession();
    private Cookie csrf;
    private String ip = "10.%d.%d.%d".formatted(randomByte(), randomByte(), randomByte());

    public DashboardClient(MockMvc mvc) {
        this.mvc = mvc;
    }

    public DashboardClient withIp(String newIp) {
        ip = newIp;
        return this;
    }

    public ResultActions login(String email, String password) throws Exception {
        send(get("/api/v1/business"));
        return sendWithCsrf(post("/api/v1/session").param("email", email).param("password", password));
    }

    public ResultActions sendWithCsrf(MockHttpServletRequestBuilder request) throws Exception {
        return send(request.header("X-XSRF-TOKEN", csrf.getValue()));
    }

    public ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        request.session(session).remoteAddress(ip);
        ResultActions result = mvc.perform(csrf == null ? request : request.cookie(csrf));
        remember(result.andReturn());
        return result;
    }

    private static int randomByte() {
        return ThreadLocalRandom.current().nextInt(256);
    }

    private void remember(MvcResult result) {
        MockHttpServletResponse response = result.getResponse();
        Cookie newCsrf = response.getCookie("XSRF-TOKEN");
        if (newCsrf != null) {
            csrf = newCsrf.getMaxAge() == 0 ? null : newCsrf;
        }
        if (result.getRequest().getSession(false) instanceof MockHttpSession current) {
            session = current;
        }
    }
}
