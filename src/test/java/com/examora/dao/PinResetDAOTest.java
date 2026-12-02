package com.examora.dao;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A1 — util hash token reset PIN.
 */
class PinResetDAOTest {

    @Test
    void sha256KnownVector() {
        // Vektor uji SHA-256("abc")
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                PinResetDAO.sha256Hex("abc"));
    }

    @Test
    void sha256IsDeterministicHex64() {
        String h = PinResetDAO.sha256Hex("token-rahasia");
        assertEquals(h, PinResetDAO.sha256Hex("token-rahasia"));
        assertEquals(64, h.length());
        assertTrue(h.matches("[0-9a-f]{64}"));
        assertNotEquals(h, PinResetDAO.sha256Hex("token-rahasia "));
    }
}
