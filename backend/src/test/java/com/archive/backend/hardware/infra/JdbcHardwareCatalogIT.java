package com.archive.backend.hardware.infra;

import static org.assertj.core.api.Assertions.assertThat;

import com.archive.backend.IntegrationTest;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.Platform;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

/** Runs against the reference book of the migrations. */
@IntegrationTest
@Transactional
class JdbcHardwareCatalogIT {

    private static final Platform VECTOR = Platform.VECTOR;

    @Autowired
    private JdbcHardwareCatalog catalog;

    @Test
    void knowsHardwareOfThePlatformIncludingItemsOfSeveralPlatforms() {
        assertThat(catalog.allOnPlatform(
                        Set.of(new HardwareCode("vector06c"), new HardwareCode("ay8910"), new HardwareCode("tape")),
                        VECTOR))
                .isTrue();
    }

    @Test
    void refusesHardwareOfAnotherPlatform() {
        assertThat(catalog.allOnPlatform(Set.of(new HardwareCode("tape")), Platform.BK))
                .isFalse();
    }

    @Test
    void refusesHardwareOutsideTheReferenceBook() {
        assertThat(catalog.allOnPlatform(Set.of(new HardwareCode("gus")), VECTOR))
                .isFalse();
    }

    @Test
    void acceptsNoHardware() {
        assertThat(catalog.allOnPlatform(Set.of(), VECTOR)).isTrue();
    }
}
