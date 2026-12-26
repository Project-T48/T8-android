package com.project_t48.t8.res;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.fonction.ReadableText;

import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilderFactory;

/**
 * The v2 tokens (HiF INTERFACE-V2-PARTIES.md, part 1): the same colours exist in both modes, every text reads on the
 * glass at 4.5:1 whatever the frozen screen shows behind, every ambiance of the palette and every suggestion stays
 * readable once derived, and the v2 window keeps the scroll rule of §6. These tests read the files as they are; they
 * say nothing of the look on a screen.
 */
public class V2ResourcesTest {

    private static final String[] TEXTS = {"v2_text", "v2_text_secondary", "v2_error"};

    private static Path res() {
        for (String candidate : new String[]{"src/main/res", "app/src/main/res"}) {
            final Path path = new File(candidate).toPath();
            if (Files.isDirectory(path)) return path;
        }
        throw new AssertionError("res/ introuvable depuis " + new File(".").getAbsolutePath());
    }

    private static Document xml(Path file) throws Exception {
        return DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file.toFile());
    }

    private static Map<String, Integer> colors(String folder) throws Exception {
        final NodeList nodes = xml(res().resolve(folder + "/colors_v2.xml")).getElementsByTagName("color");
        final Map<String, Integer> colors = new LinkedHashMap<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            final Element color = (Element) nodes.item(i);
            colors.put(color.getAttribute("name"), parse(color.getTextContent().trim()));
        }
        return colors;
    }

    private static int parse(String hex) {
        final long value = Long.parseLong(hex.substring(1), 16);
        return hex.length() == 7 ? (int) (0xFF000000L | value) : (int) value;
    }

    private static List<Integer> array(String name) throws Exception {
        final NodeList arrays = xml(res().resolve("values/" + (name.startsWith("v2_") ? "colors_v2.xml" : "colors.xml")))
                .getElementsByTagName("array");
        for (int i = 0; i < arrays.getLength(); i++) {
            final Element array = (Element) arrays.item(i);
            if (!name.equals(array.getAttribute("name"))) continue;
            final NodeList items = array.getElementsByTagName("item");
            final List<Integer> values = new ArrayList<>();
            for (int j = 0; j < items.getLength(); j++) values.add(parse(items.item(j).getTextContent().trim()));
            return values;
        }
        throw new AssertionError(name + " absent");
    }

    /** What the eye sees of a translucent colour over an opaque one. */
    /** What {@code Look} derives the accent against: both glasses over the page and over each of its bubbles. */
    private static int[] grounds(Map<String, Integer> colors) {
        return Ambiance.grounds(colors.get("v2_glass_strong"), colors.get("v2_glass"), colors.get("v2_backdrop"), 0x66,
                colors.get("v2_wave_blue"), colors.get("v2_wave_red"), colors.get("v2_violet"),
                colors.get("v2_wave_green"));
    }

    private static int over(int color, int backdrop) {
        return ReadableText.over(color, color >>> 24, backdrop);
    }

    @Test
    public void chaqueCouleurV2ExisteDansLesDeuxModes() throws Exception {
        assertEquals(colors("values").keySet(), colors("values-night").keySet());
    }

    @Test
    public void lesTextesSontOpaques() throws Exception {
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            for (String text : TEXTS) assertEquals(folder + " " + text, 0xFF, colors.get(text) >>> 24);
        }
    }

    /**
     * What the glass of T8 lies on: the page alone, or one of its bubbles at its 40 % (design/Backdrop, the page of T9).
     * The bubbles are the worst case: a text that reads over them reads over the glows too.
     */
    private static List<Integer> pages(Map<String, Integer> colors) {
        final int page = colors.get("v2_backdrop");
        final List<Integer> pages = new ArrayList<>(List.of(page));
        for (String blob : new String[]{"v2_wave_blue", "v2_wave_red", "v2_violet", "v2_wave_green"}) {
            pages.add(ReadableText.over(colors.get(blob), 0x66, page));
        }
        return pages;
    }

    @Test
    public void lesTextesSeLisentSurLeVerreQuelleQueSoitLaPageDerriere() throws Exception {
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            for (int page : pages(colors)) {
                final int card = over(colors.get("v2_glass"), page);
                final Map<String, Integer> surfaces = Map.of(
                        "une carte", card,
                        "un message ou un bandeau", over(colors.get("v2_glass_strong"), page),
                        // a window: its glass over its veil, over the screen it froze (a page of T8)
                        "une fenêtre", over(colors.get("v2_glass_strong"), over(colors.get("v2_scrim"), page)),
                        "une micro-carte", over(colors.get("v2_micro"), card),
                        // the pills of part 2: the loading line and the version at the start, the track of the tabs,
                        // and the chosen tab on it
                        "une micro-carte sur la page", over(colors.get("v2_micro"), page),
                        "l'onglet choisi", over(colors.get("v2_glass_strong"), over(colors.get("v2_micro"), page)));
                for (String text : TEXTS) {
                    for (Map.Entry<String, Integer> surface : surfaces.entrySet()) {
                        final double contrast = ReadableText.contrast(colors.get(text), surface.getValue());
                        assertTrue(folder + " " + text + " sur " + surface.getKey() + " devant "
                                + Integer.toHexString(page) + " : " + contrast, contrast >= 4.5);
                    }
                }
            }
        }
    }

    /**
     * The name of T8 at the start, red in its glass triangle as on the owner's screen: a large bold text (28 sp), so
     * 3:1 is its threshold, over the page or any of its bubbles.
     */
    @Test
    public void leNomDeT8SeLitDansSonTriangle() throws Exception {
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            for (int page : pages(colors)) {
                final double contrast = ReadableText.contrast(colors.get("v2_name_red"),
                        over(colors.get("v2_glass_strong"), page));
                assertTrue(folder + " devant " + Integer.toHexString(page) + " : " + contrast, contrast >= 3);
            }
        }
        final String splash = read("layout/activity_splash_screen.xml");
        assertTrue(splash.contains("@style/TextAppearance.T8.V2.Display"));
        assertTrue(splash.contains("android:textColor=\"@color/v2_name_red\""));
    }

    /** The entry screens of part 2: their layouts and the activity that lays each one on the page. */
    private static final Map<String, String> ENTRY = Map.of(
            "layout/activity_splash_screen.xml", "activity/activityFirst.java",
            "layout/splash_screen_first_load.xml", "fragment/fragmentScreenFirstConnection.java",
            "layout/activity_master_server.xml", "activity/activityMasterServer.java",
            "layout/activity_new_user_panel.xml", "activity/activityCreateConnectionCompte.java");

    /**
     * The entry screens are on the page of the web, its bubbles drifting (owner, 2026-11-30: « Animées à l'entrée »),
     * under the bars; no colour, background or text style of v1 is left in them, and every field is a T9 field.
     */
    @Test
    public void lesEcransDEntreeSontSurLaPageDuWeb() throws Exception {
        final List<String> layouts = new ArrayList<>(ENTRY.keySet());
        layouts.addAll(List.of("layout/fragment_splash_screen.xml", "layout/fragment_connection.xml",
                "layout/fragment_new_compte.xml"));
        for (String layout : layouts) assertNoV1(layout);
        for (Map.Entry<String, String> screen : ENTRY.entrySet()) {
            final String java = javaText(screen.getValue());
            assertTrue(screen.getValue(), installsBackdrop(java));
            assertTrue(screen.getValue(), java.contains("protected boolean drawsBehindSystemBars()"));
            assertTrue(screen.getValue(), java.contains("SystemBars.padContent("));
        }
        // every field of the entry is dressed: one EdgeField.dress per EditText of its layout
        final Map<String, String> forms = Map.of(
                "layout/activity_master_server.xml", "activity/activityMasterServer.java",
                "layout/fragment_connection.xml", "fragment/fragmentConnectionCompte.java");
        for (Map.Entry<String, String> form : forms.entrySet()) {
            assertEquals(form.getKey(), countOf(read(form.getKey()), "<EditText"),
                    countOf(javaText(form.getValue()), "EdgeField.dress("));
        }
        final String signup = javaText("fragment/fragmentCreateCompte.java");
        assertEquals(6, countOf(read("layout/fragment_new_compte.xml"), "<EditText"));
        assertTrue(signup.contains("identifiant_edit, password_edit, verification_edit, nom_edit, date_edit,\n"
                + "                signature}"));
        assertTrue(signup.contains("EdgeField.dress(field)"));
    }

    /** No colour, background, shadow or text style of v1 left in {@code layout}. */
    private static void assertNoV1(String layout) throws IOException {
        final String text = read(layout);
        assertFalse(layout + " : couleur v1", text.contains("@color/color_") || text.contains("@color/splash_text")
                || text.contains("@color/t8_"));
        assertFalse(layout + " : fond v1", text.contains("@drawable/bg_") || text.contains("@drawable/shadow_type"));
        assertFalse(layout + " : style de texte v1", text.contains("@style/Main_label")
                || text.contains("@style/other_label") || text.contains("@style/div_message_chat")
                || text.contains("@style/Menu_label") || text.contains("@style/label_new_compte")
                || text.contains("@style/Widget.T8.Panel") || text.contains("ThemeOverlay.T8.Button"));
        assertFalse(layout + " : carte v1", text.contains("androidx.cardview.widget.CardView"));
    }

    /**
     * The main screen of part 3 (owner, 2026-11-30): four tabs at the bottom instead of the drawer, the state pill at
     * the top, over the page of the web with its bubbles still; the Fil and the Alerts in glass, nothing of v1 left.
     */
    @Test
    public void lEcranPrincipalAQuatreOngletsSurLaPageDuWeb() throws Exception {
        for (String layout : List.of("layout/activity_second_panel.xml", "layout/item_main_tab.xml",
                "layout/fragment_me.xml", "layout/item_me_entry.xml", "layout/fragment_timeline.xml",
                "layout/page_news.xml", "layout/item_news_t8.xml", "layout/item_extra_new.xml",
                "layout/fragment_alerts.xml", "layout/item_alert.xml")) {
            assertNoV1(layout);
        }
        final String host = read("layout/activity_second_panel.xml");
        assertFalse("plus de tiroir", host.contains("DrawerLayout") || host.contains("NavigationView"));
        // the fifth, the ephemeral group, shows only while the account holds one (owner, 2026-12-06)
        assertEquals("quatre onglets et celui du groupe éphémère", 5, countOf(host, "layout=\"@layout/item_main_tab\""));
        final String ephemeral = host.substring(host.indexOf("android:id=\"@+id/main_tab_ephemeral\""));
        assertTrue("l'onglet éphémère caché d'office",
                ephemeral.substring(0, ephemeral.indexOf("/>")).contains("android:visibility=\"gone\""));
        assertTrue("la pastille d'état", host.contains("android:id=\"@+id/main_state\""));
        assertFalse(Files.exists(res().resolve("menu/drawer_menu.xml")));
        assertFalse(Files.exists(res().resolve("layout/header_menu.xml")));
        final String java = javaText("activity/activitySecond.java");
        assertTrue("la page du web derrière l'écran", installsBackdrop(java));
        assertTrue(java.contains("SystemBars.padContent(root, root, findViewById(R.id.main_tabs))"));
        assertFalse("les erreurs vont aux alertes", java.contains("InfoBannerController"));
    }

    /**
     * The list of groups of part 4 (owner, 2026-11-30: « Pastilles en haut + capsule », « Carte unique + menu ⋯ »): the
     * search capsule, the five lists as pills at the top, one glass card per group with « ⋯ » for its actions, the tags
     * as chips, the requests as cards; nothing of v1 left.
     */
    @Test
    public void laListeDesGroupesEstEnCartesSousDesPastilles() throws Exception {
        for (String layout : List.of("layout/fragment_groups.xml", "layout/fragment_group_list.xml",
                "layout/item_group.xml", "layout/item_tag_group.xml", "layout/item_request_private_group.xml")) {
            assertNoV1(layout);
        }
        assertFalse("le nom trompeur est parti", Files.exists(res().resolve("layout/fragment_search_group.xml")));
        final String list = read("layout/fragment_groups.xml");
        assertFalse("plus de bouton rond", list.contains("FloatingActionButton"));
        assertTrue("la capsule, puis les pastilles, puis les pages", list.indexOf("@+id/groups_search")
                < list.indexOf("@+id/groups_tabs") && list.indexOf("@+id/groups_tabs") < list.indexOf("@+id/groups_pager"));
        final String card = read("layout/item_group.xml");
        assertTrue(card.contains("android:id=\"@+id/group_more\""));
        assertFalse("plus de boutons sur la carte", card.contains("ButtonPurge") || card.contains("buttonRemove"));
        final String java = javaText("fragment/fragmentGroup.java");
        assertTrue(java.contains("PillTabs.dress(tabLayout)"));
        assertFalse("des pastilles sans icône", java.contains("setIcon("));
        assertTrue("les actions dans un panneau du bas", javaText("adapter/GroupRowHolder.java").contains("WaveWindow.sheet("));
    }

    /**
     * The public sheet of part 4 (owner, 2026-11-30: « Grande fenêtre à vague »): a wave window with the avatar on the
     * wave and the pages as pills, no PopupWindow nor dots; each page scrolls inside itself, nothing of v1 left.
     */
    @Test
    public void laFicheEstUneGrandeFenetreAVague() throws Exception {
        for (String layout : List.of("layout/content_public_sheet.xml", "layout/item_public_user.xml",
                "layout/item_public_group.xml", "layout/item_public_message.xml")) {
            assertNoV1(layout);
        }
        assertFalse(Files.exists(res().resolve("layout/popup_descriptif_group_user.xml")));
        for (String page : List.of("layout/item_public_user.xml", "layout/item_public_group.xml",
                "layout/item_public_message.xml")) {
            assertTrue(page + " défile en elle-même", read(page).contains("<androidx.core.widget.NestedScrollView"));
        }
        final String dialog = javaText("fonction/fonctionT8Dialog.java");
        final int start = dialog.indexOf("public void dialogInfoPublic(");
        final String sheet = dialog.substring(start, dialog.indexOf("public void actionReport(", start));
        assertTrue(sheet.contains("WaveWindow.create(context)"));
        assertTrue("l'avatar dans la vague", sheet.contains(".portrait("));
        assertTrue(sheet.contains("PillTabs.dress(tabLayout)"));
        assertFalse("plus de PopupWindow", sheet.contains("new PopupWindow("));
        assertFalse("plus de points", sheet.contains("createDot("));
    }

    /**
     * The creation of a group and the serverless group of part 4 (owner, 2026-11-30: « Cartes + pastilles »): the form in
     * glass cards, the type as pills instead of the list, every field a T9 field, the boxes as chips; nothing of v1 left.
     */
    @Test
    public void laCreationEstEnCartesEtEnPastilles() throws Exception {
        for (String layout : List.of("layout/fragment_new_group.xml", "layout/fragment_mesh.xml",
                "layout/item_mesh_row.xml")) {
            assertNoV1(layout);
        }
        final String form = read("layout/fragment_new_group.xml");
        assertFalse("plus de liste déroulante", form.contains("<Spinner"));
        assertTrue("le type en pastilles", form.contains("android:id=\"@+id/group_type_tabs\""));
        assertFalse(Files.exists(res().resolve("layout/item_spiner.xml")));
        final String java = javaText("newgroup/NewGroupFragment.java");
        assertEquals("chaque champ est un champ T9", countOf(form, "<EditText"), countOf(java, "EdgeField.dress("));
        assertEquals("chaque case est une puce", countOf(form, "<CheckBox"),
                countOf(java.substring(java.indexOf("new android.widget.CompoundButton[]{"),
                        java.indexOf("}) {", java.indexOf("new android.widget.CompoundButton[]{"))), "screen."));
        assertTrue(javaText("newgroup/GroupTypePills.java").contains("PillTabs.dress(tabs)"));
        assertTrue(installsBackdrop(javaText("identity/activityServerAction.java")));
    }

    /**
     * The two screens of part 4 that were built in code (the search of groups, the other instances) have a layout of
     * their own on the page of the web; their rows are glass (GlassViews), none of the v1 helpers draws them.
     */
    @Test
    public void laRechercheEtLesInstancesOntLeurMiseEnPage() throws Exception {
        for (String layout : List.of("layout/activity_group_search.xml", "layout/activity_instance_content.xml",
                "layout/item_choice.xml")) {
            assertNoV1(layout);
        }
        final Map<String, String> screens = Map.of(
                "groupsearch/activityGroupSearch.java", "R.layout.activity_group_search",
                "instances/activityInstanceContent.java", "R.layout.activity_instance_content");
        for (Map.Entry<String, String> screen : screens.entrySet()) {
            final String java = javaText(screen.getKey());
            assertTrue(screen.getKey(), java.contains("setContentView(" + screen.getValue() + ")"));
            assertTrue(screen.getKey(), installsBackdrop(java));
            assertFalse(screen.getKey() + " : plus de page v1", java.contains("SurveyViews.page(")
                    || java.contains("SurveyViews.button(") || java.contains("SurveyViews.quietButton(")
                    || java.contains("SurveyViews.heading(") || java.contains("SurveyViews.text("));
            assertTrue(screen.getKey(), java.contains("EdgeField.dress("));
        }
    }

    /**
     * The message lines of part 5 (owner, 2026-12-01: « Bulle de verre + pastilles »): no v1 left, the author, the hour
     * and the points in pills inside the bubble, no avatar on one's own side, the glass laid by Look.
     */
    @Test
    public void lesMessagesSontDesBullesDeVerreAPastilles() throws Exception {
        for (String layout : List.of("layout/item_message_in.xml", "layout/item_message_out.xml",
                "layout/progress_bar_add_first.xml")) {
            assertNoV1(layout);
        }
        for (String side : List.of("in", "out")) {
            final String layout = read("layout/item_message_" + side + ".xml");
            final int bubble = layout.indexOf("android:id=\"@+id/message_bubble\"");
            for (String pill : List.of("message_author", "message_info", "message_points")) {
                final int at = layout.indexOf("android:id=\"@+id/" + pill + "\"");
                assertTrue(side + " " + pill + " dans la bulle", at > bubble && bubble > 0);
                assertTrue(side + " " + pill, layout.indexOf("Widget.T8.V2.MetaPill", at) > at);
            }
            assertFalse(side + " : plus de fond écrit dans le layout", layout.contains("android:background="));
        }
        final String out = read("layout/item_message_out.xml");
        final int avatar = out.indexOf("android:id=\"@+id/message_avatar\"");
        assertTrue("pas d'avatar de son côté", out.indexOf("android:visibility=\"gone\"", avatar) > avatar
                && out.indexOf("android:visibility=\"gone\"", avatar) < out.indexOf("message_bubble", avatar));
        final String row = javaText("adapterFragment/MessageRowHolder.java");
        assertTrue(row.contains("look.bubble(mine)"));
        assertTrue(row.contains("if (mine) MessageRowRules.showAvatar(session, avatarView, idUser, true, View.GONE);"));
        assertFalse("l'ancienne teinte d'accent est partie", row.contains("tintBubble"));
        assertTrue(javaText("chat/ChatController.java").contains("typingBar.setBackground("));
        assertFalse(javaText("fonction/TypingIndicatorView.java").contains("R.color."));
    }

    /**
     * The input of part 5 (owner, 2026-12-01: « +, champ, envoi seulement »): one capsule holding « + », the field and
     * the send button; the separate row of gallery / camera / + is gone from the discussion, and « + » opens one window
     * of tiles with the gallery, the camera and the complex contents.
     */
    @Test
    public void laSaisieEstUneCapsuleAvecPlusEtEnvoi() throws Exception {
        for (String layout : List.of("layout/send_message_div.xml", "layout/fragment_list_message.xml")) {
            assertNoV1(layout);
        }
        final String capsule = read("layout/send_message_div.xml");
        final int box = capsule.indexOf("android:id=\"@+id/composer_capsule\"");
        final int add = capsule.indexOf("android:id=\"@+id/add_content\"");
        final int field = capsule.indexOf("android:id=\"@+id/message_user\"");
        final int send = capsule.indexOf("android:id=\"@+id/send_message\"");
        assertTrue("+, champ, envoi, dans cet ordre, dans la capsule", box > 0 && box < add && add < field && field < send);
        final String panel = read("layout/fragment_list_message.xml");
        assertFalse("plus de rangée séparée", panel.contains("include_media_list"));
        assertFalse(panel.contains("android:background="));
        final String attach = javaText("chat/AttachmentComposer.java");
        assertTrue(attach.contains("addContent.setOnClickListener(view -> askAttachment());"));
        for (String tile : List.of("R.string.attach_gallery", "R.string.attach_camera", "R.string.attach_survey",
                "R.string.attach_event", "R.string.attach_location")) {
            assertTrue(tile, attach.contains(tile));
        }
        assertFalse(attach.contains("add_media_content_by_"));
        assertTrue(javaText("chat/ChatComposer.java").contains("ComposerCapsule.dress(rootInclude, true);"));
        assertTrue(javaText("adapter/publicinfo/PublicInfoMessageHolder.java")
                .contains("ComposerCapsule.dress(views.includeInDialog.getRoot(), false);"));
    }

    /**
     * The contents of a message in part 5: the media line is one bubble of glass as the text lines; a media is a frame
     * of glass without shadow (no CardView), chosen in the gallery by the ambiance, its page marks in the ambiance.
     */
    @Test
    public void lesMediasSontDansDesCadresDeVerre() throws Exception {
        for (String layout : List.of("layout/item_message_group_media_content.xml", "layout/item_media_tile.xml",
                "layout/item_media_video.xml")) {
            assertNoV1(layout);
        }
        final String row = read("layout/item_message_group_media_content.xml");
        final int bubble = row.indexOf("android:id=\"@+id/media_message_bubble\"");
        for (String inside : List.of("layout_text_media_content", "recyclerView_creator_for_media_content",
                "txtInfo_creator_for_media_content", "text_number_friend_for_media_content")) {
            assertTrue(inside + " dans la bulle", row.indexOf("android:id=\"@+id/" + inside + "\"") > bubble && bubble > 0);
        }
        final String holder = javaText("adapterFragment/MediaMessageHolder.java");
        assertTrue(holder.contains("setBackground(look.bubble(mine))"));
        assertFalse(holder.contains("R.color.color_"));
        final String tile = javaText("adapter/MediaTileHolder.java");
        assertTrue(tile.contains("look.frame(radiusPx, chosen)"));
        assertFalse(tile.contains("CardView") || tile.contains("setCardElevation"));
        final String picker = javaText("adapter/adapterPicker.java");
        assertTrue(picker.contains("holder.showChosen(pickerItem.isSelected());"));
        assertFalse(picker.contains("R.color.color_"));
    }

    /**
     * The previews and the attachments of part 5 (owner, 2026-12-01): the photo or video just taken and an image of the
     * discussion open in wave windows (no PopupWindow, no dialog of their own); an attachment not sent yet has its ✕
     * and its sending shows as a ring.
     */
    @Test
    public void lesApercusSontDesFenetresAVagueEtLesPiecesJointesOntLeurCroix() throws Exception {
        for (String layout : List.of("layout/content_block_display_photo_camera_release.xml",
                "layout/content_block_display_video_camera_release.xml", "layout/popup_chat_media_content.xml")) {
            assertNoV1(layout);
            assertFalse(layout + " : les actions sont celles de la fenêtre", read(layout).contains("<Button")
                    || read(layout).contains("<ImageButton"));
        }
        final String dialogs = javaText("fonction/fonctionT8Dialog.java");
        for (String action : List.of("R.string.camera_send_now", "R.string.camera_attach", "R.string.camera_discard")) {
            assertEquals(action, 2, countOf(dialogs, "window.action(" + action));
        }
        final String popup = javaText("chat/MediaPreviewPopup.java");
        assertTrue(popup.contains("WaveWindow.create(ctx)"));
        assertFalse(popup.contains("PopupWindow"));
        final String tile = read("layout/item_media_tile.xml");
        assertTrue(tile.contains("android:id=\"@+id/media_remove\""));
        assertTrue(tile.contains("@drawable/progress_ring"));
        assertTrue(javaText("adapter/adapterSendMediaContent.java").contains("holder.removable("));
        assertTrue(javaText("chat/AttachmentComposer.java").contains("tiles.setOnRemove(this::withdraw);"));
    }

    /**
     * The gallery and the camera of part 5 (owner, 2026-12-01): the gallery a sheet of glass from the bottom with its
     * title pill and « Fermer », square tiles without names; the camera's controls as micro-cards on the image, the
     * pills Photo / Vidéo instead of the button that switched the mode.
     */
    @Test
    public void laGalerieEstUnPanneauDuBasEtLaCameraADesMicroCartes() throws Exception {
        for (String layout : List.of("layout/include_picker_media_content.xml", "layout/include_camera_interne.xml")) {
            assertNoV1(layout);
        }
        final String gallery = read("layout/include_picker_media_content.xml");
        for (String id : List.of("picker_scrim", "picker_sheet", "picker_title", "mediaContentView", "close_picker")) {
            assertTrue(id, gallery.contains("android:id=\"@+id/" + id + "\""));
        }
        assertTrue(javaText("fonction/fonctionModificationInterface.java")
                .contains("com.project_t48.t8.chat.PickerSheet.dress(root);"));
        final String picker = javaText("adapter/adapterPicker.java");
        assertFalse("plus de nom sous les tuiles", picker.contains(".titled("));
        assertTrue(picker.contains("squareSide(parent)"));
        final String camera = read("layout/include_camera_interne.xml");
        assertFalse(camera.contains("other_media_button"));
        assertFalse("les icônes sont des images, plus des fonds", camera.contains("android:background=\"@drawable/"));
        for (String id : List.of("camera_mode_photo", "camera_mode_video", "selected_media_button", "action_text")) {
            assertTrue(id, camera.contains("android:id=\"@+id/" + id + "\""));
        }
        final String wiring = javaText("fonction/fonctionModificationInterface.java");
        assertTrue(wiring.contains("CameraControls.dress(controls, displayNoImageMedia);"));
        assertFalse(wiring.contains("other_media_flash.setBackground(") || wiring.contains("MainAction.setBackground("));
    }

    /**
     * The serverless discussion of part 5 (the decisions of the discussion applied to it): its group in a glass card,
     * its actions as micro-cards, its messages as bubbles of glass, the input capsule — with « + » since 2026-12-13
     * (a photo or a sound from phone to phone).
     */
    @Test
    public void laDiscussionSansServeurALesBullesEtLaCapsule() throws Exception {
        assertNoV1("layout/fragment_mesh_chat.xml");
        assertNoV1("layout/item_mesh_message.xml");
        assertTrue(read("layout/fragment_mesh_chat.xml").contains("layout=\"@layout/send_message_div\""));
        final String mesh = javaText("mesh/MeshChatFragment.java");
        assertTrue(mesh.contains("ComposerCapsule.dress(view.findViewById(R.id.mesh_chat_composer), true);"));
        assertTrue(mesh.contains("Look.of(bubble.getContext()).bubble(mine)"));
        // « Invitations » (owner, 2026-12-07) joins Inviter, Nommer, Retirer and Fermer
        assertEquals("quatre actions en micro-cartes", 4, countOf(mesh, "ActionButton.dress("));
    }

    /**
     * The motion of part 5 (BULLE-V2 C6, G6): the head says the connection by its ring instead of the notices, a tap on
     * a cut head says « Flux coupé » instead of a silent tremble, the spring replaces the rebound computed by hand, and a
     * group opens with a short fade instead of the circle.
     */
    @Test
    public void laTeteDitLaConnexionEtLaBulleBougeEnRessort() throws Exception {
        final String bubble = javaText("bubble/bubbleMainChat.java");
        for (String gone : List.of("shake()", "bounceValue", "animateX(", "IntUnaryOperator")) {
            assertFalse(gone, bubble.contains(gone));
        }
        assertTrue(bubble.contains("head.state(blocked ? HeadState.of(true, streamState()) : HeadState.CONNECTED);"));
        assertTrue(bubble.contains("SpringCurve.at("));
        assertTrue(bubble.contains("R.string.bubble_stream_cut"));
        final String head = javaText("bubble/BubbleHead.java");
        assertTrue(head.contains("look.dashedRing(look.color(R.color.v2_error_edge))"));
        assertTrue(head.contains("Motion.animationsEnabled()"));
        final String chat = javaText("chat/ChatController.java");
        assertFalse(chat.contains("playCircleAnimation"));
        assertTrue(chat.contains("R.integer.motion_short"));
    }

    /**
     * The departures of part 5 (BULLE-V2 C7, owner Q2: « les départs deviennent des lignes du fil »): a line of the
     * feed of the group, drawn as a centred micro-card, never counted as a message.
     */
    @Test
    public void unDepartEstUneLigneDuFil() throws Exception {
        assertNoV1("layout/item_feed_line.xml");
        final String list = javaText("adapter/MessageListAdapter.java");
        assertTrue(list.contains("if (com.project_t48.t8.chat.FeedLines.isLine(message)) return RowType.LINE.ordinal();"));
        assertTrue(list.contains("R.layout.item_feed_line"));
        assertTrue(javaText("service/serviceGroup.java").contains("view.memberLeft(idGroup, idUser);"));
        assertTrue(javaText("adapterFragment/FeedLineHolder.java").contains("Look.of(v.getContext()).micro(true)"));
        assertTrue(javaText("adapter/publicinfo/PublicInfoGroupHolder.java").contains("!com.project_t48.t8.chat.FeedLines.isLine(message)"));
        assertTrue(javaText("adapterFragment/MessageRowHolder.java").contains("!com.project_t48.t8.chat.FeedLines.isLine(previous)"));
    }

    /**
     * The counters of part 5 (BULLE-V2 C7, owner Q2): the list of notifications of the bubble and its pastille are gone;
     * a group counts its messages not read on its pill, with a typing dot, and the closed head shows the total.
     */
    @Test
    public void laBulleCompteSurSesPastillesSansListeDeNotifications() throws Exception {
        final String widget = read("layout/custom_widget.xml");
        for (String gone : List.of("layout_notification", "LinearViewNotification", "nbNotification",
                "ListViewNotification", "bg_bar_overlay", "bg_panel_overlay", "shadow_type3", "triangle_type1")) {
            assertFalse(gone, widget.contains(gone));
        }
        assertTrue(widget.contains("android:id=\"@+id/bubble_unread\""));
        final String pill = read("layout/item_group_message.xml");
        assertTrue(pill.contains("android:id=\"@+id/unread_item_service\""));
        assertTrue(pill.contains("android:id=\"@+id/typing_item_service\""));
        final String service = javaText("service/serviceGroup.java");
        assertFalse(service.contains("displayNotificationToCenterPanel"));
        assertEquals("un nouveau message et une modification comptent", 2, countOf(service, "bubble.countUnread(idGroup)"));
        final String tabs = javaText("adapter/adapterViewPagerGroupMessage.java");
        assertTrue(tabs.contains("ChatState.murmurs().addListener(typingListener)"));
        assertTrue(tabs.contains("ChatState.murmurs().removeListener(typingListener)"));
        assertTrue(javaText("bubble/bubbleMainChat.java").contains("pane.tabs.reading(expanded && shown);"));
        assertTrue(javaText("instances/FavouriteChat.java").contains("list.countUnread(message.getIdGroup());"));
        for (String gone : List.of("adapter/adapterNotificationWs.java", "model/modelNotificationWs.java")) {
            assertFalse(gone, new java.io.File("src/main/java/com/project_t48/t8/" + gone).exists()
                    || new java.io.File("app/src/main/java/com/project_t48/t8/" + gone).exists());
        }
    }

    /**
     * The bubble of part 5 (owner, 2026-12-01; BULLE-V2 Q3, C1, C10): the head holds the logo of the instance shown,
     * ringed by the ambiance; the opened bubble has the veil of the ambiance instead of the full dimming, a panel of
     * glass, « Fermer », the groups as pills (the one shown chosen) and the servers as round micro-cards; the target is
     * bordered by the error colour.
     */
    @Test
    public void laBulleALeLogoDeLInstanceEtSesGroupesEnPastilles() throws Exception {
        for (String layout : List.of("layout/item_group_message.xml", "layout/custom_widget_remove.xml",
                "layout/bubble_server_pane.xml")) {
            assertNoV1(layout);
        }
        final String widget = read("layout/custom_widget.xml");
        assertTrue(widget.contains("android:id=\"@+id/bubble_close\""));
        final int panel = widget.indexOf("android:id=\"@+id/LinearViewService\"");
        final int column = widget.indexOf("android:id=\"@+id/serverColumnScroll\"");
        assertFalse("le panneau est du verre posé par le code", widget.substring(panel, column).contains("android:background="));
        final int tabs = widget.indexOf("android:id=\"@+id/tabService\"");
        assertFalse(widget.substring(tabs, widget.indexOf("/>", tabs)).contains("android:background="));
        final String bubble = javaText("bubble/bubbleMainChat.java");
        assertFalse("le voile remplace l'assombrissement", bubble.contains("FLAG_DIM_BEHIND"));
        assertTrue(bubble.contains("widget.setBackground(com.project_t48.t8.design.Look.of(context).veil());"));
        assertTrue(bubble.contains("head.showInstance(main ? MainOrigin.address() : key, main);"));
        assertFalse(bubble.contains("bg_bar_overlay"));
        assertTrue(javaText("bubble/BubbleHead.java").contains("InstanceProfiles.of(address).logoUrl()"));
        assertTrue(javaText("adapter/adapterViewPagerGroupMessage.java").contains("look.chosenPill() : look.micro(true)"));
        assertEquals(2, countOf(javaText("service/serviceGroup.java"), "bubble.flashAuthor(image)"));
        assertTrue(javaText("bubble/bubbleRemoveChat.java").contains("look.closingTarget()"));
    }

    /**
     * One's own bubble is touched by the ambiance more than a chosen card; the text of the mode still reads on it at
     * 4.5:1, for the 48 colours of today and the 4 proposals, in both modes.
     */
    @Test
    public void leTexteSeLitSurLaBulleTeinteeDeChaqueAmbiance() throws Exception {
        final List<Integer> chosen = new ArrayList<>(array("array_color_accent"));
        chosen.addAll(array("v2_ambiance_suggestions"));
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            final boolean dark = folder.equals("values-night");
            final int glass = over(colors.get("v2_glass"), colors.get("v2_backdrop"));
            for (int color : chosen) {
                final Ambiance.Tokens tokens = Ambiance.derive(color, grounds(colors), dark);
                final int bubble = over(Ambiance.bubbleTint(tokens.accent(), dark), glass);
                assertTrue(Ambiance.bubbleTint(tokens.accent(), dark) >>> 24 > tokens.glassTint() >>> 24);
                for (String text : new String[]{"v2_text", "v2_text_secondary"}) {
                    final double contrast = ReadableText.contrast(colors.get(text), bubble);
                    assertTrue(folder + " " + text + " sur " + Integer.toHexString(color) + " : " + contrast,
                            contrast >= 4.5);
                }
            }
        }
    }

    /** The tokens of T8 are those of the T9 design system of the web (vaadinUi tokens.css), where they read. */
    @Test
    public void lesJetonsSontCeuxDeT9() throws Exception {
        final Map<String, Integer> light = colors("values");
        final Map<String, Integer> dark = colors("values-night");
        assertEquals(0xFFF8FAFC, (int) light.get("v2_backdrop"));
        assertEquals(0xFF090B11, (int) dark.get("v2_backdrop"));
        assertEquals(0xFF0F172A, (int) light.get("v2_text"));
        assertEquals(0xFFF3F4F6, (int) dark.get("v2_text"));
        assertEquals("accent T9 clair (cobalt)", 0xFF2563EB, (int) light.get("v2_accent_default"));
        assertEquals("accent T9 sombre (turquoise)", 0xFF1ABC9C, (int) dark.get("v2_accent_default"));
        final String dimens = read("values/dimens_v2.xml");
        assertTrue(dimens.contains("name=\"v2_radius_window\">16dp"));
        assertTrue(dimens.contains("name=\"v2_radius_card\">12dp"));
        assertTrue(dimens.contains("name=\"v2_radius_micro\">8dp"));
    }

    @Test
    public void chaqueAmbianceResteLisibleSurLeVerre() throws Exception {
        final List<Integer> chosen = new ArrayList<>(array("array_color_accent"));
        chosen.addAll(array("v2_ambiance_suggestions"));
        assertEquals("48 couleurs et 4 propositions", 52, chosen.size());
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            final int[] grounds = grounds(colors);
            final boolean dark = folder.equals("values-night");
            for (int color : chosen) {
                final Ambiance.Tokens tokens = Ambiance.derive(color, grounds, dark);
                for (int ground : grounds) {
                    final double contrast = ReadableText.contrast(tokens.accent(), ground);
                    assertTrue(folder + " " + Integer.toHexString(color) + " sur " + Integer.toHexString(ground) + " : "
                            + contrast, contrast >= Ambiance.ACCENT_CONTRAST);
                }
                // the knob of a switch turned on, drawn on the accent
                assertTrue(ReadableText.contrast(tokens.onAccent(), tokens.accent()) >= 4.5);
            }
        }
    }

    @Test
    public void lAmbreDesPlanchesRestePurEnSombre() throws Exception {
        final Map<String, Integer> night = colors("values-night");
        assertEquals(0xFFF2A541, Ambiance.derive(0xFFF2A541, grounds(night), true).accent());
    }

    /** The bubbles of the page move the colours at the limit only: the accents of T9 stay those of the web. */
    @Test
    public void lesAccentsDeT9RestentCeuxDuWeb() throws Exception {
        for (String folder : new String[]{"values", "values-night"}) {
            final Map<String, Integer> colors = colors(folder);
            final int accent = colors.get("v2_accent_default");
            assertEquals(folder, accent,
                    Ambiance.derive(accent, grounds(colors), folder.equals("values-night")).accent());
        }
    }

    // ---- the v2 window (rule §6 of INTERFACE-V2-PARTIES.md) ----

    /** The file's text, its line ends as LF: a copy made with core.autocrlf (git archive on Windows) has CRLF. */
    private static String read(String relative) throws IOException {
        return new String(Files.readAllBytes(res().resolve(relative)), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    @Test
    public void seulLeContenuDeLaFenetreDefileEtSaHauteurEstBornee() throws Exception {
        final Document window = xml(res().resolve("layout/window_wave.xml"));
        final NodeList scrolls = window.getElementsByTagName("androidx.core.widget.NestedScrollView");
        assertEquals("une seule zone qui défile", 1, scrolls.getLength());
        final Element scroll = (Element) scrolls.item(0);
        assertEquals("true", scroll.getAttribute("app:layout_constrainedHeight"));
        assertEquals("wrap_content", scroll.getAttribute("android:layout_height"));
        assertEquals("sa barre se voit", "vertical", scroll.getAttribute("android:scrollbars"));
        assertEquals("false", scroll.getAttribute("android:fadeScrollbars"));
        // the wave above, the actions below: outside the scroll view, always in view
        assertEquals("@+id/wave_head", scroll.getAttribute("app:layout_constraintTop_toBottomOf"));
        assertEquals("@+id/wave_actions", scroll.getAttribute("app:layout_constraintBottom_toTopOf"));
        final String text = read("layout/window_wave.xml");
        assertTrue("les actions sont déclarées hors de la zone qui défile",
                text.indexOf("android:id=\"@+id/wave_actions\"") > text.indexOf("</androidx.core.widget.NestedScrollView>"));
        assertTrue("la vague aussi",
                text.indexOf("android:id=\"@+id/wave_head\"") < text.indexOf("<androidx.core.widget.NestedScrollView"));
    }

    @Test
    public void lesContenusDesFenetresNePortentPlusDeBoutons() throws Exception {
        for (String layout : new String[]{"content_block_text", "content_block_back",
                "content_block_timer", "content_block_list_error"}) {
            final String text = read("layout/" + layout + ".xml");
            assertFalse(layout + " : les réponses sont les actions de la fenêtre", text.contains("<Button"));
            assertFalse(layout + " : la fenêtre défile seule", text.contains("ScrollView"));
        }
        assertFalse("l'ancien cadre est retiré", Files.exists(res().resolve("layout/popup_type.xml")));
    }

    /**
     * Every list of choices is a bottom panel (« Options menu » of the boards): a list of an AlertDialog had neither the
     * glass, nor the wave, nor the destructive colour.
     */
    @Test
    public void lesMenusDeChoixSontDesPanneauxDuBas() throws Exception {
        final Path java = res().getParent().resolve("java");
        final List<String> found = new ArrayList<>();
        try (java.util.stream.Stream<Path> walk = Files.walk(java)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                if (text.contains(".setItems(") || text.contains(".setSingleChoiceItems(")
                        || text.contains(".setMultiChoiceItems(")) {
                    found.add(file.getFileName().toString());
                }
            }
        }
        assertTrue("listes de choix hors du panneau du bas (WaveWindow.sheet) : " + found, found.isEmpty());
    }

    /** A tile of a menu of actions is a touch target at least, and its icons exist. */
    @Test
    public void lesTuilesSontDesCiblesEtLeursIconesExistent() throws Exception {
        final String dimens = read("values/dimens_v2.xml");
        final java.util.regex.Matcher tile = java.util.regex.Pattern
                .compile("name=\"v2_tile\">([0-9]+)dp").matcher(dimens);
        final java.util.regex.Matcher touch = java.util.regex.Pattern
                .compile("name=\"v2_touch\">([0-9]+)dp").matcher(dimens);
        assertTrue(tile.find() && touch.find());
        assertTrue("une tuile au moins aussi haute qu'une cible", Integer.parseInt(tile.group(1)) >= Integer.parseInt(touch.group(1)));
        for (String icon : new String[]{"poll", "event", "location_on"}) {
            assertTrue(icon, Files.exists(res().resolve("drawable/" + icon + ".xml")));
        }
    }

    // ---- the windows (part 1, piece 4) ----

    /**
     * The windows still built by hand, with the reason. None left: the report window was the last, made a wave window
     * with part 9 (INTERFACE-V2-PARTIES.md §15).
     */
    private static final Map<String, Integer> OWN_WINDOWS = Map.of();

    @Test
    public void chaqueFenetreEstUneFenetreAVague() throws Exception {
        final java.util.regex.Pattern builder = java.util.regex.Pattern.compile(
                "new\\s+(?:[\\w.]*\\.)?(?:MaterialAlertDialogBuilder|AlertDialog\\.Builder)\\s*\\(");
        final Path sources = res().getParent().resolve("java");
        final List<String> found = new ArrayList<>();
        try (java.util.stream.Stream<Path> walk = Files.walk(sources)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                final java.util.regex.Matcher matcher = builder.matcher(text);
                int count = 0;
                while (matcher.find()) count++;
                final String name = file.getFileName().toString();
                if (count != OWN_WINDOWS.getOrDefault(name, 0)) found.add(name + " (" + count + ")");
            }
        }
        assertTrue("fenêtres hors de WaveWindow (ou une fenêtre laissée à sa partie a changé) : " + found,
                found.isEmpty());
    }

    // ---- the short message and the state banner (part 1, piece 3) ----

    /**
     * Files allowed to show a short message of their own, with the reason. AppMigration keeps its {@code Toast} while a
     * change of another hand waits, uncommitted, in that file: it moves to the short message once that change is settled.
     */
    private static final Map<String, String> OWN_SHORT_MESSAGE = Map.of(
            "fonctionSnackBarService.java", "le message court lui-même",
            "AppMigration.java", "une modification d'une autre main y attend, non commitée");

    @Test
    public void unSeulMessageCourtPourToutT8() throws Exception {
        final Path java = res().getParent().resolve("java");
        final List<String> found = new ArrayList<>();
        try (java.util.stream.Stream<Path> walk = Files.walk(java)) {
            for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(".java"))::iterator) {
                final String name = file.getFileName().toString();
                if (OWN_SHORT_MESSAGE.containsKey(name)) continue;
                final String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                if (text.contains("Toast.makeText(") || text.contains("new Toast(") || text.contains("Snackbar.make(")) {
                    found.add(name);
                }
            }
        }
        assertTrue("messages courts hors de fonctionSnackBarService : " + found, found.isEmpty());
        // part 10 (owner, 2026-12-06: « Bulle seulement »): no Toast any more, even as the last way out
        assertFalse("plus de Toast", javaText("fonction/fonctionSnackBarService.java").contains("Toast.makeText("));
        assertTrue("le message court prend le verre v2 dans l'écran et par-dessus les autres applications",
                countOf(javaText("fonction/fonctionSnackBarService.java"), "Notice.dress(") == 2);
    }

    /** Every kind of the state banner has an icon that exists, and the list of groups uses it. */
    @Test
    public void leBandeauDEtatEstUniqueEtSesIconesExistent() throws Exception {
        final String banner = javaText("design/StateBanner.java");
        for (String kind : new String[]{"LOADING", "EMPTY", "ERROR", "PENDING", "MAINTENANCE", "HIDDEN"}) {
            assertTrue(kind, banner.contains(kind + "("));
        }
        final java.util.regex.Matcher icons = java.util.regex.Pattern.compile("R\\.drawable\\.([a-z_0-9]+)").matcher(banner);
        int count = 0;
        while (icons.find()) {
            count++;
            assertTrue(icons.group(1), Files.exists(res().resolve("drawable/" + icons.group(1) + ".xml")));
        }
        assertEquals("une icône par sorte, sauf le chargement qui tourne", 5, count);
        final String list = read("layout/fragment_group_list.xml");
        assertTrue("le bandeau des groupes signalés est le bandeau d'état",
                list.contains("<com.project_t48.t8.design.StateBanner"));
    }

    /** The source's text, its line ends as LF (see {@link #read}). */
    private static String javaText(String relative) throws IOException {
        return new String(Files.readAllBytes(res().getParent().resolve("java/com/project_t48/t8/" + relative)),
                StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static int countOf(String text, String part) {
        int count = 0;
        for (int at = text.indexOf(part); at >= 0; at = text.indexOf(part, at + part.length())) count++;
        return count;
    }

    @Test
    public void laFenetreV2FondEnEntierEtSonVoileNAssombritPasDeuxFois() throws Exception {
        final String themes = read("values/themes_v2.xml");
        assertTrue(themes.contains("<item name=\"android:backgroundDimEnabled\">false</item>"));
        assertTrue(themes.contains("@style/WindowAnimation.V2.Fade"));
        assertNotNull(read("anim/v2_fade_in.xml"));
        assertTrue(read("anim/v2_fade_in.xml").contains("@integer/motion_short"));
        assertTrue(read("anim/v2_fade_out.xml").contains("@integer/motion_short"));
    }

    /**
     * The profile of part 6 (owner, 2026-12-01: « En-tête + pastilles », « Fenêtre à vague »): the header of « Moi »
     * shared by both screens, the pages as pills of text with the purchases pill still hidden on the first page, the
     * account in glass cards, its changes in a wave window, the reading of the 13th circle as a T9 switch that asks.
     */
    @Test
    public void leProfilALEnTeteDeMoiEtSesPagesEnPastilles() throws Exception {
        for (String layout : List.of("layout/include_user_header.xml", "layout/fragment_me.xml",
                "layout/resume_user_connected.xml", "layout/inflater_compte_user.xml",
                "layout/inflater_circle_user_.xml")) {
            assertNoV1(layout);
        }
        assertTrue(read("layout/fragment_me.xml").contains("layout=\"@layout/include_user_header\""));
        assertTrue(read("layout/resume_user_connected.xml").contains("layout=\"@layout/include_user_header\""));
        final String profile = javaText("fragment/fragmentUser.java");
        assertTrue(profile.contains("new UserHeader("));
        assertTrue(profile.contains("PillTabs.dress(views.tabLayout)"));
        assertFalse("des pastilles de texte", profile.contains("setIcon("));
        assertTrue("l'achat caché sur la première page", profile.contains("selected == 0 ? View.GONE : View.VISIBLE"));

        final String popup = javaText("profile/ModifyUserPopup.java");
        assertTrue(popup.contains("WaveWindow.create("));
        assertFalse(popup.contains("PopupWindow"));
        assertTrue(popup.contains("R.string.profile_edit_save"));
        assertFalse(Files.exists(res().resolve("layout/content_block_modif_user.xml")));
        final String account = read("layout/inflater_compte_user.xml");
        assertFalse("plus de crayon pour la lecture", account.contains("modifRead_13_circle"));
        assertTrue(account.contains("androidx.appcompat.widget.SwitchCompat"));
        assertTrue(javaText("profile/ProfileFragment.java").contains("T9Switch.dress(views.Read13Circle)"));
        final String strings = read("values/strings.xml");
        assertTrue(strings.contains("<string name=\"profile_tab_account\">Compte</string>"));
        assertTrue(strings.contains("<string name=\"profile_edit_save\">Enregistrer</string>"));
    }

    /**
     * The switch of T9 (form.css): a pill of 44 × 24 dp, a knob of 18 dp, 2 dp from the edge, white when off, readable
     * on the ambiance when on.
     */
    @Test
    public void lInterrupteurEstCeluiDeT9() throws Exception {
        final String toggle = javaText("design/T9Switch.java");
        assertTrue(toggle.contains("TRACK_WIDTH_DP = 44"));
        assertTrue(toggle.contains("TRACK_HEIGHT_DP = 24"));
        assertTrue(toggle.contains("KNOB_DP = 18"));
        assertTrue(toggle.contains("KNOB_INSET_DP = 2"));
        assertTrue(toggle.contains("knob(look.ambiance().onAccent(), density)"));
        for (String folder : List.of("values", "values-night")) {
            final Map<String, Integer> colors = colors(folder);
            for (String name : List.of("v2_switch_track", "v2_switch_track_border", "v2_switch_knob")) {
                assertTrue(folder + " : " + name, colors.containsKey(name));
            }
            assertEquals(0xFFFFFFFF, (int) colors.get("v2_switch_knob"));
        }
        assertEquals(0xFFCBD5E1, (int) colors("values").get("v2_switch_track"));
        assertEquals(0xFF94A3B8, (int) colors("values").get("v2_switch_track_border"));
    }

    /**
     * The purchases of part 6 (owner, 2026-12-01: « Une carte par cercle »): a header card « Points dépensables », one
     * glass card per circle with its name in a pill and a bar of the ambiance, items with their price in a micro-card
     * and « Acheter », pale with a lock when they cannot be bought now; nothing of v1 left.
     */
    @Test
    public void lesAchatsSontUneCarteParCercle() throws Exception {
        for (String layout : List.of("layout/inflater_purchase_circle.xml", "layout/item_purchase_circle.xml",
                "layout/item_recycler_view_no_purchase.xml")) {
            assertNoV1(layout);
        }
        assertTrue(read("layout/inflater_purchase_circle.xml").contains("@string/purchase_spendable_title"));
        assertTrue(read("layout/item_recycler_view_no_purchase.xml").contains("@drawable/lock"));
        assertTrue(Files.exists(res().resolve("drawable/lock.xml")));
        final String adapter = javaText("adapter/adapterPurchaseCircleUser.java");
        assertTrue(adapter.contains("look.card(false)"));
        assertTrue(adapter.contains("AmbianceBar.dress(row.progress)"));
        assertTrue(adapter.contains("ActionButton.dress(row.buy, WaveWindow.Kind.MAIN)"));
        // each item has its bar again, in the ambiance (owner, 2026-12-01: « la progressBar devrait revenir »)
        assertTrue(read("layout/item_recycler_view_no_purchase.xml").contains("@+id/purchase_item_progress"));
        assertEquals("la barre du cercle et celle de chaque article", 2, countOf(adapter, "AmbianceBar.dress(row.progress)"));
        final String page = javaText("profile/PurchasesFragment.java");
        assertTrue("des cartes l'une sous l'autre", page.contains("LinearLayoutManager.VERTICAL"));
        assertFalse(page.contains("playCircleAnimation"));
        assertTrue("la confirmation reste à vague", page.contains("WaveWindow.create("));
    }

    /**
     * The settings of part 6 (owner, 2026-12-01: « Cartes par section »): one glass card per section under the pill of
     * its title, every switch of T8 the switch of T9, the lists in a bottom panel with the wave, the text in a wave
     * window; nothing of v1 left in the rows.
     */
    @Test
    public void lesReglagesSontDesCartesParSectionEtLesInterrupteursCeuxDeT9() throws Exception {
        for (String layout : List.of("layout/pref_v2_row.xml", "layout/pref_v2_category.xml",
                "layout/pref_v2_seekbar.xml")) {
            assertNoV1(layout);
        }
        assertTrue(read("layout/pref_v2_category.xml").contains("android:id=\"@+id/settings_category\""));
        assertTrue(read("layout/pref_v2_row.xml").contains("@android:id/widget_frame"));
        final String settings = javaText("settings/SettingsFragment.java");
        assertTrue(settings.contains("new SettingsCards("));
        assertTrue(settings.contains("R.layout.pref_v2_row"));
        assertTrue(settings.contains("public void onDisplayPreferenceDialog("));
        assertTrue("les listes en panneau du bas", settings.contains("WaveWindow.sheet("));
        assertFalse("plus de surface v1", settings.contains("t8_surface"));
        assertTrue(settings.contains("T9Switch.dress("));
        for (String java : List.of("alerts/AlertsFragment.java", "mesh/MeshFragment.java",
                "fragment/fragmentCreateCompte.java", "profile/ProfileFragment.java")) {
            assertTrue(java + " : interrupteur de T9", javaText(java).contains("T9Switch.dress("));
        }
    }

    /**
     * The couple of the ambiance of part 6 (owner, 2026-12-01: « Propositions + personnaliser », « La palette de 48
     * couleurs »): one row with two swatches, a wave window with the T9 default and the four proposals per mode, the
     * palette of 48 in a bottom panel; the PopupWindow of the accent colour is gone.
     */
    @Test
    public void lAmbianceEstUnCoupleSombreClair() throws Exception {
        final String preferences = read("xml/preferences.xml");
        assertTrue(preferences.contains("com.project_t48.t8.settings.AmbiancePreference"));
        assertFalse(preferences.contains("AccentColorPreference"));
        for (String gone : List.of("layout/preference_accent_swatch.xml", "layout/content_block_color_picker.xml",
                "layout/item_color_picker.xml")) {
            assertFalse(gone, Files.exists(res().resolve(gone)));
        }
        assertFalse(javaText("fonction/fonctionT8Dialog.java").contains("displayPickerColor"));
        final String window = javaText("settings/AmbianceWindow.java");
        assertTrue(window.contains("WaveWindow.create("));
        assertTrue("la palette en panneau du bas", window.contains("WaveWindow.sheet("));
        assertTrue(window.contains("R.array.v2_ambiance_suggestions"));
        assertTrue(window.contains("R.array.array_color_accent"));
        assertEquals(48, array("array_color_accent").size());
        assertEquals(4, array("v2_ambiance_suggestions").size());
        final Map<String, Integer> colors = colors("values");
        assertEquals((int) colors.get("v2_accent_default"), (int) colors.get("v2_ambiance_default_light"));
        assertEquals((int) colors("values-night").get("v2_accent_default"), (int) colors.get("v2_ambiance_default_dark"));
        assertTrue(javaText("design/Look.java").contains("chosenAmbiance(dark, "));
    }

    /**
     * The map of part 7 (owner, 2026-12-01: « comme la carte du web »): a layout of its own, the pins of the ambiance,
     * the label of glass, the zoom and the attributions on the strong glass, the state banner; nothing of v1 left.
     */
    @Test
    public void laCarteEstCelleDuWeb() throws Exception {
        assertNoV1("layout/activity_map.xml");
        final String layout = read("layout/activity_map.xml");
        for (String id : List.of("map_view", "map_title", "map_status", "map_zoom", "map_choose", "map_attribution",
                "map_label")) {
            assertTrue(id, layout.contains("@+id/" + id + "\""));
        }
        final String java = javaText("map/activityMap.java");
        assertTrue(java.contains("setContentView(R.layout.activity_map)"));
        assertFalse("plus de SurveyViews", java.contains("SurveyViews"));
        assertFalse("plus de ronds", java.contains("CircleLayer"));
        assertTrue("l'épingle de l'ambiance", java.contains("MapPin.bitmap(this, Look.of(this).ambiance().accent())"));
        assertTrue(java.contains("StateBanner.Kind."));
        assertTrue("« Réessayer » après une erreur (titulaire, 2026-12-01)", java.contains("R.string.map_retry"));
        assertTrue(javaText("design/Look.java").contains("public GlassDrawable control()"));
    }

    /**
     * The events of a group of part 7 (owner, 2026-12-01: « Cartes avec la date »): a layout of its own on the page of
     * the web, one glass card per event with its date in a column, chips, the state banner; nothing of v1 left.
     */
    @Test
    public void lesEvenementsSontEnCartesAvecLaDate() throws Exception {
        assertNoV1("layout/activity_events.xml");
        final String java = javaText("event/activityEvents.java");
        assertTrue(java.contains("setContentView(R.layout.activity_events)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de carte v1", java.contains("bg_survey_card"));
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button"));
        assertTrue("la date en colonne", java.contains("EventTexts.day(") && java.contains("EventTexts.month("));
        assertTrue(java.contains("GlassViews.chips("));
        assertTrue("un événement passé est pâle", java.contains("PAST_ALPHA"));
    }

    /**
     * One event of part 7 (owner, 2026-12-01: « Cartes par section », « Comme les Demandes »): a layout of its own on
     * the page of the web, a glass card per section under its pill, the mini-map of the place, the registrants as the
     * requests of a group, the QR on white; nothing of v1 left.
     */
    @Test
    public void unEvenementEstEnCartesParSection() throws Exception {
        assertNoV1("layout/activity_event.xml");
        final String java = javaText("event/activityEvent.java");
        assertTrue(java.contains("setContentView(R.layout.activity_event)"));
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button")
                || java.contains("SurveyViews.quietButton") || java.contains("SurveyViews.heading"));
        for (String section : List.of("R.string.event_section_when", "R.string.event_section_description",
                "R.string.event_registrations_label", "R.string.event_arrival_label")) {
            assertTrue(section, java.contains("section(" + section + ")"));
        }
        assertTrue("la mini-carte du lieu", java.contains("MiniMap.showPlace("));
        assertTrue("les avatars ronds", java.contains("Look.round(avatar)"));
        assertTrue(java.contains("WaveWindow.Kind.DESTRUCTIVE"));
        assertFalse("plus le rond rouge v1", javaText("map/MiniMap.java").contains("color_Red_Light"));
    }

    /**
     * The creation of an event (owner, 2026-12-01: « Cartes + pastilles », « Fenêtre à vague », « Puces + − / + »,
     * « Panneau du bas »): a layout of its own on the page of the web, the start in a wave window, the duration in chips
     * and « − / + », the kind of private content in pills, its survey in a bottom panel; no v1 widget left.
     */
    @Test
    public void laCreationDUnEvenementEstEnCartesEtPastilles() throws Exception {
        assertNoV1("layout/activity_event_create.xml");
        final String layout = read("layout/activity_event_create.xml");
        assertFalse("plus de NumberPicker", layout.contains("NumberPicker"));
        assertTrue("les pastilles du contenu privé", layout.contains("TabLayout"));
        assertTrue("l'interrupteur T9", layout.contains("SwitchCompat"));
        final String java = javaText("event/activityEventCreate.java");
        assertTrue(java.contains("setContentView(R.layout.activity_event_create)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button")
                || java.contains("SurveyViews.quietButton") || java.contains("SurveyViews.heading"));
        assertFalse("plus de sélecteurs v1", java.contains("NumberPicker") || java.contains("RadioGroup")
                || java.contains("DatePickerDialog") || java.contains("TimePickerDialog"));
        assertTrue("la fenêtre à vague du début", java.contains("StartWindow.show("));
        assertTrue("les puces de durée", java.contains("EventRules.durationChips(") && java.contains("CheckChip.dress("));
        assertTrue("les pastilles", java.contains("PillTabs.dress("));
        assertTrue("le panneau du bas", java.contains("WaveWindow.sheet("));
        assertTrue(java.contains("T9Switch.dress(") && java.contains("MiniMap.showPlace("));
        final String window = javaText("event/StartWindow.java");
        assertTrue("dans une vague", window.contains("WaveWindow.create("));
        assertTrue("aux couleurs de l'ambiance", window.contains("look.chip("));
    }

    /**
     * The surveys of a group of part 8 (owner, 2026-12-01: « Cartes + barre des places »): a layout of its own on the
     * page of the web, one glass card per survey with the bar of its places in the ambiance and its chips, the state
     * banner; nothing of v1 left.
     */
    @Test
    public void lesEnquetesSontEnCartesAvecLaBarreDesPlaces() throws Exception {
        assertNoV1("layout/activity_surveys.xml");
        final String java = javaText("survey/activitySurveys.java");
        assertTrue(java.contains("setContentView(R.layout.activity_surveys)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de carte v1", java.contains("bg_survey_card"));
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button")
                || java.contains("SurveyViews.heading") || java.contains("SurveyViews.text("));
        assertTrue("la barre des places", java.contains("AmbianceBar.dress(") && java.contains("SurveyRules.placesProgress("));
        assertTrue(java.contains("GlassViews.chips(") && java.contains("StateBanner.Kind.EMPTY"));
        assertTrue("une enquête close est pâle", java.contains("CLOSED_ALPHA"));
    }

    /**
     * One survey of part 8 (owner, 2026-12-01: « des vrais composants graphiques à la place du texte 1 par ligne »,
     * « des include checkbox + label, radioButton + label », « Micro-cartes + pastilles », « Glisser pour classer »,
     * « Barres de l'ambiance »): a layout of its own, the marks of the options as includes of real radio buttons and
     * boxes, a ranking dragged, the results drawn; no line of text per result left.
     */
    @Test
    public void uneEnqueteADeVraisComposants() throws Exception {
        assertNoV1("layout/activity_survey.xml");
        assertNoV1("layout/item_survey_option.xml");
        assertTrue("un vrai bouton radio", read("layout/include_survey_mark_single.xml").contains("<RadioButton"));
        assertTrue("une vraie case", read("layout/include_survey_mark_multiple.xml").contains("<CheckBox"));
        assertTrue(read("layout/include_survey_mark_rank.xml").contains("@+id/survey_mark\""));
        final String rows = javaText("survey/OptionRow.java");
        for (String include : List.of("R.layout.include_survey_mark_single", "R.layout.include_survey_mark_multiple",
                "R.layout.include_survey_mark_rank")) {
            assertTrue(include, rows.contains(include));
        }
        final String screen = javaText("survey/activitySurvey.java");
        assertTrue(screen.contains("setContentView(R.layout.activity_survey)"));
        assertTrue(installsBackdrop(screen));
        // the survey itself is a panel, drawn by its screen and by its card in the chat (CONTENUS-CHAT.md, 2026-12-07)
        assertTrue(screen.contains("new SurveyPanel("));
        assertTrue("la carte du chat répond avec les mêmes composants",
                javaText("chat/cards/ChatCards.java").contains("new SurveyPanel("));
        final String java = javaText("survey/SurveyPanel.java");
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button")
                || java.contains("SurveyViews.quietButton") || java.contains("SurveyViews.heading")
                || java.contains("SurveyViews.text(") || java.contains("SurveyViews.column("));
        assertFalse("plus de RadioGroup ni de flèches d'Android", java.contains("RadioGroup")
                || java.contains("arrow_up_float") || java.contains("HorizontalScrollView"));
        assertFalse("plus de résultat en texte « Option : 3 (25 %) »", java.contains("SurveyTexts.share("));
        assertTrue("les options en includes", java.contains("OptionRow.mark("));
        assertTrue("glisser pour classer", java.contains("RankingList.of(")
                && javaText("survey/RankingList.java").contains("ItemTouchHelper"));
        assertTrue("les barres de l'ambiance", java.contains("AmbianceBar.dress(bar, leading)"));
        assertTrue("la barre graduée de T9", java.contains("new GradedBar("));
    }

    /**
     * The creation of a survey of part 8 (owner, 2026-12-01: « Tuiles à icône », « des include checkbox + label,
     * radioButton + label », « Comme les événements »): a layout of its own, the kinds in tiles, each option a row with
     * the include of its kind and its own field instead of « une option par ligne », steppers and pills; no v1 widget.
     */
    @Test
    public void laCreationDUneEnqueteEstEnTuilesEtIncludes() throws Exception {
        for (String layout : List.of("layout/activity_survey_create.xml", "layout/item_survey_question_edit.xml",
                "layout/item_survey_option_edit.xml", "layout/item_survey_type_tile.xml", "layout/include_stepper.xml")) {
            assertNoV1(layout);
        }
        final String question = read("layout/item_survey_question_edit.xml");
        assertFalse("plus de Spinner", question.contains("Spinner"));
        assertTrue("l'interrupteur T9 de la nouvelle page", question.contains("SwitchCompat"));
        assertTrue("les bornes de l'échelle en compteurs", question.contains("@layout/include_stepper"));
        assertTrue(read("layout/item_survey_option_edit.xml").contains("@+id/survey_option_mark\""));
        final String java = javaText("survey/activitySurveyCreate.java");
        assertTrue(java.contains("setContentView(R.layout.activity_survey_create)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de page v1", java.contains("SurveyViews."));
        assertFalse("plus de sélecteurs v1", java.contains("NumberPicker") || java.contains("RadioGroup")
                || java.contains("Spinner") || java.contains("bg_survey_card"));
        assertFalse("plus d'options « une par ligne »", java.contains("optionsOf(")
                || javaText("survey/SurveyRules.java").contains("optionsOf("));
        assertTrue("les options en includes", java.contains("OptionRow.mark(row, type")
                && java.contains("R.layout.item_survey_option_edit"));
        assertTrue("les tuiles à icône", java.contains("R.layout.item_survey_type_tile"));
        assertTrue("comme les événements", java.contains("PillTabs.dress(") && java.contains("Stepper.of(")
                && java.contains("CheckChip.dress(") && java.contains("T9Switch.dress("));
        // the Vigil, « comme les événements » too: the history in pills, the level rule as the T9 switch
        final String vigil = read("layout/fragment_mesh.xml");
        assertFalse("plus de boutons radio ni de case", vigil.contains("<RadioGroup") || vigil.contains("<RadioButton")
                || vigil.contains("<CheckBox"));
        final String mesh = javaText("mesh/MeshFragment.java");
        assertTrue(mesh.contains("PillTabs.dress(history)") && mesh.contains("T9Switch.dress(level)"));
    }

    /**
     * « Serveurs » of part 9 (owner, 2026-12-01: « Cartes + puces », « Cartes + étapes cochées »): a layout of its own,
     * a glass card per server with its chips, the visit and the move in cards that unfold, their steps as T9's
     * timeline; nothing of v1 left.
     */
    @Test
    public void lesServeursSontEnCartesEtEtapesCochees() throws Exception {
        assertNoV1("layout/activity_servers.xml");
        final String layout = read("layout/activity_servers.xml");
        assertEquals("deux parcours, chacun ses étapes", 2, countOf(layout, "<com.project_t48.t8.design.StepList"));
        final String java = javaText("identity/activityServers.java");
        assertTrue(java.contains("setContentView(R.layout.activity_servers)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de page v1", java.contains("SurveyViews.page") || java.contains("SurveyViews.button")
                || java.contains("SurveyViews.quietButton") || java.contains("SurveyViews.text(")
                || java.contains("SurveyViews.title(") || java.contains("selectableItemBackground"));
        assertTrue("les puces", java.contains("GlassViews.chips("));
        assertTrue("les étapes de T9", java.contains("moveSteps.at(step.ordinal()")
                && java.contains("entrySteps.at(step.ordinal()"));
        assertEquals("six champs", 6, countOf(layout, "<EditText"));
        assertTrue("chaque champ est un champ T9", java.contains("EdgeField.dress(entryAddress)")
                && java.contains("new EditText[]{address, password, otp, newPassword, confirmation}) EdgeField.dress(field)"));
        final String identity = javaText("instances/InstanceIdentityView.java");
        assertFalse("l'identité d'une instance en v2", identity.contains("SurveyViews"));
        assertTrue("le logo rond", identity.contains("Look.round(logo)"));
    }

    /**
     * « Migration d'urgence » of part 9 (owner, 2026-12-01: « Cartes + étapes cochées »): a layout of its own, the
     * emergency and the old master in glass cards, T9 fields, « Tout effacer » in red, each path's steps as T9's timeline
     * with as many names as the flow has steps; nothing of v1 left.
     */
    @Test
    public void lUrgenceEstEnCartesEtEtapesCochees() throws Exception {
        assertNoV1("layout/activity_emergency.xml");
        final String layout = read("layout/activity_emergency.xml");
        assertEquals("deux parcours, chacun ses étapes", 2, countOf(layout, "<com.project_t48.t8.design.StepList"));
        assertEquals("neuf champs", 9, countOf(layout, "<EditText"));
        final String java = javaText("identity/activityEmergency.java");
        assertTrue(java.contains("setContentView(R.layout.activity_emergency)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de page v1", java.contains("SurveyViews"));
        assertTrue("chaque champ est un champ T9",
                java.contains("new EditText[]{address, email, name, password, confirmation}) EdgeField.dress(field)")
                        && java.contains("new EditText[]{formerAddress, formerEmail, formerPassword, formerOtp}) EdgeField.dress(field)"));
        assertTrue("Tout effacer en rouge",
                java.contains("choice(R.id.former_delete, RuinFlow.Choice.DELETE, WaveWindow.Kind.DESTRUCTIVE)"));
        final String strings = read("values/strings.xml");
        assertEquals("OFFER, EMERGENCY", 2, itemsOf(strings, "emergency_steps"));
        assertEquals("LOGIN, STATE, RETURN", 3, itemsOf(strings, "former_steps_return"));
        assertEquals("LOGIN, STATE, COPY, RECEIPT", 4, itemsOf(strings, "former_steps_final"));
        assertEquals("LOGIN, STATE, DELETE", 3, itemsOf(strings, "former_steps_delete"));
        assertFalse("la liste dit déjà où on en est", strings.contains("1/2 · ") || strings.contains("2/2 · "));
    }

    /**
     * « Signaler un problème » of part 9 (owner, 2026-12-01: « Capture encadrée + interrupteurs »): a layout of its own,
     * the screenshot in a glass frame, what is joined as T9 switches, the facts as chips; nothing of v1 left.
     */
    @Test
    public void leRapportDeProblemeEstUneCaptureEncadreeEtDesInterrupteurs() throws Exception {
        assertNoV1("layout/activity_bug_report.xml");
        final String layout = read("layout/activity_bug_report.xml");
        assertEquals("deux interrupteurs", 2, countOf(layout, "<androidx.appcompat.widget.SwitchCompat"));
        assertFalse("plus de cases à cocher", layout.contains("<CheckBox"));
        final String java = javaText("report/activityBugReport.java");
        assertTrue(java.contains("setContentView(R.layout.activity_bug_report)"));
        assertTrue(installsBackdrop(java));
        assertFalse("plus de page v1", java.contains("SurveyViews") || java.contains("CheckBox"));
        assertTrue("la capture encadrée", java.contains("preview.setBackground(look.frame("));
        assertTrue("les interrupteurs de T9", java.contains("T9Switch.dress(joinScreenshot)")
                && java.contains("T9Switch.dress(joinLog)"));
        assertTrue("les faits en puces", java.contains("GlassViews.chips("));
        assertTrue("le champ de T9", java.contains("EdgeField.dress(description)"));
    }

    /**
     * The report window of part 9 (owner, 2026-12-01: « Fenêtre à vague, Signaler en rouge »): a wave window, its
     * content in v2, « Signaler » in the error colour; the old dialog and its orphan copy are gone, the texts rewritten.
     */
    @Test
    public void signalerEstUneFenetreAVagueEtSignalerEnRouge() throws Exception {
        assertNoV1("layout/content_report.xml");
        assertFalse("l'ancienne boîte", Files.exists(res().resolve("layout/content_block_report.xml")));
        assertFalse("sa copie orpheline", Files.exists(res().resolve("layout/content_block_report_2.xml")));
        final String dialogs = javaText("fonction/fonctionT8Dialog.java");
        final int start = dialogs.indexOf("public void actionReport(");
        final String report = dialogs.substring(start, dialogs.indexOf("private void refused(", start));
        assertTrue(report.contains("WaveWindow.create(context)"));
        assertTrue(report.contains("window.content(R.layout.content_report)"));
        assertTrue("ce qui est signalé dans une carte", report.contains("infoReport.setBackground(look.card(false))"));
        assertTrue("Signaler en rouge",
                report.contains("window.action(R.string.report_dialog_send, WaveWindow.Kind.DESTRUCTIVE"));
        assertFalse("plus de boîte v1", report.contains("AlertDialog.Builder") || report.contains("inflate("));
        // the texts of a report only (others wait for their own part)
        final StringBuilder reports = new StringBuilder();
        final java.util.regex.Matcher each = java.util.regex.Pattern.compile(
                "<string name=\"report_[^\"]*\">(.*?)</string>", java.util.regex.Pattern.DOTALL)
                .matcher(read("values/strings.xml"));
        while (each.find()) reports.append(each.group(1)).append('\n');
        for (String wrong : new String[]{"aprétez", "possede ", "superieur", "contenue", "derniere ", "ce group\n",
                "ce group ", "signalé vous", "signalez un", "validez l", "tous signalement"}) {
            assertFalse("faute : " + wrong, reports.toString().contains(wrong));
        }
    }

    /** How many items the string array {@code name} has. */
    private static int itemsOf(String strings, String name) {
        final int start = strings.indexOf("<string-array name=\"" + name + "\">");
        assertTrue(name, start >= 0);
        final int end = strings.indexOf("</string-array>", start);
        return countOf(strings.substring(start, end), "<item>");
    }

    /**
     * The screen lays the page of the web behind its window. Owner, 2026-12-06: {@code Backdrop.install(context, view,
     * animated)} lays it on a view (the window's decor view for a screen, the panel for the bubble), and each screen
     * chooses whether its bubbles drift: the animation is the screen's choice, not checked here.
     */
    private static boolean installsBackdrop(String java) {
        return java.matches("(?s).*Backdrop\\.install\\(this,\\s*this\\.getWindow\\(\\)\\.getDecorView\\(\\),\\s*(true|false)\\).*");
    }
}
