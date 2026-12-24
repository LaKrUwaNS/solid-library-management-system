package com.library.service.contracts;

import com.library.model.Loan;

/**
 * ISP-compliant contract dedicated strictly to overdue reminder notifications.
 */
public interface OverdueNotifier {
    String sendOverdueNotification(Loan overdueLoan);
}
