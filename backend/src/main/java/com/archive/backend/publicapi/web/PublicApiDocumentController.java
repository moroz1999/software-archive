package com.archive.backend.publicapi.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springdoc.webmvc.api.MultipleOpenApiWebMvcResource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The OpenAPI document of the public API, for anybody to download and build a client from: the group {@code public} of
 * the documents springdoc makes (OpenApiConfig).
 */
@Hidden
@RestController
@RequestMapping(PublicApi.ROOT)
@RequiredArgsConstructor
@ConditionalOnWebApplication
public class PublicApiDocumentController {

    public static final String GROUP = "public";

    private final MultipleOpenApiWebMvcResource documents;

    @GetMapping(value = "/openapi.json", produces = "application/json")
    public byte[] json(HttpServletRequest request) throws JsonProcessingException {
        return documents.openapiJson(request, "/v3/api-docs/public", GROUP, Locale.ROOT);
    }

    @GetMapping(value = "/openapi.yaml", produces = "application/yaml")
    public byte[] yaml(HttpServletRequest request) throws JsonProcessingException {
        return documents.openapiYaml(request, "/v3/api-docs.yaml/public", GROUP, Locale.ROOT);
    }
}
