package com.archive.backend.shared.config;

import static java.util.Map.entry;

import com.archive.backend.assistant.domain.chat.MessageKind;
import com.archive.backend.assistant.domain.chat.MessageRole;
import com.archive.backend.assistant.domain.chat.PlanActionStatus;
import com.archive.backend.assistant.domain.chat.PlanStatus;
import com.archive.backend.assistant.domain.chat.RunStatus;
import com.archive.backend.assistant.domain.chat.RunType;
import com.archive.backend.author.domain.PersonReferenceType;
import com.archive.backend.comment.domain.CommentTargetType;
import com.archive.backend.event.domain.EventFormat;
import com.archive.backend.event.domain.EventKind;
import com.archive.backend.event.domain.EventOrder;
import com.archive.backend.event.domain.compo.CompoType;
import com.archive.backend.group.domain.GroupMemberDraft;
import com.archive.backend.hardware.domain.Platform;
import com.archive.backend.importer.domain.ExternalKind;
import com.archive.backend.importer.domain.bkcatalog.BkCatalogSection;
import com.archive.backend.importer.domain.run.AddedPlace;
import com.archive.backend.importer.domain.run.ImportLogEntry;
import com.archive.backend.importer.domain.run.ImportRunState;
import com.archive.backend.importer.domain.run.SkipReason;
import com.archive.backend.importer.domain.run.TakenAuthor;
import com.archive.backend.importer.domain.source.SourceWarning;
import com.archive.backend.journal.domain.EntryType;
import com.archive.backend.journal.domain.JournalAction;
import com.archive.backend.search.domain.CatalogOrder;
import com.archive.backend.search.domain.FoundKind;
import com.archive.backend.shared.domain.Language;
import com.archive.backend.software.domain.EmulatorMachine;
import com.archive.backend.software.domain.Gallery;
import com.archive.backend.software.domain.LineageKind;
import com.archive.backend.software.domain.LineageReliability;
import com.archive.backend.software.domain.LineageRework;
import com.archive.backend.software.domain.ManualFormat;
import com.archive.backend.software.domain.PreservationStatus;
import com.archive.backend.software.domain.ReleaseType;
import com.archive.backend.software.domain.ScreenshotFormat;
import com.archive.backend.software.domain.SoftwareCreditDraft;
import com.archive.backend.software.domain.SoftwareLinkType;
import com.archive.backend.software.domain.SoftwareReferenceType;
import com.archive.backend.software.domain.SoftwareSupplement;
import com.archive.backend.user.domain.Ability;
import com.archive.backend.user.domain.Actor;
import com.archive.backend.user.domain.UserGroup;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.servers.Server;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The two OpenAPI documents, apart: of the site ({@code /v3/api-docs/site}), from which the frontend is typed
 * (docs/backend.md), and of the public API (docs/features/public-api.md).
 */
@Configuration
@ConditionalOnWebApplication
class OpenApiConfig {

    static {
        // Resolved from the request itself (the access token, Accept-Language), not parameters the client sends.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(Actor.class, Language.class);
    }

    /**
     * A parameter the call may leave out may be given as null too: the client leaves it out then. In both documents:
     * springdoc applies a parameter customizer to every group.
     */
    @Bean
    ParameterCustomizer optionalParametersMayBeNull() {
        return (parameter, methodParameter) -> {
            // Null for an argument that is no parameter of the call (Actor, Language).
            if (parameter == null) {
                return null;
            }
            Schema<?> schema = parameter.getSchema();
            if (!Boolean.TRUE.equals(parameter.getRequired()) && schema != null && schema.get$ref() == null) {
                schema.addType("null");
            }
            return parameter;
        };
    }

    /**
     * Every fixed set of values the contract names, as the code of the domain holds it: a field refers to its set by
     * name ({@code @Schema(ref = "ReleaseType")}), and the frontend takes the set from there. Sorted by name, so the
     * document is the same on every run.
     */
    static final SortedMap<String, List<String>> VALUE_SETS = new TreeMap<>(Map.ofEntries(
            entry("EmulatorMachine", codes(EmulatorMachine.values(), EmulatorMachine::code)),
            entry("ReleaseType", codes(ReleaseType.values(), ReleaseType::code)),
            entry("PreservationStatus", codes(PreservationStatus.values(), PreservationStatus::code)),
            entry("LineageKind", codes(LineageKind.values(), LineageKind::code)),
            entry("LineageReliability", codes(LineageReliability.values(), LineageReliability::code)),
            entry("LineageRework", codes(LineageRework.values(), LineageRework::code)),
            entry("SoftwareReferenceType", codes(SoftwareReferenceType.values(), SoftwareReferenceType::code)),
            entry("SoftwareLinkType", codes(SoftwareLinkType.values(), SoftwareLinkType::code)),
            entry("ScreenshotFormat", codes(ScreenshotFormat.values(), ScreenshotFormat::code)),
            entry("ManualFormat", codes(ManualFormat.values(), ManualFormat::code)),
            entry("Gallery", codes(Gallery.values(), Gallery::code)),
            entry("Platform", codes(Platform.values(), Platform::code)),
            entry("CreditRole", SoftwareCreditDraft.ALLOWED_ROLES),
            entry("GroupMemberRole", GroupMemberDraft.ALLOWED_ROLES),
            entry("PersonReferenceType", codes(PersonReferenceType.values(), PersonReferenceType::code)),
            entry("UserGroup", codes(UserGroup.values(), UserGroup::code)),
            entry("Ability", codes(Ability.values(), Ability::code)),
            entry("Language", codes(Language.values(), Language::code)),
            entry("CatalogOrder", codes(CatalogOrder.values(), CatalogOrder::code)),
            entry("CommentTargetType", codes(CommentTargetType.values(), CommentTargetType::code)),
            entry("EventKind", codes(EventKind.values(), EventKind::code)),
            entry("EventFormat", codes(EventFormat.values(), EventFormat::code)),
            entry("EventOrder", codes(EventOrder.values(), EventOrder::code)),
            entry("CompoType", codes(CompoType.values(), CompoType::code)),
            entry("FoundKind", codes(FoundKind.values(), FoundKind::code)),
            entry("ImportRunState", codes(ImportRunState.values(), ImportRunState::code)),
            entry("SoftwareSupplement", codes(SoftwareSupplement.values(), SoftwareSupplement::code)),
            entry("DownloadedFile", codes(ImportLogEntry.DownloadedFile.values(), ImportLogEntry.DownloadedFile::code)),
            entry("SkipReason", codes(SkipReason.values(), SkipReason::code)),
            entry("ImportWarningKind", codes(SourceWarning.Kind.values(), SourceWarning.Kind::code)),
            entry("BkCatalogSection", codes(BkCatalogSection.values(), BkCatalogSection::code)),
            entry(
                    "TakenAuthorKind",
                    TakenAuthor.KINDS.stream().map(ExternalKind::code).toList()),
            entry("PlaceKind", codes(AddedPlace.Kind.values(), AddedPlace.Kind::code)),
            entry("MessageRole", codes(MessageRole.values(), MessageRole::code)),
            entry("MessageKind", codes(MessageKind.values(), MessageKind::code)),
            entry("PlanStatus", codes(PlanStatus.values(), PlanStatus::code)),
            entry("PlanActionStatus", codes(PlanActionStatus.values(), PlanActionStatus::code)),
            entry("RunType", codes(RunType.values(), RunType::code)),
            entry("RunStatus", codes(RunStatus.values(), RunStatus::code)),
            entry("JournalAction", codes(JournalAction.values(), JournalAction::code)),
            entry("JournalEntryType", codes(EntryType.values(), EntryType::code))));

    private static <E> List<String> codes(E[] values, Function<E, String> code) {
        return Arrays.stream(values).map(code).toList();
    }

    /** The document of the site, from which the frontend is typed: every set of values, since the frontend takes them all. */
    @Bean
    GroupedOpenApi siteApi() {
        return GroupedOpenApi.builder()
                .group(SITE_GROUP)
                .pathsToMatch("/api/**")
                .pathsToExclude(PUBLIC_PATHS)
                .addOpenApiCustomizer(openApi -> addValueSets(openApi, VALUE_SETS.keySet()))
                .build();
    }

    /**
     * The document of the public API (docs/features/public-api.md), served for download by the public API itself, with
     * the sets of values its DTOs refer to, and addresses from the root of the site that serves it.
     */
    @Bean
    GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group(PUBLIC_GROUP)
                .pathsToMatch(PUBLIC_PATHS)
                .addOpenApiCustomizer(openApi -> {
                    openApi.info(
                                    new Info()
                                            .title("Software archive: public API")
                                            .version("1")
                                            .description(
                                                    "Read-only access to everything the archive keeps about software, its releases, people, groups, labels, categories and events. No signing in. Lists are pages in the order of ids, at most 100 entries each. Addresses of pictures and files are from the root of the site."))
                            .servers(List.of(new Server().url("/")));
                    addValueSets(openApi, PUBLIC_VALUE_SETS);
                })
                .build();
    }

    static final String SITE_GROUP = "site";
    static final String PUBLIC_GROUP = "public";
    static final String PUBLIC_PATHS = "/api/public/**";

    /** The sets of values the DTOs of the public API refer to. */
    static final List<String> PUBLIC_VALUE_SETS = List.of(
            "CompoType",
            "CreditRole",
            "EventFormat",
            "EventKind",
            "Gallery",
            "GroupMemberRole",
            "LineageKind",
            "LineageReliability",
            "LineageRework",
            "ManualFormat",
            "Platform",
            "PreservationStatus",
            "ReleaseType",
            "ScreenshotFormat",
            "SoftwareLinkType");

    private static void addValueSets(OpenAPI openApi, Collection<String> names) {
        names.forEach(name ->
                openApi.getComponents().addSchemas(name, valueSet(Objects.requireNonNull(VALUE_SETS.get(name), name))));
    }

    private static JsonSchema valueSet(List<String> values) {
        JsonSchema set = new JsonSchema();
        set.setTypes(Set.of("string"));
        set.setEnum(new ArrayList<Object>(values));
        return set;
    }

    @Bean
    ModelConverter contractModelConverter(ObjectMapperProvider mappers) {
        return new ContractModelConverter(mappers.jsonMapper());
    }
}
