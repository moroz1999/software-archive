package com.archive.backend.search.web.dto;

import java.util.List;

public record SoftwareCatalogFacetsDto(
        List<FacetValueDto<Integer>> years,
        List<FacetValueDto<String>> countries,
        List<FacetValueDto<String>> cities,
        List<FacetValueDto<String>> platforms,
        List<HardwareFacetValueDto> hardware,
        List<FacetValueDto<String>> categories) {}
