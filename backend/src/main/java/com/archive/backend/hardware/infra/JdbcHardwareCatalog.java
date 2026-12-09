package com.archive.backend.hardware.infra;

import com.archive.backend.hardware.domain.HardwareCatalog;
import com.archive.backend.hardware.domain.HardwareCode;
import com.archive.backend.hardware.domain.HardwareGroupCode;
import com.archive.backend.hardware.domain.Platform;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class JdbcHardwareCatalog implements HardwareCatalog {

    private final JdbcClient jdbc;

    @Override
    public boolean groupExists(HardwareGroupCode group) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM hardware_group WHERE code = :code)")
                .param("code", group.value())
                .query(Boolean.class)
                .single();
    }

    @Override
    public boolean allOnPlatform(Set<HardwareCode> codes, Platform platform) {
        if (codes.isEmpty()) {
            return true;
        }
        List<String> values = codes.stream().map(HardwareCode::value).toList();
        int known = jdbc.sql("""
                        SELECT count(*) FROM hardware_platform
                        WHERE platform_code = :platform AND hardware_code IN (:codes)
                        """)
                .param("platform", platform.code())
                .param("codes", values)
                .query(Integer.class)
                .single();
        return known == values.size();
    }
}
