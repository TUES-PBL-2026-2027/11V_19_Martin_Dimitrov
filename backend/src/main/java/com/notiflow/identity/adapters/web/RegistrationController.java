package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.RegisterBusiness;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class RegistrationController {

    private final RegisterBusiness registerBusiness;

    RegistrationController(RegisterBusiness registerBusiness) {
        this.registerBusiness = registerBusiness;
    }

    @PostMapping("/api/v1/businesses")
    @ResponseStatus(HttpStatus.CREATED)
    RegisterBusiness.Registered register(@Valid @RequestBody RegistrationRequest request) {
        return registerBusiness.register(new RegisterBusiness.Command(request.inviteCode(), request.loginEmail(),
                request.password(), request.companyName(), request.messagePrefix(), request.messageSuffix()));
    }

    record RegistrationRequest(
            @NotBlank String inviteCode,
            @NotBlank @Email @Size(max = 254) String loginEmail,
            @NotNull @Size(min = 10, max = 72) String password,
            @NotBlank @Size(max = 200) String companyName,
            @NotNull @Size(max = 200) String messagePrefix,
            @NotNull @Size(max = 200) String messageSuffix) {
    }
}
