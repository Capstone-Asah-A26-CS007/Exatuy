package com.examora.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D18 — pemisahan hak owner vs pengajar.
 *
 * <p>Keduanya ber-role {@code admin} di database; yang membedakan adalah
 * {@code tag} ("Owner" vs "Pengajar"). Owner memegang kredensial pembayaran
 * dan tindakan destruktif (reset data).</p>
 */
class UserRoleTest {

    private static User user(String role, String tag) {
        User u = new User();
        u.setRole(role);
        u.setTag(tag);
        return u;
    }

    @Test
    void ownerIsAdminWithOwnerTag() {
        User owner = user("admin", "Owner");
        assertTrue(owner.isAdmin());
        assertTrue(owner.isOwner());
        assertFalse(owner.isPengajar());
    }

    @Test
    void pengajarIsAdminWithoutOwnerTag() {
        User pengajar = user("admin", "Pengajar");
        assertTrue(pengajar.isAdmin());
        assertFalse(pengajar.isOwner());
        assertTrue(pengajar.isPengajar());
    }

    @Test
    void untaggedAdminIsNotOwner() {
        User admin = user("admin", null);
        assertTrue(admin.isAdmin());
        assertFalse(admin.isOwner());
        assertTrue(admin.isPengajar());
    }

    @Test
    void tagComparisonIsCaseInsensitiveAndTrimmed() {
        assertTrue(user("admin", " owner ").isOwner());
        assertTrue(user("admin", "OWNER").isOwner());
        assertFalse(user("admin", "Owner Bimbel").isOwner());
        assertFalse(user("admin", "").isOwner());
    }

    @Test
    void pesertaIsNeverOwnerNorPengajar() {
        User siswa = user("peserta", "Owner"); // tag "Owner" tapi role peserta
        assertTrue(siswa.isPeserta());
        assertFalse(siswa.isAdmin());
        assertFalse(siswa.isOwner());
        assertFalse(siswa.isPengajar());
    }
}
