package com.archive.backend.publicapi.web.mapper;

import com.archive.backend.publicapi.read.CategoryEntry;
import com.archive.backend.publicapi.read.CategoryNode;
import com.archive.backend.publicapi.read.Credit;
import com.archive.backend.publicapi.read.EventEntry;
import com.archive.backend.publicapi.read.EventItem;
import com.archive.backend.publicapi.read.GroupEntry;
import com.archive.backend.publicapi.read.LabelEntry;
import com.archive.backend.publicapi.read.ListedAuthor;
import com.archive.backend.publicapi.read.Manual;
import com.archive.backend.publicapi.read.NamedCode;
import com.archive.backend.publicapi.read.PersonEntry;
import com.archive.backend.publicapi.read.Picture;
import com.archive.backend.publicapi.read.ReleaseEntry;
import com.archive.backend.publicapi.read.ReleaseItem;
import com.archive.backend.publicapi.read.SoftwareEntry;
import com.archive.backend.publicapi.read.SoftwareItem;
import com.archive.backend.publicapi.read.SoftwareReference;
import com.archive.backend.publicapi.web.dto.PublicArchiveDto;
import com.archive.backend.publicapi.web.dto.PublicAuthorItemDto;
import com.archive.backend.publicapi.web.dto.PublicCategoryDto;
import com.archive.backend.publicapi.web.dto.PublicCategoryNodeDto;
import com.archive.backend.publicapi.web.dto.PublicCreditDto;
import com.archive.backend.publicapi.web.dto.PublicEventDto;
import com.archive.backend.publicapi.web.dto.PublicEventItemDto;
import com.archive.backend.publicapi.web.dto.PublicGroupDto;
import com.archive.backend.publicapi.web.dto.PublicLabelDto;
import com.archive.backend.publicapi.web.dto.PublicManualDto;
import com.archive.backend.publicapi.web.dto.PublicNamedCodeDto;
import com.archive.backend.publicapi.web.dto.PublicPersonDto;
import com.archive.backend.publicapi.web.dto.PublicPictureDto;
import com.archive.backend.publicapi.web.dto.PublicReleaseDto;
import com.archive.backend.publicapi.web.dto.PublicReleaseFileDto;
import com.archive.backend.publicapi.web.dto.PublicReleaseItemDto;
import com.archive.backend.publicapi.web.dto.PublicSoftwareDto;
import com.archive.backend.publicapi.web.dto.PublicSoftwareItemDto;
import com.archive.backend.publicapi.web.dto.PublicSoftwareReferenceDto;
import com.archive.backend.software.read.SoftwareScreenshot;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;

/**
 * The read models of the public API as its contract; the addresses of pictures and files are those the site serves
 * them at (docs/features/public-api.md).
 */
@Mapper(componentModel = "spring")
public interface PublicWebMapper {

    PublicSoftwareItemDto toSoftwareItem(SoftwareItem item);

    PublicSoftwareDto toSoftware(SoftwareEntry software);

    PublicReleaseItemDto toReleaseItem(ReleaseItem item);

    PublicAuthorItemDto toAuthorItem(ListedAuthor author);

    PublicPersonDto toPerson(PersonEntry person);

    PublicGroupDto toGroup(GroupEntry group);

    PublicLabelDto toLabel(LabelEntry label);

    List<PublicCategoryNodeDto> toCategoryTree(List<CategoryNode> tree);

    PublicCategoryDto toCategory(CategoryEntry category);

    PublicEventItemDto toEventItem(EventItem event);

    PublicEventDto toEvent(EventEntry event);

    List<PublicNamedCodeDto> toNamedCodes(List<NamedCode> codes);

    List<PublicCreditDto> toCredits(List<Credit> credits);

    PublicSoftwareReferenceDto toSoftwareReference(SoftwareReference software);

    default PublicPictureDto toPicture(Picture picture) {
        return new PublicPictureDto(
                picture.id(),
                picture.gallery(),
                picture.format(),
                picture.fileName(),
                picture.size(),
                new SoftwareScreenshot(picture.id(), picture.format()).url(),
                "/api/screenshots/" + picture.id());
    }

    default PublicManualDto toManual(Manual manual) {
        return new PublicManualDto(
                manual.id(), manual.format(), manual.fileName(), manual.size(), "/api/manuals/" + manual.id());
    }

    default PublicReleaseDto toRelease(ReleaseEntry release) {
        String address = "/api/software/" + release.software().id() + "/releases/" + release.id();
        ReleaseEntry.Archive archive = release.archive();
        ReleaseEntry.ReleaseFile files = release.files();
        return new PublicReleaseDto(
                release.id(),
                toSoftwareReference(release.software()),
                release.title(),
                release.version(),
                release.type(),
                release.releaseDate(),
                release.description(),
                toNamedCodes(release.hardware()),
                toCredits(release.credits()),
                release.pictures().stream().map(this::toPicture).toList(),
                archive == null ? null : new PublicArchiveDto(archive.fileName(), archive.size(), address + "/archive"),
                files == null ? null : toFile(files, address),
                release.addedAt(),
                release.modifiedAt());
    }

    private static PublicReleaseFileDto toFile(ReleaseEntry.ReleaseFile file, String release) {
        @Nullable String content = file.directory() ? null : release + "/files/" + file.id() + "/content";
        return new PublicReleaseFileDto(
                file.id(),
                file.name(),
                file.directory(),
                file.executable(),
                file.unreadable(),
                file.md5(),
                content,
                file.children().stream().map(child -> toFile(child, release)).toList());
    }
}
