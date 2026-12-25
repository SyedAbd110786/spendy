package com.spendy.dashboard;

import com.spendy.group.Group;
import com.spendy.group.GroupExpense;
import com.spendy.group.GroupExpenseRepository;
import com.spendy.group.GroupMember;
import com.spendy.group.GroupMemberRepository;
import com.spendy.group.GroupRepository;
import com.spendy.group.Settlement;
import com.spendy.group.SettlementRepository;
import com.spendy.transaction.Transaction;
import com.spendy.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Aggregates for the Home screen: net expense, monthly bars, recent rows, group activity. */
@Service
public class DashboardService {
    private static final String[] MONTH_LABELS = {
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private final TransactionRepository transactions;
    private final GroupRepository groups;
    private final GroupMemberRepository members;
    private final GroupExpenseRepository groupExpenses;
    private final SettlementRepository groupSettlements;
    private final com.spendy.group.GroupService groupService;
    private final com.spendy.user.UserRepository users;

    public DashboardService(TransactionRepository transactions, GroupRepository groups,
                            GroupMemberRepository members, GroupExpenseRepository groupExpenses,
                            SettlementRepository groupSettlements, com.spendy.group.GroupService groupService,
                            com.spendy.user.UserRepository users) {
        this.transactions = transactions;
        this.groups = groups;
        this.members = members;
        this.groupExpenses = groupExpenses;
        this.groupSettlements = groupSettlements;
        this.groupService = groupService;
        this.users = users;
    }

    public record MonthPoint(String label, int year, String month, long totalPaisa) {}
    public record RecentRow(UUID id, String description, String category, LocalDate occurredOn, long amountPaisa) {}
    public record GroupActivityRow(UUID id, String name, int memberCount, long netPaisa) {}
    public record DashboardRes(String monthLabel, long netExpensePaisa, List<MonthPoint> monthly,
                               List<RecentRow> recent, List<GroupActivityRow> groupActivity) {}

    @Transactional(readOnly = true)
    public DashboardRes dashboard(UUID userId) {
        YearMonth current = YearMonth.now();
        LocalDate monthStart = current.atDay(1);
        LocalDate monthEnd = current.atEndOfMonth();
        long net = transactions.sumExpenses(userId, monthStart, monthEnd);

        // Calendar-year monthly bars (Jan..Dec), current month is the selected one.
        LocalDate yearStart = LocalDate.of(current.getYear(), 1, 1);
        List<Transaction> yearRows = transactions.findByUserIdAndDeletedAtIsNullAndOccurredAtBetween(
            userId, yearStart, LocalDate.of(current.getYear(), 12, 31));
        Map<String, Long> byMonth = new LinkedHashMap<>();
        for (int i = 1; i <= 12; i++) byMonth.put(String.format("%04d-%02d", current.getYear(), i), 0L);
        for (Transaction t : yearRows) {
            String key = String.format("%04d-%02d", t.occurredAt.getYear(), t.occurredAt.getMonthValue());
            byMonth.merge(key, t.amountPaisa, Long::sum);
        }
        List<MonthPoint> monthly = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            String key = String.format("%04d-%02d", current.getYear(), i);
            monthly.add(new MonthPoint(MONTH_LABELS[i - 1], current.getYear(),
                String.format("%04d-%02d", current.getYear(), i), byMonth.get(key)));
        }

        List<Transaction> recentRows = transactions
            .findTop4ByUserIdAndDeletedAtIsNullOrderByOccurredAtDescCreatedAtDesc(userId,
                org.springframework.data.domain.PageRequest.of(0, 4));
        List<RecentRow> recent = recentRows.stream()
            .map(t -> new RecentRow(t.id, t.description, categoryName(userId, t.categoryId), t.occurredAt, t.amountPaisa))
            .toList();

        // Group activity: my net per group, most significant two first.
        List<Map.Entry<Group, Long>> activity = new ArrayList<>();
        for (GroupMember membership : members.findByUserId(userId)) {
            Group g = groups.findById(membership.groupId).orElse(null);
            if (g == null) continue;
            List<GroupMember> roster = members.findByGroupId(g.id);
            List<GroupExpense> ge = groupExpenses.findByGroupIdOrderByOccurredOnDescCreatedAtDesc(g.id);
            List<Settlement> gs = groupSettlements.findByGroupIdOrderByCreatedAtDesc(g.id);
            activity.add(new AbstractMap.SimpleEntry<>(g,
                groupService.myNet(g.id, userId, roster, ge, gs)));
        }
        activity.sort(Comparator.comparingLong((Map.Entry<Group, Long> e) -> -Math.abs(e.getValue())));
        List<GroupActivityRow> groupActivity = activity.stream()
            .limit(2)
            .map(e -> new GroupActivityRow(e.getKey().id, e.getKey().name,
                members.findByGroupId(e.getKey().id).size(), e.getValue()))
            .toList();

        String label = MONTH_LABELS[current.getMonthValue() - 1] + " " + current.getYear();
        return new DashboardRes(label, net, monthly, recent, groupActivity);
    }

    private String categoryName(UUID userId, UUID categoryId) {
        if (categoryId == null) return "Other";
        return transactions.findCategoryName(categoryId, userId).orElse("Other");
    }
}
