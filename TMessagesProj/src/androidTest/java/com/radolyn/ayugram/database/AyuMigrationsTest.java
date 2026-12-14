package com.radolyn.ayugram.database;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Upgrades databases built from the exported schemas (TMessagesProj/schemas, packaged as test
 * assets) through Room with {@link AyuMigrations}, the way the app does on update. Room validates
 * every table against the current entities when it opens the database; on top of that the result
 * is compared with the exported current schema, and saved messages must survive.
 * <p>
 * Room's MigrationTestHelper (room-testing) is not used: it needs kotlinx-serialization 1.8,
 * while the app pins 1.7.3, and test APKs must share the app's library versions.
 */
@RunWith(AndroidJUnit4.class)
public class AyuMigrationsTest {

    private static final String DB = "ayu-migration-test";
    private static final String SCHEMA_DIR = AyuDatabase.class.getName();

    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final List<String> created = new ArrayList<>();
    private final List<AyuDatabase> opened = new ArrayList<>();

    @After
    public void tearDown() {
        for (AyuDatabase db : opened) {
            db.close();
        }
        for (String name : created) {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void everySupportedVersionMigratesToCurrentSchema() throws Exception {
        JSONObject current = schema(AyuDatabase.VERSION);
        for (int from = AyuDatabase.MIN_SUPPORTED_VERSION; from < AyuDatabase.VERSION; from++) {
            String name = DB + "-" + from;
            createFromSchema(name, from).close();
            SupportSQLiteDatabase db = openWithRoom(name);
            assertEquals(AyuDatabase.VERSION, db.getVersion());
            assertMatchesSchema("from " + from, db, current);
        }
    }

    @Test
    public void savedMessagesSurviveMigrationFromOldestVersion() throws Exception {
        String name = DB + "-data";
        SQLiteDatabase old = createFromSchema(name, AyuDatabase.MIN_SUPPORTED_VERSION);
        long deletedId = insertMessage(old, "DeletedMessage", "deleted text", 101);
        insertMessage(old, "EditedMessage", "edited text", 202);
        ContentValues reaction = filledRow(old, "DeletedMessageReaction");
        reaction.put("deletedMessageId", deletedId);
        reaction.put("emoticon", "👍");
        reaction.put("count", 3);
        assertTrue(old.insertOrThrow("DeletedMessageReaction", null, reaction) > 0);
        old.close();

        SupportSQLiteDatabase db = openWithRoom(name);
        assertMessage(db, "DeletedMessage", "deleted text", 101);
        assertMessage(db, "EditedMessage", "edited text", 202);
        try (Cursor c = db.query("SELECT emoticon, count FROM DeletedMessageReaction WHERE deletedMessageId = ?",
                new Object[]{deletedId})) {
            assertTrue(c.moveToFirst());
            assertEquals("👍", c.getString(0));
            assertEquals(3, c.getInt(1));
        }
        try (Cursor c = db.query("SELECT COUNT(*) FROM LastSeenEntity")) {
            assertTrue(c.moveToFirst());
            assertEquals(0, c.getInt(0));
        }
    }

    @Test
    public void currentSchemaOpensWithoutMigration() throws Exception {
        String name = DB + "-current";
        createFromSchema(name, AyuDatabase.VERSION).close();
        SupportSQLiteDatabase db = openWithRoom(name);
        assertMatchesSchema("current", db, schema(AyuDatabase.VERSION));
    }

    // --- helpers ---

    /** Same builder options as AyuData.createDatabase(), minus allowMainThreadQueries. */
    private SupportSQLiteDatabase openWithRoom(String name) {
        AyuDatabase room = Room.databaseBuilder(context, AyuDatabase.class, name)
                .fallbackToDestructiveMigrationOnDowngrade()
                .addMigrations(AyuMigrations.ALL)
                .build();
        opened.add(room);
        // opening runs the migrations and Room's schema validation
        return room.getOpenHelper().getWritableDatabase();
    }

    private JSONObject schema(int version) throws Exception {
        try (InputStream in = InstrumentationRegistry.getInstrumentation().getContext().getAssets()
                .open(SCHEMA_DIR + "/" + version + ".json")) {
            byte[] bytes = new byte[in.available()];
            int read = 0;
            while (read < bytes.length) {
                int n = in.read(bytes, read, bytes.length - read);
                if (n < 0) break;
                read += n;
            }
            JSONObject database = new JSONObject(new String(bytes, 0, read, StandardCharsets.UTF_8))
                    .getJSONObject("database");
            assertEquals(version, database.getInt("version"));
            return database;
        }
    }

    /** Builds a database exactly as an older app version left it, from its exported schema. */
    private SQLiteDatabase createFromSchema(String name, int version) throws Exception {
        context.deleteDatabase(name);
        created.add(name);
        JSONObject schema = schema(version);
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null);
        JSONArray entities = schema.getJSONArray("entities");
        for (int i = 0; i < entities.length(); i++) {
            JSONObject entity = entities.getJSONObject(i);
            String table = entity.getString("tableName");
            db.execSQL(entity.getString("createSql").replace("${TABLE_NAME}", table));
            JSONArray indices = entity.optJSONArray("indices");
            for (int j = 0; indices != null && j < indices.length(); j++) {
                db.execSQL(indices.getJSONObject(j).getString("createSql").replace("${TABLE_NAME}", table));
            }
        }
        JSONArray setup = schema.getJSONArray("setupQueries");
        for (int i = 0; i < setup.length(); i++) {
            db.execSQL(setup.getString(i));
        }
        db.setVersion(version);
        return db;
    }

    private static void assertMatchesSchema(String label, SupportSQLiteDatabase db, JSONObject schema) throws Exception {
        JSONArray entities = schema.getJSONArray("entities");
        for (int i = 0; i < entities.length(); i++) {
            JSONObject entity = entities.getJSONObject(i);
            String table = entity.getString("tableName");

            TreeMap<String, String> expectedColumns = new TreeMap<>();
            JSONArray fields = entity.getJSONArray("fields");
            for (int j = 0; j < fields.length(); j++) {
                JSONObject f = fields.getJSONObject(j);
                expectedColumns.put(f.getString("columnName"),
                        f.getString("affinity") + (f.optBoolean("notNull") ? " NOT NULL" : ""));
            }
            TreeMap<String, String> actualColumns = new TreeMap<>();
            try (Cursor c = db.query("PRAGMA table_info(`" + table + "`)")) {
                while (c.moveToNext()) {
                    actualColumns.put(c.getString(c.getColumnIndexOrThrow("name")),
                            c.getString(c.getColumnIndexOrThrow("type"))
                                    + (c.getInt(c.getColumnIndexOrThrow("notnull")) != 0 ? " NOT NULL" : ""));
                }
            }
            assertEquals(label + ": columns of " + table, expectedColumns, actualColumns);

            TreeSet<String> expectedIndices = new TreeSet<>();
            JSONArray indices = entity.optJSONArray("indices");
            for (int j = 0; indices != null && j < indices.length(); j++) {
                expectedIndices.add(indices.getJSONObject(j).getString("name").toLowerCase());
            }
            TreeSet<String> actualIndices = new TreeSet<>();
            try (Cursor c = db.query("PRAGMA index_list(`" + table + "`)")) {
                while (c.moveToNext()) {
                    String index = c.getString(c.getColumnIndexOrThrow("name"));
                    if (!index.startsWith("sqlite_autoindex")) {
                        actualIndices.add(index.toLowerCase());
                    }
                }
            }
            assertEquals(label + ": indices of " + table, expectedIndices, actualIndices);
        }
    }

    private static long insertMessage(SQLiteDatabase db, String table, String text, int messageId) {
        ContentValues values = filledRow(db, table);
        values.put("userId", 1L);
        values.put("dialogId", -1000L);
        values.put("messageId", messageId);
        values.put("text", text);
        long id = db.insertOrThrow(table, null, values);
        assertTrue(id > 0);
        return id;
    }

    private static void assertMessage(SupportSQLiteDatabase db, String table, String text, int messageId) {
        try (Cursor c = db.query("SELECT text, replyQuote, forwards, replyMarkupSerialized FROM " + table
                + " WHERE messageId = ?", new Object[]{messageId})) {
            assertTrue(table + " row lost", c.moveToFirst());
            assertEquals(text, c.getString(0));
            assertEquals(0, c.getInt(1)); // added in 23 with DEFAULT 0
            assertEquals(0, c.getInt(2)); // added in 25 with DEFAULT 0
            assertTrue(c.isNull(3));       // added in 24, nullable
        }
    }

    /** A row with every NOT NULL column (other than the key) set to an empty value. */
    private static ContentValues filledRow(SQLiteDatabase db, String table) {
        ContentValues values = new ContentValues();
        try (Cursor c = db.rawQuery("PRAGMA table_info(`" + table + "`)", null)) {
            while (c.moveToNext()) {
                if (c.getInt(c.getColumnIndexOrThrow("notnull")) == 0
                        || c.getInt(c.getColumnIndexOrThrow("pk")) != 0) {
                    continue;
                }
                String column = c.getString(c.getColumnIndexOrThrow("name"));
                String type = c.getString(c.getColumnIndexOrThrow("type"));
                if ("TEXT".equalsIgnoreCase(type)) {
                    values.put(column, "");
                } else if ("BLOB".equalsIgnoreCase(type)) {
                    values.put(column, new byte[0]);
                } else {
                    values.put(column, 0L);
                }
            }
        }
        return values;
    }
}
