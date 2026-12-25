package com.spendy.category;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Read-only listing: the design's categories are seeded, not user-managed. */
@Service
public class CategoryService {
    private final CategoryRepository repo;

    public CategoryService(CategoryRepository repo) {
        this.repo = repo;
    }

    public CategoryDTOs.CategoryRes toRes(Category c) {
        return new CategoryDTOs.CategoryRes(c.id, c.name, c.tileColour, c.glyphColour, c.isActive, c.rowVersion);
    }

    @Transactional(readOnly = true)
    public List<CategoryDTOs.CategoryRes> list(UUID userId) {
        return repo.findByUserIdAndDeletedAtIsNullOrderByTypeAscNameAsc(userId).stream()
            .filter(c -> c.isActive)
            .map(this::toRes)
            .toList();
    }
}
