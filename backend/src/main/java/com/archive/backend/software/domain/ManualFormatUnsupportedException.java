package com.archive.backend.software.domain;

import com.archive.backend.shared.domain.error.RuleViolationException;

public class ManualFormatUnsupportedException extends RuleViolationException {

    private static final long serialVersionUID = 1L;

    public ManualFormatUnsupportedException() {
        super(
                "manual.format-unsupported",
                "A manual must be a TXT, PDF, DOC, DOCX, RTF, DjVu, ZIP, RAR or 7z file.",
                "files");
    }
}
