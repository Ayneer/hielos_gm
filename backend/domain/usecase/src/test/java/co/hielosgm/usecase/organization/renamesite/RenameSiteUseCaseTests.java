package co.hielosgm.usecase.organization.renamesite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.hielosgm.model.audit.entity.AuditEntry;
import co.hielosgm.model.organization.entity.Site;
import co.hielosgm.model.organization.enums.SiteStatus;
import co.hielosgm.model.organization.exception.SiteNameInvalidException;
import co.hielosgm.model.organization.exception.SiteNameTakenException;
import co.hielosgm.model.organization.exception.SiteNotFoundException;
import co.hielosgm.model.organization.value.SiteNameValue;
import co.hielosgm.model.shared.exception.AccessDeniedException;
import co.hielosgm.model.shared.value.RequesterValue;
import co.hielosgm.usecase.audit.recordaudit.RecordAuditUseCase;
import co.hielosgm.usecase.organization.InMemorySites;
import co.hielosgm.usecase.organization.RequesterFixtures;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/**
 * FR-ORG-003: only the administrator edits a site of the organization, with a valid name, in the version
 * that was read, and the change is audited. Tested with doubles of the gateways, without database.
 */
class RenameSiteUseCaseTests {

    private static final Instant NOW = Instant.parse("2026-12-18T21:00:00Z");
    private static final UUID USER = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID ORGANIZATION = UUID.fromString("00000000-0000-0000-0000-0000000000c1");
    private static final RequesterValue ADMINISTRATOR = RequesterFixtures.administrator(USER, ORGANIZATION);

    private final InMemorySites sites = new InMemorySites();
    private final List<AuditEntry> events = new ArrayList<>();
    private final RenameSiteUseCase useCase = new RenameSiteUseCase(sites,
            new RecordAuditUseCase(entry -> Mono.fromRunnable(() -> events.add(entry)),
                    Clock.fixed(NOW, ZoneOffset.UTC)));

    @Test
    @DisplayName("FR-ORG-003: the administrator renames a site, its version grows and the change is audited")
    void administratorRenamesSite() {
        Site site = sites.add(ORGANIZATION, "Sede principal", 3);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), " Sede centro ", 3)))
                .expectNext(new Site(site.id(), ORGANIZATION, new SiteNameValue("Sede centro"), SiteStatus.ACTIVE, 4))
                .verifyComplete();

        assertThat(events).singleElement().isEqualTo(new AuditEntry("site", site.id().toString(),
                "organization.rename-site", Map.of("name", "Sede principal"), Map.of("name", "Sede centro"), USER,
                NOW, null));
    }

    @Test
    @DisplayName("FR-ORG-003: any other role is denied before the site and the name are checked")
    void otherRoleIsDenied() {
        Site site = sites.add(ORGANIZATION, "Sede principal", 0);
        RequesterValue seller = RequesterFixtures.seller(USER, ORGANIZATION);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(seller, site.id(), "Sede centro", 0)))
                .verifyError(AccessDeniedException.class);
        StepVerifier.create(useCase.execute(new RenameSiteCommand(seller, UUID.randomUUID(), "", 0)))
                .verifyError(AccessDeniedException.class);

        assertThat(sites.saved).containsExactly(site);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: a site that does not exist or is of another organization is not found")
    void siteOutsideOrganizationIsNotFound() {
        Site foreign = sites.add(UUID.fromString("00000000-0000-0000-0000-0000000000c2"), "Sede ajena", 0);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, foreign.id(), "Mía", 0)))
                .verifyError(SiteNotFoundException.class);
        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR,
                UUID.fromString("00000000-0000-0000-0000-0000000000ff"), "Mía", 0)))
                .verifyError(SiteNotFoundException.class);

        assertThat(sites.saved).containsExactly(foreign);
    }

    @Test
    @DisplayName("FR-ORG-003: an empty name or one that another site has saves nothing")
    void invalidOrTakenNameSavesNothing() {
        Site site = sites.add(ORGANIZATION, "Sede principal", 0);
        Site other = sites.add(ORGANIZATION, "Sede Norte", 0);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), "  ", 0)))
                .verifyError(SiteNameInvalidException.class);
        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), "SEDE NORTE", 0)))
                .verifyError(SiteNameTakenException.class);

        assertThat(sites.saved).containsExactly(site, other);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: only capital letters of its own name may change")
    void ownNameWithOtherCapitalLetters() {
        Site site = sites.add(ORGANIZATION, "sede principal", 0);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), "Sede Principal", 0)))
                .expectNextMatches(saved -> saved.name().value().equals("Sede Principal") && saved.version() == 1)
                .verifyComplete();
    }

    @Test
    @DisplayName("FR-ORG-003: the same name changes nothing and records nothing")
    void sameNameChangesNothing() {
        Site site = sites.add(ORGANIZATION, "Sede principal", 2);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), "Sede principal ", 2)))
                .expectNext(site)
                .verifyComplete();

        assertThat(sites.saved).containsExactly(site);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: the version that was read reaches the repository, which rejects an old one")
    void oldVersionIsRejected() {
        Site site = sites.add(ORGANIZATION, "Sede principal", 4);

        StepVerifier.create(useCase.execute(new RenameSiteCommand(ADMINISTRATOR, site.id(), "Sede centro", 3)))
                .verifyError(IllegalStateException.class);

        assertThat(sites.saved).containsExactly(site);
        assertThat(events).isEmpty();
    }

    @Test
    @DisplayName("FR-ORG-003: the command needs its requester and its site")
    void commandNeedsRequesterAndSite() {
        assertThatThrownBy(() -> new RenameSiteCommand(null, UUID.randomUUID(), "Sede", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RenameSiteCommand(ADMINISTRATOR, null, "Sede", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
