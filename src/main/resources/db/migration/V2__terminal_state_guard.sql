-- PART 1: the function (the check itself)
CREATE OR REPLACE FUNCTION prevent_terminal_payment_update()
RETURNS trigger AS $$
    BEGIN
        IF OLD.status in ('SUCCEEDED', 'FAILED', 'CANCELED') THEN
           RAISE EXCEPTION 'Payment % is in terminal state % and cannot be modified', OLD.id, OLD.status;
        END IF;
        RETURN NEW;
    END;
$$ LANGUAGE plpgsql;

-- PART 2: the trigger (when to run the check)
CREATE TRIGGER payments_terminal_state_guard
    BEFORE UPDATE on payments
    FOR EACH ROW
    EXECUTE FUNCTION prevent_terminal_payment_update();
