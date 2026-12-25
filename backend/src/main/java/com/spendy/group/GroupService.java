package com.spendy.group;

import com.spendy.common.api.ApiError;
import com.spendy.common.api.ErrorCode;
import com.spendy.common.api.ResourceNotFoundException;
import com.spendy.user.User;
import com.spendy.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Groups, shared expenses with equal splits, settlements and the balance ledger. */
@Service
public class GroupService {
    static final List<String> TYPES = List.of("HOSTEL", "TRIP", "STUDY", "OTHER");
    static final List<String> EXPENSE_CATEGORIES = List.of("Food", "Transport", "Academics", "Utilities", "Other");
    static final List<String> PAYMENT_METHODS = List.of("Cash", "JazzCash", "Easypaisa", "SadaPay", "Bank Transfer", "Debit Card", "Raast");
    static final List<String> SETTLEMENT_METHODS = List.of("JazzCash", "Easypaisa", "SadaPay / Bank Transfer", "Cash");

    private final GroupRepository groups;
    private final GroupMemberRepository members;
    private final GroupExpenseRepository expenses;
    private final SettlementRepository settlements;
    private final UserRepository users;

    public GroupService(GroupRepository groups, GroupMemberRepository members,
                        GroupExpenseRepository expenses, SettlementRepository settlements,
                        UserRepository users) {
        this.groups = groups;
        this.members = members;
        this.expenses = expenses;
        this.settlements = settlements;
        this.users = users;
    }

    // ---- lookups ------------------------------------------------------------

    Group groupOr404(UUID groupId) {
        return groups.findById(groupId).orElseThrow(() -> new ResourceNotFoundException("Group not found"));
    }

    GroupMember requireMember(UUID groupId, UUID userId) {
        return members.findByGroupIdAndUserId(groupId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("Group not found"));
    }

    User userOr404(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Not found"));
    }

    public static String initials(String displayName) {
        String[] parts = displayName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(2, parts.length); i++) {
            if (!parts[i].isBlank()) sb.append(Character.toUpperCase(parts[i].charAt(0)));
        }
        return sb.length() > 0 ? sb.toString() : "?";
    }

    // ---- create -------------------------------------------------------------

    @Transactional
    public GroupDTOs.GroupSummaryRes create(UUID ownerId, GroupDTOs.CreateReq req) {
        if (!TYPES.contains(req.type())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("type", "Choose a valid group type"));
        }
        String name = req.name().trim();
        if (name.length() > 80) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("name", "Group name must be 80 characters or fewer"));
        }
        Group g = new Group();
        g.id = UUID.randomUUID();
        g.ownerId = ownerId;
        g.name = name;
        g.type = req.type();
        groups.save(g);

        GroupMember owner = new GroupMember();
        owner.id = UUID.randomUUID();
        owner.groupId = g.id;
        owner.userId = ownerId;
        owner.role = "OWNER";
        members.save(owner);
        for (UUID memberId : req.memberIds()) {
            if (memberId.equals(ownerId)) continue;
            if (users.findById(memberId).isEmpty()) {
                throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                    Map.of("memberIds", "One of the selected people is not registered"));
            }
            if (members.existsByGroupIdAndUserId(g.id, memberId)) continue;
            GroupMember m = new GroupMember();
            m.id = UUID.randomUUID();
            m.groupId = g.id;
            m.userId = memberId;
            members.save(m);
        }
        return toSummary(g, ownerId);
    }

    // ---- list ----------------------------------------------------------------

    /** Positive net = owed to me; negative = I owe. */
    public long myNet(UUID groupId, UUID me, List<GroupMember> roster,
                      List<GroupExpense> groupExpenses, List<Settlement> groupSettlements) {
        long net = 0;
        for (GroupMember m : roster) {
            if (m.userId.equals(me)) continue;
            net -= pairwiseDebt(me, m.userId, roster.size(), groupExpenses, groupSettlements);
        }
        return net;
    }

    /**
     * How much {@code debtor} owes {@code creditor} in paisa (>= 0 means a real debt,
     * < 0 means the creditor actually owes the debtor). Equal split: each non-payer
     * owes the payer their share (integer floor); the payer absorbs the rounding
     * remainder. Settlements reduce the payer's debt.
     */
    public long pairwiseDebt(UUID debtor, UUID creditor, int memberCount,
                             List<GroupExpense> groupExpenses, List<Settlement> groupSettlements) {
        if (memberCount <= 0) return 0;
        long debt = 0;
        for (GroupExpense e : groupExpenses) {
            long share = e.amountPaisa / memberCount;
            if (e.paidBy.equals(creditor) && !debtor.equals(creditor)) debt += share;
            if (e.paidBy.equals(debtor) && !debtor.equals(creditor)) debt -= share;
        }
        for (Settlement s : groupSettlements) {
            if (s.paidBy.equals(debtor) && s.paidTo.equals(creditor)) debt -= s.amountPaisa;
            if (s.paidBy.equals(creditor) && s.paidTo.equals(debtor)) debt += s.amountPaisa;
        }
        return debt;
    }

    private long shareOf(UUID me, GroupExpense e, int memberCount) {
        long base = e.amountPaisa / memberCount;
        if (e.paidBy.equals(me)) {
            long others = (memberCount - 1) * base;
            return e.amountPaisa - others;
        }
        return base;
    }

    @Transactional(readOnly = true)
    public GroupDTOs.GroupsRes list(UUID me) {
        List<GroupMember> memberships = members.findByUserId(me);
        List<GroupDTOs.GroupSummaryRes> summaries = new ArrayList<>();
        long youOwe = 0;
        long owedToYou = 0;
        for (GroupMember membership : memberships) {
            Group g = groupOr404(membership.groupId);
            GroupDTOs.GroupSummaryRes s = toSummary(g, me);
            summaries.add(s);
            if (s.myNetPaisa() < 0) youOwe += -s.myNetPaisa();
            else owedToYou += s.myNetPaisa();
        }
        return new GroupDTOs.GroupsRes(youOwe, owedToYou, summaries.size(), summaries);
    }

    private GroupDTOs.GroupSummaryRes toSummary(Group g, UUID me) {
        List<GroupMember> roster = members.findByGroupId(g.id);
        List<GroupExpense> groupExpenses = expenses.findByGroupIdOrderByOccurredOnDescCreatedAtDesc(g.id);
        List<Settlement> groupSettlements = settlements.findByGroupIdOrderByCreatedAtDesc(g.id);
        List<GroupDTOs.MemberBrief> briefs = new ArrayList<>();
        int extra = 0;
        for (GroupMember m : roster) {
            if (briefs.size() < 3) {
                User u = userOr404(m.userId);
                briefs.add(new GroupDTOs.MemberBrief(u.id, u.displayName, initials(u.displayName)));
            } else extra++;
        }
        return new GroupDTOs.GroupSummaryRes(g.id, g.name, g.type, roster.size(), briefs, extra,
            myNet(g.id, me, roster, groupExpenses, groupSettlements));
    }

    // ---- detail --------------------------------------------------------------

    @Transactional(readOnly = true)
    public GroupDTOs.GroupDetailRes detail(UUID me, UUID groupId) {
        Group g = groupOr404(groupId);
        requireMember(groupId, me);
        List<GroupMember> roster = members.findByGroupId(g.id);
        List<GroupExpense> groupExpenses = expenses.findByGroupIdOrderByOccurredOnDescCreatedAtDesc(g.id);
        List<Settlement> groupSettlements = settlements.findByGroupIdOrderByCreatedAtDesc(g.id);

        List<GroupDTOs.MemberRes> memberRows = new ArrayList<>();
        String topCreditor = null;
        long topDebt = 0;
        for (GroupMember m : roster) {
            User u = userOr404(m.userId);
            long debt = pairwiseDebt(me, u.id, roster.size(), groupExpenses, groupSettlements);
            if (debt > topDebt) {
                topDebt = debt;
                topCreditor = u.displayName;
            }
            memberRows.add(new GroupDTOs.MemberRes(u.id, u.displayName, u.email, initials(u.displayName),
                m.role, debt));
        }
        long myBalance = myNet(g.id, me, roster, groupExpenses, groupSettlements);
        String subtitle;
        if (topDebt > 0) subtitle = "You owe " + topCreditor + " · " + roster.size() + " members";
        else subtitle = roster.size() + " members";
        return new GroupDTOs.GroupDetailRes(g.id, g.name, g.type, roster.size(), myBalance, subtitle,
            memberRows, expenseRows(me, roster.size(), groupExpenses, groupSettlements));
    }

    private List<GroupDTOs.ExpenseRes> expenseRows(UUID me, int memberCount,
                                                   List<GroupExpense> groupExpenses,
                                                   List<Settlement> groupSettlements) {
        List<GroupDTOs.ExpenseRes> rows = new ArrayList<>();
        for (GroupExpense e : groupExpenses) {
            long debtToPayer = pairwiseDebt(me, e.paidBy, memberCount, groupExpenses, groupSettlements);
            rows.add(new GroupDTOs.ExpenseRes(e.id, e.description, e.category, e.paidBy,
                userOr404(e.paidBy).displayName, e.occurredOn, e.amountPaisa,
                shareOf(me, e, memberCount), debtToPayer <= 0));
        }
        return rows;
    }

    // ---- shared expenses -----------------------------------------------------

    @Transactional
    public GroupDTOs.ExpenseRes addExpense(UUID me, UUID groupId, GroupDTOs.AddExpenseReq req) {
        groupOr404(groupId);
        requireMember(groupId, me);
        if (!EXPENSE_CATEGORIES.contains(req.category())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("category", "Choose a valid category"));
        }
        String method = req.paymentMethod() == null || req.paymentMethod().isBlank() ? "Cash" : req.paymentMethod();
        if (!PAYMENT_METHODS.contains(method)) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("paymentMethod", "Choose one of the approved payment methods"));
        }
        LocalDate on = req.occurredOn() == null ? LocalDate.now() : req.occurredOn();
        if (on.isAfter(LocalDate.now().plusDays(1))) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("occurredOn", "Date cannot be in the future"));
        }
        GroupExpense e = new GroupExpense();
        e.id = UUID.randomUUID();
        e.groupId = groupId;
        e.paidBy = me;
        e.amountPaisa = req.amountPaisa();
        e.category = req.category();
        e.description = req.description().trim();
        e.occurredOn = on;
        e.paymentMethod = method;
        expenses.save(e);
        return detail(me, groupId).expenses().stream()
            .filter(r -> r.id().equals(e.id)).findFirst().orElseThrow();
    }

    // ---- settlements -----------------------------------------------------------

    @Transactional
    public Map<String, Object> addSettlement(UUID me, UUID groupId, GroupDTOs.SettlementReq req) {
        groupOr404(groupId);
        requireMember(groupId, me);
        if (!members.existsByGroupIdAndUserId(groupId, req.toUserId())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("toUserId", "That person is not a member of this group"));
        }
        if (req.toUserId().equals(me)) {
            throw new ApiError(422, ErrorCode.DOMAIN_RULE, "You cannot settle with yourself");
        }
        if (!SETTLEMENT_METHODS.contains(req.method())) {
            throw new ApiError(400, ErrorCode.VALIDATION_FAILED, "Please check the highlighted fields",
                Map.of("method", "Choose one of the approved payment methods"));
        }
        Settlement s = new Settlement();
        s.id = UUID.randomUUID();
        s.groupId = groupId;
        s.paidBy = me;
        s.paidTo = req.toUserId();
        s.amountPaisa = req.amountPaisa();
        s.method = req.method();
        s.note = req.note() == null || req.note().isBlank() ? null : req.note().trim();
        settlements.save(s);
        User to = userOr404(req.toUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", s.id);
        data.put("amountPaisa", s.amountPaisa);
        data.put("paidToName", to.displayName);
        data.put("myBalancePaisa", detail(me, groupId).myBalancePaisa());
        return data;
    }

    // ---- account purge support -------------------------------------------------

    @Transactional
    public void purgeUserData(UUID userId) {
        for (Group g : groups.findByOwnerId(userId)) {
            expenses.deleteByGroupId(g.id);
            settlements.deleteByGroupId(g.id);
            members.deleteByGroupId(g.id);
            groups.delete(g);
        }
        for (GroupExpense e : expenses.findByPaidBy(userId)) expenses.delete(e);
        for (Settlement s : settlements.findByPaidBy(userId)) settlements.delete(s);
        members.deleteByUserId(userId);
    }
}
