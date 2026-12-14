package com.archive.backend.software.web;

import com.archive.backend.software.app.AddManualsHandler;
import com.archive.backend.software.app.DeleteManualHandler;
import com.archive.backend.software.app.GetManualFileHandler;
import com.archive.backend.software.app.GetManualFileQuery;
import com.archive.backend.software.app.ListManualsHandler;
import com.archive.backend.software.app.ReorderManualsHandler;
import com.archive.backend.software.domain.ManualFormat;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.read.ManualFile;
import com.archive.backend.software.web.dto.ManualDto;
import com.archive.backend.software.web.dto.ManualOrderDto;
import com.archive.backend.software.web.mapper.ManualWebMapper;
import com.archive.backend.user.domain.Actor;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The manuals of software, and their files (docs/features/manuals.md). */
@RestController
@RequiredArgsConstructor
public class ManualController {

    private static final String OF_SOFTWARE = "/api/software/{softwareId}/manuals";

    private final ListManualsHandler listHandler;
    private final AddManualsHandler addHandler;
    private final ReorderManualsHandler reorderHandler;
    private final DeleteManualHandler deleteHandler;
    private final GetManualFileHandler fileHandler;
    private final ManualWebMapper webMapper;

    @GetMapping(OF_SOFTWARE)
    public List<ManualDto> list(@PathVariable UUID softwareId) {
        return webMapper.toDtos(listHandler.handle(webMapper.toList(softwareId)));
    }

    @PostMapping(path = OF_SOFTWARE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<ManualDto> add(
            Actor actor, @PathVariable UUID softwareId, @RequestPart("files") List<MultipartFile> files) {
        return webMapper.toAdded(addHandler.handle(webMapper.toAdd(actor, softwareId, files)));
    }

    @PutMapping(OF_SOFTWARE + "/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reorder(Actor actor, @PathVariable UUID softwareId, @RequestBody ManualOrderDto order) {
        reorderHandler.handle(webMapper.toReorder(actor, softwareId, order));
    }

    @DeleteMapping(OF_SOFTWARE + "/{manualId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Actor actor, @PathVariable UUID softwareId, @PathVariable UUID manualId) {
        deleteHandler.handle(webMapper.toDelete(actor, softwareId, manualId));
    }

    /**
     * The file of a manual as it was uploaded, under its original name: a PDF and a text to be opened by the browser,
     * any other to be downloaded.
     */
    @GetMapping("/api/manuals/{id}")
    @ApiResponse(
            responseCode = "200",
            description = "The manual as it was uploaded",
            content = @Content(mediaType = "*/*", schema = @Schema(type = "string", format = "binary")))
    public ResponseEntity<Resource> file(@PathVariable UUID id) {
        ManualFile file = fileHandler.handle(new GetManualFileQuery(new ManualId(id)));
        ManualFormat format = ManualFormat.fromCode(file.format());
        ContentDisposition disposition = (opensInBrowser(format)
                        ? ContentDisposition.inline()
                        : ContentDisposition.attachment())
                .filename(file.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(mediaType(format))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(new FileSystemResource(file.path()));
    }

    private static boolean opensInBrowser(ManualFormat format) {
        return format == ManualFormat.PDF || format == ManualFormat.TXT;
    }

    /** Old texts are in code pages nobody names: the browser is left to guess theirs. */
    private static MediaType mediaType(ManualFormat format) {
        return switch (format) {
            case PDF -> MediaType.APPLICATION_PDF;
            case TXT -> MediaType.TEXT_PLAIN;
            case DOC, DOCX, RTF, DJVU, ZIP, RAR, SEVEN_ZIP -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
