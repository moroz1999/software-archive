package com.archive.backend.shared.config;

import com.archive.backend.author.domain.PersonReferenceCatalog;
import com.archive.backend.category.domain.CategoryCatalog;
import com.archive.backend.category.domain.CategoryHierarchy;
import com.archive.backend.category.domain.CategoryParents;
import com.archive.backend.category.domain.CategorySets;
import com.archive.backend.event.domain.compo.ArchivedEvents;
import com.archive.backend.event.domain.compo.ArchivedWorks;
import com.archive.backend.event.domain.compo.EnteredWorks;
import com.archive.backend.event.domain.compo.KnownEvents;
import com.archive.backend.geo.domain.GeoCatalog;
import com.archive.backend.geo.domain.KnownCountries;
import com.archive.backend.geo.domain.Places;
import com.archive.backend.group.domain.GroupMemberSets;
import com.archive.backend.group.domain.GroupTypeCatalog;
import com.archive.backend.group.domain.GroupTypes;
import com.archive.backend.hardware.domain.HardwareCatalog;
import com.archive.backend.hardware.domain.HardwarePlacements;
import com.archive.backend.hardware.domain.HardwareSets;
import com.archive.backend.software.domain.SoftwareCompilationCatalog;
import com.archive.backend.software.domain.SoftwareCompilationSets;
import com.archive.backend.software.domain.SoftwareCreditSets;
import com.archive.backend.software.domain.SoftwareReferenceCatalog;
import com.archive.backend.user.domain.AccountConfirmation;
import com.archive.backend.user.domain.PasswordHasher;
import com.archive.backend.user.domain.Registrations;
import com.archive.backend.user.domain.UserEditing;
import com.archive.backend.user.domain.UserRepository;
import com.archive.backend.user.domain.session.AccessTokens;
import com.archive.backend.user.domain.session.SessionRepository;
import com.archive.backend.user.domain.session.Sessions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Domain services are plain Java (docs/backend.md); Spring gets them here.
 */
@Configuration
public class DomainServicesConfig {

    @Bean
    public CategoryParents categoryParents(CategoryHierarchy hierarchy) {
        return new CategoryParents(hierarchy);
    }

    @Bean
    public CategorySets categorySets(CategoryCatalog catalog) {
        return new CategorySets(catalog);
    }

    @Bean
    public GroupTypes groupTypes(GroupTypeCatalog catalog) {
        return new GroupTypes(catalog);
    }

    @Bean
    public GroupMemberSets groupMemberSets(PersonReferenceCatalog catalog) {
        return new GroupMemberSets(catalog);
    }

    @Bean
    public HardwareSets hardwareSets(HardwareCatalog catalog) {
        return new HardwareSets(catalog);
    }

    @Bean
    public HardwarePlacements hardwarePlacements(HardwareCatalog catalog) {
        return new HardwarePlacements(catalog);
    }

    @Bean
    public KnownCountries knownCountries(GeoCatalog catalog) {
        return new KnownCountries(catalog);
    }

    @Bean
    public EnteredWorks enteredWorks(ArchivedWorks works) {
        return new EnteredWorks(works);
    }

    @Bean
    public KnownEvents knownEvents(ArchivedEvents events) {
        return new KnownEvents(events);
    }

    @Bean
    public Places places(GeoCatalog catalog) {
        return new Places(catalog);
    }

    @Bean
    public SoftwareCreditSets softwareCreditSets(SoftwareReferenceCatalog catalog) {
        return new SoftwareCreditSets(catalog);
    }

    @Bean
    public SoftwareCompilationSets softwareCompilationSets(SoftwareCompilationCatalog catalog) {
        return new SoftwareCompilationSets(catalog);
    }

    @Bean
    public Registrations registrations(UserRepository users, PasswordHasher hasher) {
        return new Registrations(users, hasher);
    }

    @Bean
    public AccountConfirmation accountConfirmation(UserRepository users) {
        return new AccountConfirmation(users);
    }

    @Bean
    public UserEditing userEditing(UserRepository users) {
        return new UserEditing(users);
    }

    @Bean
    public Sessions sessions(SessionRepository sessions, UserRepository users, AccessTokens accessTokens) {
        return new Sessions(sessions, users, accessTokens);
    }
}
