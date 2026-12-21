package dev.backend.payments.payment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Set;

import static dev.backend.payments.payment.PaymentStateMachine.canTransition;
import static org.junit.jupiter.api.Assertions.*;

class PaymentStateMachineTest {

    @Test
    void createdCanMoveToProcessing() {
        assertTrue(canTransition(PaymentStatus.CREATED, PaymentStatus.PROCESSING));
    }

    @Test
    void succeededCannotMoveToFailed() {
        assertFalse(canTransition(PaymentStatus.SUCCEEDED, PaymentStatus.FAILED));
    }

    @Test
    void validateTransitionThrowsForIllegalMove() {
        try {
            PaymentStateMachine.validateTransition(PaymentStatus.SUCCEEDED, PaymentStatus.FAILED);
            fail("Expected IllegalTransitionException, but nothing was thrown");
        } catch (IllegalTransitionException ex) {
            assertEquals(PaymentStatus.SUCCEEDED, ex.getFrom());
            assertEquals(PaymentStatus.FAILED, ex.getTo());
        }
    }

    @Test
    void validateTransitionDoesNothingForLegalMove() {
        try {
            PaymentStateMachine.validateTransition(PaymentStatus.CREATED, PaymentStatus.PROCESSING);
        } catch (IllegalTransitionException ex) {
            fail("Exception thrown for legal move " + ex);
        }
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"SUCCEEDED", "FAILED", "CANCELED"})
    void terminalStatesAreTerminal(PaymentStatus status) {
        assertTrue(PaymentStateMachine.isTerminal(status));
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, mode = EnumSource.Mode.EXCLUDE, names = {"SUCCEEDED", "FAILED", "CANCELED"})
    void nonTerminalStatesAreNotTerminal(PaymentStatus status) {
        assertFalse(PaymentStateMachine.isTerminal(status));
    }

    @ParameterizedTest
    @EnumSource(value = PaymentStatus.class, names = {"SUCCEEDED", "FAILED", "CANCELED"})
    void terminalStatesRejectEveryTransition(PaymentStatus status) {
        for(PaymentStatus target: PaymentStatus.values()) {
            assertFalse(PaymentStateMachine.canTransition(status, target), status + " -> " + target + " should be illegal");
        }
    }

    @Test
    void transitionMatrix() {
        Set<String> expectedLegal = Set.of(
                "CREATED->PROCESSING",
                "CREATED->CANCELED",
                "CREATED->FAILED",
                "PROCESSING->SUCCEEDED",
                "PROCESSING->FAILED",
                "PROCESSING->REQUIRES_ACTION",
                "REQUIRES_ACTION->PROCESSING",
                "REQUIRES_ACTION->FAILED",
                "REQUIRES_ACTION->CANCELED"
        );

        for (PaymentStatus from: PaymentStatus.values()) {
            for (PaymentStatus to: PaymentStatus.values()) {
                String pair = from + "->" + to;
                boolean expected = expectedLegal.contains(pair);
                boolean actual = canTransition(from, to);

                assertEquals(expected, actual, pair + " is " + (expected ? "legal" : "illegal"));
            }
        }
    }
}
