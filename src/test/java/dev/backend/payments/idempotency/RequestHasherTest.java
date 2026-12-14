package dev.backend.payments.idempotency;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public class RequestHasherTest {

    @Test
    public void hashesKnownValue() {
        String input = "hello";
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", RequestHasher.sha256("hello"));
    }

    @Test
    public void differentInputsGiveDifferentHashes() {
        String s1 = "abc";
        String s2 = "xyz";
        assertNotEquals(RequestHasher.sha256(s1), RequestHasher.sha256(s2));
    }
}
