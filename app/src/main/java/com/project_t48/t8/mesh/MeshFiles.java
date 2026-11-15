package com.project_t48.t8.mesh;

import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionSecretCipher;
import com.projectt48.T6.enums.enumIdentityDocument;
import com.projectt48.T6.model.mesh.modelMeshMessage;
import com.projectt48.T7.interfaces.meshStore;
import com.projectt48.T7.part.meshDocument;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The serverless groups of one account on this phone, in its private files (HiF SANS-SERVEUR.md): HiF keeps nothing
 * of them. The device seed is sealed by the Keystore ({@link fonctionSecretCipher}); the charters and the messages are
 * signed documents, kept as they came.
 *
 * <p>Everything here is erased at logout ({@link #eraseAll}, owner 2026-11-15): the groups are lost with it.
 *
 * <p>A group keeps its messages {@link #KEEP_MILLIS} at most (the creator's circle display time is not known on the
 * phone): what is dropped raises a floor per author, so a member does not get it again at the next catching up.
 */
final class MeshFiles implements meshStore {

    private static final String TAG = "MeshFiles";
    static final long KEEP_MILLIS = 30L * 24 * 3600 * 1000;
    private static final String SEED_LABEL = "mesh.device";
    /** The folders of the accounts start with it. */
    static final String PREFIX = "mesh-";

    private final File dir;
    private JSONObject state;
    private final Map<String, group> groups = new HashMap<>();

    /** The messages of one group: by author, by number, {message, certificate, iat}; and the floors. */
    private static final class group {
        final Map<String, TreeMap<Long, String[]>> messages = new HashMap<>();
        final Map<String, Long> floors = new HashMap<>();
    }

    MeshFiles(@NonNull File root, @NonNull String idUser) {
        this.dir = new File(root, PREFIX + Integer.toHexString(idUser.hashCode()) + "-" + safe(idUser));
        if (!dir.isDirectory() && !dir.mkdirs()) Log.w(TAG, "cannot create " + dir);
        this.state = readJson(new File(dir, "state.json"));
    }

    /** Erases the serverless groups of every account of this phone (logout, owner 2026-11-15). */
    static void eraseAll(@NonNull File root) {
        final File[] folders = root.listFiles((folder, name) -> name.startsWith(PREFIX));
        if (folders == null) return;
        for (File folder : folders) {
            final File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!file.delete()) Log.w(TAG, "cannot delete " + file.getName());
                }
            }
            if (!folder.delete()) Log.w(TAG, "cannot delete " + folder.getName());
        }
    }

    // ------------------------------------------------------------------ the device

    @Override
    @Nullable
    public synchronized byte[] deviceSeed() {
        final String sealed = state.optString("seed", null);
        if (sealed == null) return null;
        final String open = fonctionSecretCipher.open(sealed, SEED_LABEL);
        return open == null ? null : Base64.decode(open, Base64.NO_WRAP);
    }

    @Override
    public synchronized void deviceSeed(byte[] seed) {
        final String sealed = fonctionSecretCipher.seal(Base64.encodeToString(seed, Base64.NO_WRAP), SEED_LABEL);
        if (sealed == null) return;
        put(state, "seed", sealed);
        // a new key: the old certificate certifies another key
        state.remove("certificate");
        saveState();
    }

    @Override
    public synchronized @Nullable String certificate() {
        return state.optString("certificate", null);
    }

    @Override
    public synchronized void certificate(String certificate) {
        put(state, "certificate", certificate);
        saveState();
    }

    @Override
    public synchronized Map<String, String> serverKeys() {
        return strings(state.optJSONObject("keys"));
    }

    @Override
    public synchronized void serverKeys(Map<String, String> keys) {
        put(state, "keys", new JSONObject(keys));
        saveState();
    }

    // ------------------------------------------------------------------ charters

    @Override
    public synchronized List<String> charters() {
        return new ArrayList<>(strings(state.optJSONObject("charters")).values());
    }

    @Override
    public synchronized void charter(String group, String charter) {
        JSONObject charters = state.optJSONObject("charters");
        if (charters == null) charters = new JSONObject();
        put(charters, group, charter);
        put(state, "charters", charters);
        saveState();
    }

    @Override
    public synchronized void forget(String group) {
        final JSONObject charters = state.optJSONObject("charters");
        if (charters != null) charters.remove(group);
        saveState();
        groups.remove(group);
        final File messages = messagesFile(group);
        if (messages.exists() && !messages.delete()) Log.w(TAG, "cannot delete " + messages);
    }

    // ------------------------------------------------------------------ messages

    @Override
    public synchronized boolean message(String group, String author, long seq, String message, String certificate) {
        final group held = load(group);
        if (seq <= held.floors.getOrDefault(author, 0L)) return false;
        final TreeMap<Long, String[]> byAuthor = held.messages.computeIfAbsent(author, a -> new TreeMap<>());
        if (byAuthor.containsKey(seq)) return false;
        byAuthor.put(seq, new String[]{message, certificate, Long.toString(iatOf(message))});
        save(group, held);
        return true;
    }

    @Override
    public synchronized List<String[]> messagesAfter(String group, String author, long seq) {
        final TreeMap<Long, String[]> byAuthor = load(group).messages.get(author);
        if (byAuthor == null) return Collections.emptyList();
        final List<String[]> after = new ArrayList<>();
        for (String[] kept : byAuthor.tailMap(seq, false).values()) after.add(new String[]{kept[0], kept[1]});
        return after;
    }

    @Override
    public synchronized Map<String, Long> held(String group) {
        final group held = load(group);
        final Map<String, Long> upTo = new HashMap<>(held.floors);
        for (Map.Entry<String, TreeMap<Long, String[]>> author : held.messages.entrySet()) {
            long seq = held.floors.getOrDefault(author.getKey(), 0L);
            while (author.getValue().containsKey(seq + 1)) seq++;
            upTo.put(author.getKey(), seq);
        }
        return upTo;
    }

    /** The messages of a group to show, oldest first: texts and names, read from what was checked and kept. */
    synchronized List<modelMeshMessage> timeline(String group) {
        final List<modelMeshMessage> all = new ArrayList<>();
        for (TreeMap<Long, String[]> byAuthor : load(group).messages.values()) {
            for (String[] kept : byAuthor.values()) {
                final modelMeshMessage message = read(kept[0]);
                if (message != null) all.add(message);
            }
        }
        Collections.sort(all, (a, b) -> a.iat() != b.iat() ? Long.compare(a.iat(), b.iat())
                : a.author().equals(b.author()) ? Long.compare(a.seq(), b.seq()) : a.author().compareTo(b.author()));
        return all;
    }

    // ------------------------------------------------------------------ files

    private group load(String groupId) {
        group held = groups.get(groupId);
        if (held != null) return held;
        held = new group();
        final JSONObject json = readJson(messagesFile(groupId));
        final JSONObject floors = json.optJSONObject("floors");
        if (floors != null) {
            for (Iterator<String> it = floors.keys(); it.hasNext(); ) {
                final String author = it.next();
                held.floors.put(author, floors.optLong(author));
            }
        }
        final JSONObject authors = json.optJSONObject("authors");
        final long oldest = System.currentTimeMillis() - KEEP_MILLIS;
        if (authors != null) {
            for (Iterator<String> it = authors.keys(); it.hasNext(); ) {
                final String author = it.next();
                final JSONObject bySeq = authors.optJSONObject(author);
                if (bySeq == null) continue;
                final TreeMap<Long, String[]> kept = new TreeMap<>();
                for (Iterator<String> seqs = bySeq.keys(); seqs.hasNext(); ) {
                    final String seq = seqs.next();
                    final JSONArray entry = bySeq.optJSONArray(seq);
                    if (entry == null || entry.length() < 3) continue;
                    kept.put(Long.parseLong(seq), new String[]{entry.optString(0), entry.optString(1), entry.optString(2)});
                }
                // too old: dropped from the oldest, the floor rises
                while (!kept.isEmpty() && parse(kept.firstEntry().getValue()[2]) < oldest) {
                    held.floors.merge(author, kept.firstKey(), Math::max);
                    kept.pollFirstEntry();
                }
                if (!kept.isEmpty()) held.messages.put(author, kept);
            }
        }
        groups.put(groupId, held);
        return held;
    }

    private void save(String groupId, group held) {
        final JSONObject json = new JSONObject();
        put(json, "floors", new JSONObject(held.floors));
        final JSONObject authors = new JSONObject();
        for (Map.Entry<String, TreeMap<Long, String[]>> author : held.messages.entrySet()) {
            final JSONObject bySeq = new JSONObject();
            for (Map.Entry<Long, String[]> kept : author.getValue().entrySet()) {
                final JSONArray entry = new JSONArray();
                for (String part : kept.getValue()) entry.put(part);
                put(bySeq, Long.toString(kept.getKey()), entry);
            }
            put(authors, author.getKey(), bySeq);
        }
        put(json, "authors", authors);
        writeJson(messagesFile(groupId), json);
    }

    private void saveState() {
        writeJson(new File(dir, "state.json"), state);
    }

    private File messagesFile(String group) {
        return new File(dir, "msg-" + safe(group) + ".json");
    }

    private static JSONObject readJson(File file) {
        if (!file.isFile()) return new JSONObject();
        try (InputStream in = new FileInputStream(file)) {
            final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            final byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) bytes.write(buffer, 0, read);
            return new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException | JSONException unreadable) {
            Log.w(TAG, "unreadable " + file.getName() + " : " + unreadable);
            return new JSONObject();
        }
    }

    /** Written aside, then renamed: a cut while writing leaves the previous file whole. */
    private static void writeJson(File file, JSONObject json) {
        final File next = new File(file.getPath() + ".new");
        try (FileOutputStream out = new FileOutputStream(next)) {
            out.write(json.toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        } catch (IOException failed) {
            Log.w(TAG, "cannot write " + file.getName() + " : " + failed);
            return;
        }
        if (!next.renameTo(file)) Log.w(TAG, "cannot replace " + file.getName());
    }

    private static Map<String, String> strings(@Nullable JSONObject object) {
        final Map<String, String> map = new LinkedHashMap<>();
        if (object == null) return map;
        for (Iterator<String> it = object.keys(); it.hasNext(); ) {
            final String key = it.next();
            final String value = object.optString(key, null);
            if (value != null) map.put(key, value);
        }
        return map;
    }

    private static void put(JSONObject object, String key, Object value) {
        try {
            object.put(key, value);
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static @Nullable modelMeshMessage read(String compact) {
        try {
            return meshDocument.parse(compact).requireType(enumIdentityDocument.meshMessage)
                    .content(modelMeshMessage.class);
        } catch (meshDocument.refused unreadable) {
            return null;
        }
    }

    private static long iatOf(String compact) {
        final modelMeshMessage message = read(compact);
        return message == null ? System.currentTimeMillis() : message.iat();
    }

    private static long parse(String number) {
        try {
            return Long.parseLong(number);
        } catch (NumberFormatException unreadable) {
            return 0;
        }
    }

    /** A name safe for a file: letters, digits, - and _ only. */
    private static String safe(String text) {
        return text.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}
