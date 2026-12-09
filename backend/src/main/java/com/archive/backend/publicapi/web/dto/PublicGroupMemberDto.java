package com.archive.backend.publicapi.web.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** A member of a group: a person, or a label with the person it belongs to once known. */
@Schema(name = "GroupMember")
public record PublicGroupMemberDto(
        @Nullable PublicReferenceDto person,
        @Nullable PublicReferenceDto label,

        @ArraySchema(schema = @Schema(ref = "GroupMemberRole"))
        List<String> roles) {}
