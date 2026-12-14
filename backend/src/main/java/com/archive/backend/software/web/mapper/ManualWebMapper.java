package com.archive.backend.software.web.mapper;

import com.archive.backend.shared.domain.file.FileSignature;
import com.archive.backend.software.app.AddManualsCommand;
import com.archive.backend.software.app.DeleteManualCommand;
import com.archive.backend.software.app.ListManualsQuery;
import com.archive.backend.software.app.ReorderManualsCommand;
import com.archive.backend.software.domain.Manual;
import com.archive.backend.software.domain.ManualFileName;
import com.archive.backend.software.domain.ManualId;
import com.archive.backend.software.domain.ManualUpload;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.read.SoftwareManual;
import com.archive.backend.software.web.dto.ManualDto;
import com.archive.backend.software.web.dto.ManualOrderDto;
import com.archive.backend.user.domain.Actor;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/** Manuals between the requests and answers of the API and the use cases. */
@Component
public class ManualWebMapper {

    /** Where a manual is downloaded, or opened. */
    public static String url(UUID manualId) {
        return "/api/manuals/" + manualId;
    }

    public static ManualDto toDto(SoftwareManual manual) {
        return new ManualDto(manual.id(), manual.fileName(), manual.format(), manual.size(), url(manual.id()));
    }

    public List<ManualDto> toDtos(List<SoftwareManual> manuals) {
        return manuals.stream().map(ManualWebMapper::toDto).toList();
    }

    public List<ManualDto> toAdded(List<Manual> added) {
        return added.stream()
                .map(manual -> toDto(new SoftwareManual(
                        manual.id().value(),
                        manual.name().value(),
                        manual.format().code(),
                        manual.size())))
                .toList();
    }

    public ListManualsQuery toList(UUID softwareId) {
        return new ListManualsQuery(new SoftwareId(softwareId));
    }

    /** Every file is checked before any is added: an upload is taken whole or not at all. */
    public AddManualsCommand toAdd(Actor actor, UUID softwareId, List<MultipartFile> files) {
        return new AddManualsCommand(
                actor,
                new SoftwareId(softwareId),
                files.stream().map(ManualWebMapper::upload).toList());
    }

    public ReorderManualsCommand toReorder(Actor actor, UUID softwareId, ManualOrderDto order) {
        return new ReorderManualsCommand(
                actor,
                new SoftwareId(softwareId),
                order.order().stream().map(ManualId::new).toList());
    }

    public DeleteManualCommand toDelete(Actor actor, UUID softwareId, UUID manualId) {
        return new DeleteManualCommand(actor, new SoftwareId(softwareId), new ManualId(manualId));
    }

    /**
     * The upload judged by its first bytes, its name and its size; its content is streamed from the part the server
     * keeps, never read into memory whole.
     */
    private static ManualUpload upload(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return ManualUpload.of(
                    in.readNBytes(FileSignature.HEAD_BYTES),
                    file.getSize(),
                    new ManualFileName(Objects.requireNonNullElse(file.getOriginalFilename(), "")),
                    file::getInputStream);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file " + file.getOriginalFilename(), e);
        }
    }
}
