package com.spendy.category;

import java.util.List;
import java.util.UUID;

public final class CategoryDTOs {
    private CategoryDTOs() {}

    public record CategoryRes(UUID id, String name, String tileColour, String glyphColour,
                              boolean isActive, long rowVersion) {}

    public record ListRes(List<CategoryRes> categories) {}
}
