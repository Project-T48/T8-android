package com.project_t48.t8.fragment;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.client.AccountData;
import com.projectt48.T7.api.accounts;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** The entry of an account after a login or a registration (bugs of 2026-12-18 and 2026-12-20). */
public class AccountEntryTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static String source(String name) throws IOException {
        Path file = Paths.get("src/main/java/com/project_t48/t8/fragment", name);
        if (!Files.exists(file)) file = Paths.get("app").resolve(file);
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    public void aLostProfileHasItsOwnMessage() {
        assertEquals(R.string.login_error_profile_missing,
                fragmentConnectionCompte.messageErreur(accounts.PROFILE_MISSING));
    }

    @Test
    public void aNewAccountIsSignedInThroughTheStepsOfT10BeforeTheApplicationOpens() throws IOException {
        final String signUp = source("fragmentCreateCompte.java");
        final int created = signUp.indexOf("public void onSuccess(String idUser)");
        final String afterCreation = signUp.substring(created, signUp.indexOf("@Override", created));
        assertTrue("the session left on the phone is dropped first", afterCreation.contains("AccountEntry.leave("));
        assertTrue(afterCreation.contains("signIn("));
        assertFalse("the application never opens straight from the creation", afterCreation.contains("ouvrirApplication("));
    }

    @Test
    public void aSessionWhoseProfileCannotBeStoredIsLeft() throws IOException {
        final String entry = source("AccountEntry.java");
        for (int at = entry.indexOf("then.onFailure("); at >= 0; at = entry.indexOf("then.onFailure(", at + 1)) {
            final String before = entry.substring(Math.max(0, at - 60), at);
            assertTrue("a failure told with the session still open: " + before, before.contains("leave(app);"));
        }
    }

    @Test
    public void thePhotoOfTheRegistrationIsKeptOutOfTheFoldersErasedWithAnAccount() throws IOException {
        assertFalse(AccountData.CACHE_FOLDERS.contains(RegistrationPhoto.DIR));
        final File taken = folder.newFile("taken.jpg");
        Files.write(taken.toPath(), new byte[]{1, 2, 3});

        final String kept = RegistrationPhoto.copy(taken, new File(folder.getRoot(), RegistrationPhoto.DIR));

        assertTrue(taken.delete());
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(Paths.get(kept)));
    }
}
