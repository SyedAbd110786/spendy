package com.spendy.seed;

import com.spendy.category.Category;
import com.spendy.category.CategoryRepository;
import com.spendy.category.CategorySeeder;
import com.spendy.group.Group;
import com.spendy.group.GroupExpense;
import com.spendy.group.GroupExpenseRepository;
import com.spendy.group.GroupMember;
import com.spendy.group.GroupMemberRepository;
import com.spendy.group.GroupRepository;
import com.spendy.transaction.Transaction;
import com.spendy.transaction.TransactionRepository;
import com.spendy.user.User;
import com.spendy.user.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dev-only seeding of the redesigned demo dataset: Hamza Tariq and his
 * classmates, December personal expenses per the uploaded design, a year of
 * monthly history for the dashboard chart, and the three sample groups.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
public class DevSeed implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final CategorySeeder categorySeeder;
    private final CategoryRepository categories;
    private final TransactionRepository transactions;
    private final GroupRepository groups;
    private final GroupMemberRepository groupMembers;
    private final GroupExpenseRepository groupExpenses;

    public DevSeed(UserRepository users, PasswordEncoder encoder, CategorySeeder categorySeeder,
                   CategoryRepository categories, TransactionRepository transactions,
                   GroupRepository groups, GroupMemberRepository groupMembers,
                   GroupExpenseRepository groupExpenses) {
        this.users = users;
        this.encoder = encoder;
        this.categorySeeder = categorySeeder;
        this.categories = categories;
        this.transactions = transactions;
        this.groups = groups;
        this.groupMembers = groupMembers;
        this.groupExpenses = groupExpenses;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;

        User hamza = person("Hamza Tariq", "hamza.tariq@nu.edu.pk", "FAST-NUCES Islamabad");
        User ali = person("Ali Shah", "ali.shah@nu.edu.pk", "FAST-NUCES Islamabad");
        User zainab = person("Zainab Khan", "zainab.k@nu.edu.pk", null);
        User moiz = person("Moiz Ahmed", "moiz.ahmed@nu.edu.pk", null);
        User saad = person("Saad Rehman", "saad.rehman@nu.edu.pk", null);
        User usman = person("Usman Malik", "usman.malik@nu.edu.pk", null);
        User bilal = person("Bilal Ahmed", "bilal.ahmed@nu.edu.pk", null);
        User fatima = person("Fatima Noor", "fatima.noor@nu.edu.pk", null);

        Map<String, UUID> cat = categoryIds(hamza);
        LocalDate today = LocalDate.now();

        // December personal expenses from the design screens.
        expense(hamza, cat.get("Food"), 45000, "Campus Cafeteria Lunch", "JazzCash", today.minusDays(1));
        expense(hamza, cat.get("Transport"), 68000, "Careem Ride to Campus", "Easypaisa", today.minusDays(2));
        expense(hamza, cat.get("Academics"), 120000, "Course Pack & Printing", "Cash", today.minusDays(3));
        expense(hamza, cat.get("Food"), 22000, "Chai & Samosas", "Cash", today.minusDays(4));
        expense(hamza, cat.get("Utilities"), 110000, "Jazz Super Card Data", "JazzCash", today.minusDays(6));
        expense(hamza, cat.get("Utilities"), 35000, "Hostel Laundry", "Cash", today.minusDays(8));
        expense(hamza, cat.get("Transport"), 50000, "Metro Bus Recharge", "SadaPay", today.minusDays(10));
        expense(hamza, cat.get("Academics"), 85000, "Lab Manual & Stationery", "Cash", today.minusDays(13));

        // Monthly history so the dashboard chart has shape across the year.
        int[][] history = {{11, 142}, {10, 128}, {9, 165}, {8, 139}, {7, 191}, {6, 114}, {5, 106}, {4, 152}, {3, 218}, {2, 173}, {1, 159}};
        String[] historyMonths = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov"};
        int month = today.getMonthValue();
        for (int i = 0; i < history.length; i++) {
            int monthsBack = month - history[i][0];
            LocalDate on = monthsBack > 0
                ? today.minusMonths(monthsBack).withDayOfMonth(Math.min(12, today.getDayOfMonth()))
                : today.minusMonths(11 - i).withDayOfMonth(12);
            expense(hamza, cat.get(historyMonths[i].equals("Jan") ? "Food" : (i % 2 == 0 ? "Food" : "Transport")),
                history[i][1] * 1000L, "Monthly " + historyMonths[i] + " spending", "Cash", on);
        }

        // Group 1: Hostel Roommates — Hamza ends up owing Ali PKR 6,500.
        Group hostel = group("Hostel Roommates", "HOSTEL", hamza, ali, zainab, moiz);
        groupExpense(hostel, ali, 2000000, "Food", "Monthly Mess Bill", "Cash", today.minusDays(5));
        groupExpense(hostel, ali, 600000, "Utilities", "PTCL Fiber Wi-Fi", "JazzCash", today.minusDays(11));
        groupExpense(hostel, hamza, 80000, "Utilities", "Water Dispenser Refill", "Cash", today.minusDays(17));

        // Group 2: Semester Trip — the van was paid by Hamza, so he is owed.
        Group trip = group("Semester Trip — Naran", "TRIP", hamza, saad, usman, zainab, moiz, bilal);
        groupExpense(trip, hamza, 990000, "Transport", "Van Rental & Fuel", "SadaPay", today.minusDays(20));

        // Group 3: FYP Hardware Team — settled, no shared expenses yet.
        group("FYP Hardware Team", "STUDY", hamza, bilal, fatima);
    }

    private User person(String displayName, String email, String institution) {
        User u = new User();
        u.id = UUID.randomUUID();
        u.email = email;
        u.passwordHash = encoder.encode("campus2026");
        u.displayName = displayName;
        u.institution = institution;
        users.save(u);
        categorySeeder.seedDefaults(u);
        return u;
    }

    private Map<String, UUID> categoryIds(User user) {
        Map<String, UUID> map = new HashMap<>();
        for (Category c : categories.findByUserIdAndDeletedAtIsNullOrderByTypeAscNameAsc(user.id)) {
            map.putIfAbsent(c.name, c.id);
        }
        return map;
    }

    private void expense(User user, UUID categoryId, long paisa, String description,
                         String method, LocalDate on) {
        Transaction t = new Transaction();
        t.id = UUID.randomUUID();
        t.userId = user.id;
        t.clientMutationId = UUID.randomUUID();
        t.amountPaisa = paisa;
        t.categoryId = categoryId;
        t.occurredAt = on;
        t.occurredAtTs = on.atStartOfDay(ZoneOffset.UTC).toInstant();
        t.paymentMethod = method;
        t.description = description;
        transactions.save(t);
    }

    private Group group(String name, String type, User owner, User... others) {
        Group g = new Group();
        g.id = UUID.randomUUID();
        g.ownerId = owner.id;
        g.name = name;
        g.type = type;
        groups.save(g);
        GroupMember ownerRow = new GroupMember();
        ownerRow.id = UUID.randomUUID();
        ownerRow.groupId = g.id;
        ownerRow.userId = owner.id;
        ownerRow.role = "OWNER";
        groupMembers.save(ownerRow);
        for (User other : others) {
            GroupMember m = new GroupMember();
            m.id = UUID.randomUUID();
            m.groupId = g.id;
            m.userId = other.id;
            groupMembers.save(m);
        }
        return g;
    }

    private void groupExpense(Group g, User payer, long paisa, String category,
                              String description, String method, LocalDate on) {
        GroupExpense e = new GroupExpense();
        e.id = UUID.randomUUID();
        e.groupId = g.id;
        e.paidBy = payer.id;
        e.amountPaisa = paisa;
        e.category = category;
        e.description = description;
        e.occurredOn = on;
        e.paymentMethod = method;
        groupExpenses.save(e);
    }
}
