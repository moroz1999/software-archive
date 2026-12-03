package com.archive.backend.software.app;

import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.PlatformCode;
import com.archive.backend.software.domain.EmulatorMachine;
import com.archive.backend.software.domain.ReleaseFileName;
import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.read.ReleaseLaunch;
import com.archive.backend.software.read.SoftwareDetails;
import com.archive.backend.software.read.SoftwareReadRepository;
import com.archive.backend.software.read.SoftwareRelease;
import com.archive.backend.software.read.SoftwareReleaseFiles;
import com.archive.backend.software.read.StoredReleaseFile;
import com.archive.backend.user.domain.AddedBy;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The releases of software, each with the hardware it shows (docs/domain/hardware.md) and how it is started in the
 * emulator.
 */
@Service
@RequiredArgsConstructor
public class ListSoftwareReleasesHandler {

    private final SoftwareReadRepository reads;
    private final SoftwareReleaseFiles releaseFiles;

    @Transactional(readOnly = true)
    public List<SoftwareRelease> handle(ListSoftwareReleasesQuery q) {
        SoftwareDetails software =
                reads.findById(q.id().value(), q.language().code()).orElseThrow(SoftwareNotFoundException::new);
        AddedBy softwareAddedBy = AddedBy.of(software.addedBy());
        PlatformCode platform = new PlatformCode(software.platform().code());
        Map<UUID, List<StoredReleaseFile>> files = releaseFiles.findOfSoftware(software.id());
        return reads.findReleases(software.id(), q.language().code()).stream()
                .map(release -> release.over(software.hardware())
                        .withCanChange(AddedBy.of(release.addedBy()).mayBeChangedBy(q.actor(), softwareAddedBy)))
                .map(release ->
                        release.withLaunch(launchOf(platform, release, files.getOrDefault(release.id(), List.of()))))
                .toList();
    }

    private static @Nullable ReleaseLaunch launchOf(
            PlatformCode platform, SoftwareRelease release, List<StoredReleaseFile> files) {
        Set<HardwareCode> hardware = release.hardware().stream()
                .map(item -> new HardwareCode(item.code()))
                .collect(Collectors.toSet());
        EmulatorMachine machine = EmulatorMachine.of(platform, hardware).orElse(null);
        if (machine == null) {
            return null;
        }
        List<ReleaseLaunch.LaunchFile> launching = files.stream()
                .filter(file -> orderOf(machine, file).isPresent())
                .sorted(Comparator.comparingInt(file -> orderOf(machine, file).orElseThrow()))
                .map(file -> new ReleaseLaunch.LaunchFile(file.id(), file.name(), companionsOf(machine, file, files)))
                .toList();
        return launching.isEmpty() ? null : new ReleaseLaunch(machine.code(), launching);
    }

    private static List<ReleaseLaunch.Companion> companionsOf(
            EmulatorMachine machine, StoredReleaseFile started, List<StoredReleaseFile> files) {
        return files.stream()
                .filter(file -> !file.id().equals(started.id()) && Objects.equals(file.parent(), started.parent()))
                .filter(file -> machine.mayLoad(new ReleaseFileName(started.name()), new ReleaseFileName(file.name())))
                .map(file -> new ReleaseLaunch.Companion(file.id(), file.name()))
                .toList();
    }

    private static OptionalInt orderOf(EmulatorMachine machine, StoredReleaseFile file) {
        return machine.launchOrder(new ReleaseFileName(file.name()));
    }
}
