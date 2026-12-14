package com.archive.backend.software.app;

import com.archive.backend.software.domain.SoftwareNotFoundException;
import com.archive.backend.software.read.SoftwareManual;
import com.archive.backend.software.read.SoftwareReadRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListManualsHandler {

    private final SoftwareReadRepository reads;

    @Transactional(readOnly = true)
    public List<SoftwareManual> handle(ListManualsQuery q) {
        UUID softwareId = q.softwareId().value();
        if (!reads.exists(softwareId)) {
            throw new SoftwareNotFoundException();
        }
        return reads.findManuals(softwareId);
    }
}
