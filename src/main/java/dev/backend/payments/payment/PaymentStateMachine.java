package dev.backend.payments.payment;

import java.util.*;

public class PaymentStateMachine {

    /*** adding the transition table ***/
    private static final Map<PaymentStatus, Set<PaymentStatus>> transitionTable;
    static {
        Map<PaymentStatus, Set<PaymentStatus>> table = new EnumMap<>(PaymentStatus.class);
        table.put(PaymentStatus.CREATED,
                Set.of(PaymentStatus.PROCESSING, PaymentStatus.CANCELED, PaymentStatus.FAILED)
        );

        table.put(PaymentStatus.PROCESSING,
                Set.of(PaymentStatus.SUCCEEDED, PaymentStatus.FAILED, PaymentStatus.REQUIRES_ACTION)
        );

        table.put(PaymentStatus.REQUIRES_ACTION,
                Set.of(PaymentStatus.PROCESSING, PaymentStatus.FAILED, PaymentStatus.CANCELED)
        );

        table.put(PaymentStatus.SUCCEEDED, Set.of());
        table.put(PaymentStatus.FAILED, Set.of());
        table.put(PaymentStatus.CANCELED, Set.of());

        transitionTable = Collections.unmodifiableMap(table);
    }

    // since there is essentially no need to create an object, making it a utility class
    private PaymentStateMachine() {}

    public static boolean canTransition(PaymentStatus from, PaymentStatus to) {
        return transitionTable.get(from).contains(to);
    }

    public static boolean isTerminal(PaymentStatus status) {
        return transitionTable.get(status).isEmpty();
    }

    // callers should directly call this method from class
    public static void validateTransition(PaymentStatus from, PaymentStatus to) {
        if(!canTransition(from, to)) {
            throw new IllegalTransitionException(from, to);
        }
    }
}
