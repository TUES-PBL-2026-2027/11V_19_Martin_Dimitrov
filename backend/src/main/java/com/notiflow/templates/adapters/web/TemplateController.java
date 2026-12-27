package com.notiflow.templates.adapters.web;

import com.notiflow.shared.Channel;
import com.notiflow.shared.web.ErrorResponses;
import com.notiflow.templates.application.TemplateService;
import com.notiflow.templates.domain.Template;
import com.notiflow.templates.domain.TemplateContent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@Tag(name = "Templates")
@RequestMapping("/api/v1/templates")
class TemplateController {

    private final TemplateService templates;

    TemplateController(TemplateService templates) {
        this.templates = templates;
    }

    @Operation(summary = "Create a template",
            description = "Write variables as {{name}}. Only EMAIL content has a subject, and it needs one.")
    @ErrorResponses({400, 401, 403, 409})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TemplateResponse create(@AuthenticationPrincipal UUID businessId, @Valid @RequestBody TemplateRequest request) {
        return TemplateResponse.from(templates.create(businessId, request.toDraft()));
    }

    @Operation(summary = "List the templates")
    @ErrorResponses(401)
    @GetMapping
    List<TemplateResponse> list(@AuthenticationPrincipal UUID businessId) {
        return templates.list(businessId).stream().map(TemplateResponse::from).toList();
    }

    @Operation(summary = "Show a template")
    @ErrorResponses({400, 401, 404})
    @GetMapping("/{id}")
    TemplateResponse get(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id) {
        return TemplateResponse.from(templates.get(businessId, id));
    }

    @Operation(summary = "Replace a template")
    @ErrorResponses({400, 401, 403, 404, 409})
    @PutMapping("/{id}")
    TemplateResponse update(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id,
                            @Valid @RequestBody TemplateRequest request) {
        return TemplateResponse.from(templates.update(businessId, id, request.toDraft()));
    }

    @Operation(summary = "Delete a template")
    @ErrorResponses({400, 401, 403, 404})
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal UUID businessId, @PathVariable UUID id) {
        templates.delete(businessId, id);
    }

    @Schema(example = """
            {
              "name": "Order shipped",
              "isDefault": false,
              "contents": {
                "EMAIL": {"subject": "Order {{number}}", "body": "Hello {{name}}, your order was shipped."},
                "TELEGRAM": {"body": "Order {{number}} was shipped."}
              }
            }""")
    record TemplateRequest(
            @NotBlank @Size(max = 100) String name,
            boolean isDefault,
            @NotEmpty Map<Channel, @NotNull @Valid ContentRequest> contents) {

        TemplateService.Draft toDraft() {
            Map<Channel, TemplateContent> domainContents = contents.entrySet().stream().collect(Collectors.toMap(
                    Map.Entry::getKey, entry -> new TemplateContent(entry.getValue().subject(), entry.getValue().body())));
            return new TemplateService.Draft(name, isDefault, domainContents);
        }
    }

    record ContentRequest(@Size(max = 200) String subject, @NotBlank @Size(max = 10_000) String body) {
    }

    record TemplateResponse(UUID id, String name, boolean isDefault, Map<Channel, TemplateContent> contents,
                            Instant createdAt) {

        static TemplateResponse from(Template template) {
            return new TemplateResponse(template.id(), template.name(), template.isDefault(), template.contents(),
                    template.createdAt());
        }
    }
}
