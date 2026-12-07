package com.splitledger.expense;

import com.splitledger.common.ApiException;
import com.splitledger.expense.LedgerDtos.BalanceResponse;
import com.splitledger.expense.LedgerDtos.RecordSettlementRequest;
import com.splitledger.expense.LedgerDtos.SettlementResponse;
import com.splitledger.expense.LedgerDtos.TransferResponse;
import com.splitledger.group.GroupAccessService;
import com.splitledger.ledger.SettlementCalculator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Balances are computed from the source rows every time (SQL SUM ... GROUP BY), never stored.
 * balance = paid + payments sent - shares owed - payments received.
 * Positive = the group owes you. Negative = you owe the group.
 */
@Service
public class BalanceService {

    private final ExpenseRepository expenses;
    private final ExpenseSplitRepository splits;
    private final SettlementRepository settlements;
    private final GroupAccessService access;
    private final GroupDirectory directory;

    public BalanceService(ExpenseRepository expenses, ExpenseSplitRepository splits,
                          SettlementRepository settlements, GroupAccessService access,
                          GroupDirectory directory) {
        this.expenses = expenses;
        this.splits = splits;
        this.settlements = settlements;
        this.access = access;
        this.directory = directory;
    }

    @Transactional(readOnly = true)
    public List<BalanceResponse> balances(Long groupId, Long userId) {
        access.requireMember(groupId, userId);
        Map<Long, String> names = directory.memberNames(groupId);
        Map<Long, Long> net = netBalances(groupId, names);
        return net.entrySet().stream()
                .map(e -> new BalanceResponse(e.getKey(), names.get(e.getKey()), e.getValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> settleUp(Long groupId, Long userId) {
        access.requireMember(groupId, userId);
        Map<Long, String> names = directory.memberNames(groupId);
        return SettlementCalculator.settle(netBalances(groupId, names)).stream()
                .map(t -> new TransferResponse(t.fromUserId(), names.get(t.fromUserId()),
                        t.toUserId(), names.get(t.toUserId()), t.amountCents()))
                .toList();
    }

    /** Records a payment. Only the person paying or the person being paid can record it. */
    @Transactional
    public SettlementResponse recordSettlement(Long groupId, Long userId, RecordSettlementRequest request) {
        access.requireMember(groupId, userId);
        Map<Long, String> names = directory.memberNames(groupId);
        if (!names.containsKey(request.fromUserId()) || !names.containsKey(request.toUserId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Both people must be members of this group");
        }
        if (request.fromUserId().equals(request.toUserId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You can't pay yourself");
        }
        if (!userId.equals(request.fromUserId()) && !userId.equals(request.toUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the payer or the receiver can record this payment");
        }
        Settlement saved = settlements.save(new Settlement(
                groupId, request.fromUserId(), request.toUserId(), request.amountCents()));
        return new SettlementResponse(saved.getId(), saved.getFromUser(), saved.getToUser(),
                saved.getAmountCents(), saved.getCreatedAt());
    }

    private Map<Long, Long> netBalances(Long groupId, Map<Long, String> members) {
        Map<Long, Long> net = new LinkedHashMap<>();
        members.keySet().forEach(id -> net.put(id, 0L));
        add(net, expenses.totalPaidByUser(groupId), 1);
        add(net, settlements.totalSentByUser(groupId), 1);
        add(net, splits.totalShareByUser(groupId), -1);
        add(net, settlements.totalReceivedByUser(groupId), -1);
        return net;
    }

    private static void add(Map<Long, Long> net, List<Object[]> rows, int sign) {
        for (Object[] row : rows) {
            Long userId = (Long) row[0];
            long amount = ((Number) row[1]).longValue();
            net.merge(userId, sign * amount, Long::sum);
        }
    }
}
