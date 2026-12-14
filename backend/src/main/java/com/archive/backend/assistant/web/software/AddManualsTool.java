package com.archive.backend.assistant.web.software;

import com.archive.backend.assistant.web.remote.FetchUrlTool;
import com.archive.backend.assistant.web.tool.ChangeKind;
import com.archive.backend.assistant.web.tool.Changes;
import com.archive.backend.assistant.web.tool.ToolContext;
import com.archive.backend.assistant.web.tool.WriteTool;
import com.archive.backend.assistant.web.tool.Written;
import com.archive.backend.remote.app.DownloadFileHandler;
import com.archive.backend.remote.app.DownloadFileQuery;
import com.archive.backend.remote.domain.RemoteByteLimit;
import com.archive.backend.remote.domain.RemoteUrl;
import com.archive.backend.remote.read.DownloadedFile;
import com.archive.backend.shared.domain.file.FileSignature;
import com.archive.backend.software.app.AddManualsCommand;
import com.archive.backend.software.app.AddManualsHandler;
import com.archive.backend.software.app.ListManualsHandler;
import com.archive.backend.software.app.ListManualsQuery;
import com.archive.backend.software.domain.ManualFileName;
import com.archive.backend.software.domain.ManualUpload;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.read.SoftwareManual;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Adds manuals to software from files of another site, as the upload of manuals does. */
@Component
@RequiredArgsConstructor
public class AddManualsTool implements WriteTool<AddManualsArguments> {

    private final ListManualsHandler manuals;
    private final DownloadFileHandler downloads;
    private final AddManualsHandler handler;

    @Override
    public String name() {
        return "add_manuals";
    }

    @Override
    public String description() {
        return "Adds manuals and instructions to software as files of their own, from files of another site, after the"
                + " manuals it has: all of them or none. A manual is a TXT, PDF, DOC, DOCX, RTF, DjVu, ZIP, RAR or 7z file"
                + " of at most 100 MB, told by its content; a ZIP is a DOCX when its name ends with .docx, and a file of"
                + " no known kind is a text only when its name ends with .txt. The plan shows the manuals there are.";
    }

    @Override
    public String schema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "softwareId": {"type": "string", "format": "uuid"},
                    "files": {
                      "type": "array", "minItems": 1, "maxItems": 20,
                      "description": "The files to add, in the order they are to follow the manuals the software has.",
                      "items": {
                        "type": "object",
                        "properties": {
                          "url": %s,
                          "fileName": {"type": ["string", "null"], "description": "The name the archive keeps and shows the file under, with its extension (\\"Elite — руководство.pdf\\"); none: the name the site gives it."}
                        },
                        "required": ["url"],
                        "additionalProperties": false
                      }
                    }
                  },
                  "required": ["softwareId", "files"],
                  "additionalProperties": false
                }
                """.formatted(FetchUrlTool.URL);
    }

    @Override
    public Class<AddManualsArguments> argumentsType() {
        return AddManualsArguments.class;
    }

    @Override
    public ChangeKind kind() {
        return ChangeKind.FILES;
    }

    @Override
    public String entityType() {
        return "software";
    }

    @Override
    public List<SoftwareManual> state(ToolContext context, AddManualsArguments a) {
        return manuals.handle(new ListManualsQuery(new SoftwareId(a.softwareId())));
    }

    @Override
    public Written write(ToolContext context, AddManualsArguments a) {
        List<DownloadedFile> downloaded = new ArrayList<>();
        try {
            List<ManualUpload> uploads = new ArrayList<>();
            for (AddManualsArguments.File file : a.files()) {
                DownloadedFile download = downloads.handle(
                        new DownloadFileQuery(new RemoteUrl(file.url()), new RemoteByteLimit(ManualUpload.MAX_BYTES)));
                downloaded.add(download);
                uploads.add(upload(download, file.fileName()));
            }
            handler.handle(new AddManualsCommand(context.actor(), new SoftwareId(a.softwareId()), uploads));
        } finally {
            downloaded.forEach(DownloadedFile::close);
        }
        return Written.of(a.softwareId());
    }

    /** The download judged by its first bytes, its name and its size, streamed from where it lies to where it is kept. */
    private static ManualUpload upload(DownloadedFile file, @Nullable String fileName) {
        String given = Changes.text(fileName);
        try (InputStream in = Files.newInputStream(file.path())) {
            return ManualUpload.of(
                    in.readNBytes(FileSignature.HEAD_BYTES),
                    file.size(),
                    new ManualFileName(given == null ? file.fileName() : given),
                    () -> Files.newInputStream(file.path()));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the download " + file.fileName(), e);
        }
    }
}
