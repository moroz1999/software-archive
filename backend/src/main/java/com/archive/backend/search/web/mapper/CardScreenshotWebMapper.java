package com.archive.backend.search.web.mapper;

import com.archive.backend.search.web.dto.CardScreenshotDto;
import com.archive.backend.software.read.SoftwareScreenshot;

/** The screenshots of the cards, as every mapper of the search answers them. */
public final class CardScreenshotWebMapper {

    private CardScreenshotWebMapper() {}

    public static CardScreenshotDto toScreenshot(SoftwareScreenshot screenshot) {
        return new CardScreenshotDto(screenshot.id(), screenshot.url(), screenshot.format());
    }
}
