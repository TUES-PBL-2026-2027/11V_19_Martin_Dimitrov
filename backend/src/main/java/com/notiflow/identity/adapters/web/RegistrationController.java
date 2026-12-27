package com.notiflow.identity.adapters.web;

import com.notiflow.identity.application.RegisterBusiness;
import com.notiflow.shared.web.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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

import java.util.UUID;

@RestController
@Tag(name = "Business")
class RegistrationController {

    private final RegisterBusiness registerBusiness;

    RegistrationController(RegisterBusiness registerBusiness) {
        this.registerBusiness = registerBusiness;
    }

    @Operation(summary = "Register a business and get its API key")
    @SecurityRequirements
    @ErrorResponses({400, 403, 409})
    @PostMapping("/api/v1/businesses")
    @ResponseStatus(HttpStatus.CREATED)
    RegistrationResponse register(@Valid @RequestBody RegistrationRequest request) {
        var registered = registerBusiness.register(new RegisterBusiness.Command(request.inviteCode(),
                request.loginEmail(), request.password(), request.companyName(), request.messagePrefix(),
                request.messageSuffix()));
        return new RegistrationResponse(registered.businessId(), registered.apiKey());
    }

    record RegistrationRequest(
            @NotBlank @Schema(example = FakeExamples.INVITE_CODE, description = FakeExamples.NOTE)
            String inviteCode,
            @NotBlank @Email @Size(max = 254) @Schema(example = "owner@example.com") String loginEmail,
            @NotNull @Size(min = 10, max = 72)
            @Schema(example = FakeExamples.PASSWORD, description = FakeExamples.NOTE)
            String password,
            @NotBlank @Size(max = 200) String companyName,
            @NotNull @Size(max = 200) String messagePrefix,
            @NotNull @Size(max = 200) String messageSuffix) {
    }

    record RegistrationResponse(
            UUID businessId,
            @Schema(example = FakeExamples.API_KEY, description = FakeExamples.NOTE) String apiKey) {
    }
}
