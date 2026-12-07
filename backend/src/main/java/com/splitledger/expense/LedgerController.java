package com.splitledger.expense;

import com.splitledger.common.CurrentUser;
import com.splitledger.expense.LedgerDtos.BalanceResponse;
import com.splitledger.expense.LedgerDtos.CreateExpenseRequest;
import com.splitledger.expense.LedgerDtos.ExpenseResponse;
import com.splitledger.expense.LedgerDtos.RecordSettlementRequest;
import com.splitledger.expense.LedgerDtos.SettlementResponse;
import com.splitledger.expense.LedgerDtos.TransferResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/groups/{groupId}")
public class LedgerController {

    private final ExpenseService expenseService;
    private final BalanceService balanceService;

    public LedgerController(ExpenseService expenseService, BalanceService balanceService) {
        this.expenseService = expenseService;
        this.balanceService = balanceService;
    }

    @GetMapping("/expenses")
    public List<ExpenseResponse> listExpenses(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId) {
        return expenseService.list(groupId, CurrentUser.id(jwt));
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseResponse addExpense(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId,
                                      @Valid @RequestBody CreateExpenseRequest request) {
        return expenseService.create(groupId, CurrentUser.id(jwt), request);
    }

    @DeleteMapping("/expenses/{expenseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId,
                              @PathVariable Long expenseId) {
        expenseService.delete(groupId, expenseId, CurrentUser.id(jwt));
    }

    @GetMapping("/balances")
    public List<BalanceResponse> balances(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId) {
        return balanceService.balances(groupId, CurrentUser.id(jwt));
    }

    @GetMapping("/settle-up")
    public List<TransferResponse> settleUp(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId) {
        return balanceService.settleUp(groupId, CurrentUser.id(jwt));
    }

    @PostMapping("/settlements")
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse recordSettlement(@AuthenticationPrincipal Jwt jwt, @PathVariable Long groupId,
                                               @Valid @RequestBody RecordSettlementRequest request) {
        return balanceService.recordSettlement(groupId, CurrentUser.id(jwt), request);
    }
}
