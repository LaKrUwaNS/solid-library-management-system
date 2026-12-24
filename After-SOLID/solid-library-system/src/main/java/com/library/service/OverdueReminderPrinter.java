package com.library.service;

import com.library.model.Loan;
import com.library.service.contracts.OverdueNotifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Formats overdue reminder messages for members.
 * <p>
 * <b>After ISP Refactoring:</b> Implements only {@link OverdueNotifier} — no unused
 * catalog, member, circulation, or CSV export stub methods.
 */
public class OverdueReminderPrinter implements OverdueNotifier {

    private static final Logger LOGGER = LoggerFactory.getLogger(OverdueReminderPrinter.class);

    @Override
    public String sendOverdueNotification(Loan overdueLoan) {
        if (overdueLoan == null) {
            throw new IllegalArgumentException("Loan is required.");
        }
        String message = String.format(
                "REMINDER: Member %s (%s) has overdue copy %s ('%s'), due %s (%d day(s) overdue).",
                overdueLoan.getMemberName(),
                overdueLoan.getMemberCode(),
                overdueLoan.getCopyCode(),
                overdueLoan.getBookTitle(),
                overdueLoan.getDueDate(),
                overdueLoan.getOverdueDays()
        );
        LOGGER.info(message);
        return message;
    }
}
