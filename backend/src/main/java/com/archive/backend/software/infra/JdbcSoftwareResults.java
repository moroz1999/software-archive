package com.archive.backend.software.infra;

import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.software.domain.SoftwareResults;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Whether a work has entries in the results of compos (docs/domain/events.md). */
@Repository
@RequiredArgsConstructor
public class JdbcSoftwareResults implements SoftwareResults {

    private final JdbcClient jdbc;

    @Override
    public boolean recordedFor(SoftwareId software) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM compo_entry WHERE software_id = :id)")
                .param("id", software.value())
                .query(Boolean.class)
                .single();
    }
}
