package com.archive.backend.assistant.web.software;

import com.archive.backend.assistant.web.tool.ToolSchemas;
import com.archive.backend.software.domain.LineageKind;
import com.archive.backend.software.domain.LineageReliability;
import com.archive.backend.software.domain.LineageRework;
import com.archive.backend.software.web.dto.SoftwareLineageDto;
import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Where the work comes from, as create_software and update_software take it: every part left out is unknown. */
public record LineageArguments(
        @Nullable String kind,
        @Nullable String reliability,
        @Nullable List<String> rework,
        @Nullable String source) {

    static final String SCHEMA = """
            {"type": ["object", "null"], "description": "Where the work comes from (given, it replaces the lineage;\
             a part left out is unknown, and {} makes it all unknown). Reliability and rework need a kind.",\
             "properties": {
              "kind": {"type": ["string", "null"], "enum": %s},
              "reliability": {"type": ["string", "null"], "enum": %s,\
             "description": "reliable only when the source itself says the kind for sure; otherwise leave it out."},
              "rework": {"type": ["array", "null"], "items": {"type": "string", "enum": %s},\
             "description": "How the work was changed from the original."},
              "source": {"type": ["string", "null"], "description": "The original in one line, at most 255\
             characters: its title (with its authors and year when known), platform and address, e.g. Elite\
             (Acornsoft, 1984), BBC Micro, https://…"}
             },
             "additionalProperties": false}""".formatted(
            nullable(ToolSchemas.strings(
                    Arrays.stream(LineageKind.values()).map(LineageKind::code).toList())),
            nullable(ToolSchemas.strings(Arrays.stream(LineageReliability.values())
                    .map(LineageReliability::code)
                    .toList())),
            ToolSchemas.strings(Arrays.stream(LineageRework.values())
                    .map(LineageRework::code)
                    .toList()));

    /** The lineage as the software form takes it. */
    SoftwareLineageDto toDto() {
        return new SoftwareLineageDto(kind, reliability, rework == null ? List.of() : rework, source);
    }

    private static String nullable(String values) {
        return values.replace("]", ", null]");
    }
}
