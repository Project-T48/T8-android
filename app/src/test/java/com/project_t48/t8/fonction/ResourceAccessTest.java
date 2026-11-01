package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.resourceLocation;

import org.junit.Test;

import java.util.Map;

/**
 * How the application reads the files of HiF's resource server: the address is built on the HiF base
 * (the single source), and the session token goes with a user file and with nothing else. Glide and
 * Media3 both take their headers from {@link ResourceAccess#headers}, so these cases hold for images
 * and for videos alike.
 */
public class ResourceAccessTest {

    private static final String BASE = "https://hif.example.com/";
    private static final String TOKEN = "token-value";

    private final resources hif = new resources(BASE);

    @Test
    public void userFileIsReadOnTheHifBaseWithTheToken() {
        final resourceLocation location = hif.locate("RessourceUser/u1/ressources_Profil/avatar.jpg");

        assertEquals(BASE + "RessourceUser/u1/ressources_Profil/avatar.jpg", location.url());
        final Map<String, String> headers = ResourceAccess.headers(location, TOKEN);
        assertEquals(1, headers.size());
        assertEquals(TOKEN, headers.get("token"));
    }

    @Test
    public void defaultImageIsReadOnTheHifBaseWithoutToken() {
        for (String path : new String[]{"/RessourceDefaultT8/default_group_img.jpg",
                "RessourceDefaultT8/default_group_img.jpg"}) {
            final resourceLocation location = hif.locate(path);
            assertEquals(BASE + "RessourceDefaultT8/default_group_img.jpg", location.url());
            // the token must not be sent where it is not needed, even when there is one
            assertTrue(path, ResourceAccess.headers(location, TOKEN).isEmpty());
        }
    }

    @Test
    public void missingImageIsAlsoAHifDefaultImageWithoutToken() {
        for (String path : new String[]{null, "", "  ", "/"}) {
            final resourceLocation location = hif.locate(path);
            assertEquals(String.valueOf(path), BASE + "RessourceDefaultT8/media_image-404.png", location.url());
            assertTrue(ResourceAccess.headers(location, TOKEN).isEmpty());
        }
    }

    @Test
    public void noTokenNoHeader() {
        final resourceLocation user = hif.locate("RessourceUser/u1/a.jpg");
        assertTrue(ResourceAccess.headers(user, null).isEmpty());
        assertTrue(ResourceAccess.headers(user, "").isEmpty());
        assertTrue(ResourceAccess.headers(user, "   ").isEmpty());
    }

    @Test
    public void theAddressFollowsTheBaseTheUserPicked() {
        final resources alpha = new resources("https://hif-alpha.example.com");
        assertEquals("https://hif-alpha.example.com/RessourceUser/u1/a.jpg", alpha.locate("RessourceUser/u1/a.jpg").url());
        assertEquals("https://hif-alpha.example.com/RessourceDefaultT8/media_image-404.png", alpha.locate(null).url());
    }

    @Test
    public void aRecordedValueCannotSendTheTokenElsewhere() {
        // an avatar path comes from the server's data: whatever it says, the request goes to HiF
        for (String hostile : new String[]{"https://evil.example/a.png", "//evil.example/a.png",
                "RessourceUser/../../x", "http://evil.example"}) {
            final resourceLocation location = hif.locate(hostile);
            assertTrue(hostile, location.url().startsWith(BASE));
            assertFalse(hostile, location.url().startsWith("https://evil"));
        }
    }

    @Test
    public void aFileNameWithASpaceIsEncodedForTheAddress() {
        // a message announced by an older client may still carry such a name; it is encoded, not broken
        assertEquals(BASE + "RessourceUser/u1/a%20b.jpg", hif.locate("RessourceUser/u1/a b.jpg").url());
    }
}
