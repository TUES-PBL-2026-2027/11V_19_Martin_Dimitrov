package com.notiflow.support;

import com.notiflow.identity.application.RegisterBusiness;
import org.springframework.boot.test.context.TestComponent;

import java.util.UUID;

@TestComponent
public class TestBusinesses {

    private final RegisterBusiness registerBusiness;

    TestBusinesses(RegisterBusiness registerBusiness) {
        this.registerBusiness = registerBusiness;
    }

    public TestBusiness register() {
        String email = UUID.randomUUID() + "@acme.com";
        RegisterBusiness.Registered registered = registerBusiness.register(new RegisterBusiness.Command(
                "test-invite", email, TestBusiness.PASSWORD, "Acme", "[Acme] ", " Bye"));
        return new TestBusiness(registered.businessId(), email, registered.apiKey());
    }
}
