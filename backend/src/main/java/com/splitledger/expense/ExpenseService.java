package com.splitledger.expense;

import com.splitledger.common.ApiException;
import com.splitledger.expense.LedgerDtos.CreateExpenseRequest;
import com.splitledger.expense.LedgerDtos.ExpenseResponse;
import com.splitledger.group.GroupAccessService;
import com.splitledger.group.GroupMember;
import com.splitledger.group.GroupRole;
import com.splitledger.ledger.SplitCalculator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ExpenseService {

    private final ExpenseRepository expenses;
    private final ExpenseSplitRepository splits;
    private final GroupAccessService access;
    private final GroupDirectory directory;

    public ExpenseService(ExpenseRepository expenses, ExpenseSplitRepository splits,
                          GroupAccessService access, GroupDirectory directory) {
        this.expenses = expenses;
        this.splits = splits;
        this.access = access;
        this.directory = directory;
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> list(Long groupId, Long userId) {
        access.requireMember(groupId, userId);
        List<Expense> groupExpenses = expenses.findByGroupIdOrderByCreatedAtDescIdDesc(groupId);
        if (groupExpenses.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> participantCounts = new HashMap<>();
        for (Object[] row : splits.countByExpense(groupExpenses.stream().map(Expense::getId).toList())) {
            participantCounts.put((Long) row[0], (Long) row[1]);
        }
        Map<Long, String> names = directory.memberNames(groupId);
        return groupExpenses.stream()
                .map(e -> toResponse(e, names, participantCounts.getOrDefault(e.getId(), 0L)))
                .toList();
    }

    /** Saves the expense and its split rows in ONE transaction, so they can never get out of sync. */
    @Transactional
    public ExpenseResponse create(Long groupId, Long userId, CreateExpenseRequest request) {
        access.requireMember(groupId, userId);
        Map<Long, String> names = directory.memberNames(groupId);

        Long payerId = request.paidByUserId() != null ? request.paidByUserId() : userId;
        if (!names.containsKey(payerId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The payer must be a member of this group");
        }

        List<Long> participants = (request.participantIds() == null || request.participantIds().isEmpty())
                ? List.copyOf(names.keySet())
                : request.participantIds().stream().distinct().toList();
        for (Long participant : participants) {
            if (!names.containsKey(participant)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Every participant must be a member of this group");
            }
        }

        Expense expense = expenses.save(
                new Expense(groupId, payerId, request.description().trim(), request.amountCents()));

        Map<Long, Long> shares = SplitCalculator.splitEqually(request.amountCents(), participants);
        shares.forEach((participantId, share) ->
                splits.save(new ExpenseSplit(expense.getId(), participantId, share)));

        return toResponse(expense, names, shares.size());
    }

    /** Only the person who paid, or the group owner, can delete an expense. */
    @Transactional
    public void delete(Long groupId, Long expenseId, Long userId) {
        GroupMember caller = access.requireMember(groupId, userId);
        Expense expense = expenses.findById(expenseId)
                .filter(e -> e.getGroupId().equals(groupId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Expense not found"));
        boolean isPayer = expense.getPaidBy().equals(userId);
        boolean isOwner = caller.getRole() == GroupRole.OWNER;
        if (!isPayer && !isOwner) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the payer or the group owner can delete this expense");
        }
        splits.deleteByExpenseId(expenseId);
        expenses.delete(expense);
    }

    private ExpenseResponse toResponse(Expense e, Map<Long, String> names, long participantCount) {
        return new ExpenseResponse(e.getId(), e.getDescription(), e.getAmountCents(),
                e.getPaidBy(), names.get(e.getPaidBy()), participantCount, e.getCreatedAt());
    }
}
