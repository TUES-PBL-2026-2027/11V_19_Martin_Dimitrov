package com.notiflow.support;

import java.util.UUID;

public record TestBusiness(UUID id, String email, String apiKey) {

    public static final String PASSWORD = "a long password";
}
