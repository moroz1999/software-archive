package com.archive.backend.assistant.web.software;

import com.archive.backend.assistant.web.tool.ChangeKind;
import com.archive.backend.assistant.web.tool.ToolContext;
import com.archive.backend.assistant.web.tool.WriteTool;
import com.archive.backend.assistant.web.tool.Written;
import com.archive.backend.software.app.DeleteManualCommand;
import com.archive.backend.software.app.DeleteManualHandler;
import com.archive.backend.software.app.ListManualsHandler;
import com.archive.backend.software.app.ListManualsQuery;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.ManualNotFoundException;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.read.SoftwareManual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Deletes a manual of software. */
@Component
@RequiredArgsConstructor
public class DeleteManualTool implements WriteTool<DeleteManualArguments> {

    private final ListManualsHandler manuals;
    private final DeleteManualHandler handler;

    @Override
    public String name() {
        return "delete_manual";
    }

    @Override
    public String description() {
        return "Deletes a manual of software, with its file.";
    }

    @Override
    public String schema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "softwareId": {"type": "string", "format": "uuid"},
                    "manualId": {"type": "string", "format": "uuid"}
                  },
                  "required": ["softwareId", "manualId"],
                  "additionalProperties": false
                }
                """;
    }

    @Override
    public Class<DeleteManualArguments> argumentsType() {
        return DeleteManualArguments.class;
    }

    @Override
    public ChangeKind kind() {
        return ChangeKind.DELETE_FILE;
    }

    @Override
    public String entityType() {
        return "software";
    }

    @Override
    public SoftwareManual state(ToolContext context, DeleteManualArguments a) {
        return manuals.handle(new ListManualsQuery(new SoftwareId(a.softwareId()))).stream()
                .filter(manual -> manual.id().equals(a.manualId()))
                .findFirst()
                .orElseThrow(ManualNotFoundException::new);
    }

    @Override
    public Written write(ToolContext context, DeleteManualArguments a) {
        handler.handle(
                new DeleteManualCommand(context.actor(), new SoftwareId(a.softwareId()), new ManualId(a.manualId())));
        return Written.of(a.softwareId());
    }
}
