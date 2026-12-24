package com.library.service;

import com.library.model.Loan;
import com.library.service.contracts.OverdueNotifier;

/**
 * SRP & DIP service delegating overdue reminders to an injected {@link OverdueNotifier}.
 */
public class NotificationService {

    private final OverdueNotifier overdueNotifier;

    public NotificationService(OverdueNotifier overdueNotifier) {
        this.overdueNotifier = overdueNotifier;
    }

    public String notifyOverdue(Loan overdueLoan) {
        return overdueNotifier.sendOverdueNotification(overdueLoan);
    }
}
