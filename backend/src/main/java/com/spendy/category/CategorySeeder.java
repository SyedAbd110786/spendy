package com.spendy.category;

import com.spendy.user.User;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds the four design categories for a new account (uploaded UI design, Dec 2026). */
@Component
public class CategorySeeder {
    public record Def(String name, String tile, String glyph) {}

    public static final Def[] EXPENSE = {
        new Def("Food", "#E9F3ED", "#176B57"),
        new Def("Transport", "#E9F3ED", "#176B57"),
        new Def("Academics", "#E9F3ED", "#176B57"),
        new Def("Utilities", "#E9F3ED", "#176B57"),
        new Def("Other", "#E9F3ED", "#176B57")
    };

    private final CategoryRepository repo;

    public CategorySeeder(CategoryRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void seedDefaults(User user) {
        for (Def d : EXPENSE) repo.save(of(user, d));
    }

    static Category of(User user, Def d) {
        Category c = new Category();
        c.id = java.util.UUID.randomUUID();
        c.userId = user.id;
        c.name = d.name();
        c.type = "EXPENSE";
        c.tileColour = d.tile();
        c.glyphColour = d.glyph();
        return c;
    }
}
