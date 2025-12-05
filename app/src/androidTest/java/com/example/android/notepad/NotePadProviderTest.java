package com.example.android.notepad;

import android.content.ContentUris;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.BaseColumns;
import android.test.AndroidTestCase;
import android.test.mock.MockContentResolver;

import java.io.BufferedReader;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;

public class NotePadProviderTest extends AndroidTestCase {

    public NotePadProviderTest() {
        super();
    }

    private MockContentResolver mMockResolver;

    private NotePadProvider mProvider;

    private static final int TEST_NOTE_COUNT = 10;

    private static final long START_DATE = 1414355555000L;

    private static final long ONE_DAY_MILLIS = 86400000L;

    private static final long ONE_WEEK_MILLIS = 604800000L;

    private static final String MIME_TYPE_TEXT = "text/plain";

    private static final String MIME_TYPES_NONE = "application/octet-stream";

    private static final NoteInfo[] TEST_NOTES = new NoteInfo[TEST_NOTE_COUNT];

    static {
        for (int index = 0; index < TEST_NOTE_COUNT; index++) {
            TEST_NOTES[index] = new NoteInfo("Note" + index,
                    "This is the content of note number " + index);
            TEST_NOTES[index].setCreationDate(START_DATE + (index * ONE_DAY_MILLIS));
            TEST_NOTES[index].setModificationDate(START_DATE + (index * ONE_WEEK_MILLIS));
        }
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        mMockResolver = new MockContentResolver();
        mProvider = new NotePadProvider();
        mProvider.attachInfo(getContext(), null);
        mMockResolver.addProvider(NotePad.AUTHORITY, mProvider);
    }

    @Override
    protected void tearDown() throws Exception {
        super.tearDown();
        mProvider.shutdown();
    }

    public void testGetType() {
        String mimeType;

        mimeType = mMockResolver.getType(NotePad.Notes.CONTENT_URI);
        assertEquals(NotePad.Notes.CONTENT_TYPE, mimeType);

        mimeType = mMockResolver.getType(NotePad.Notes.CONTENT_ID_URI_BASE);
        assertEquals(NotePad.Notes.CONTENT_ITEM_TYPE, mimeType);

        mimeType = mMockResolver.getType(NotePad.LiveFolders.CONTENT_URI);
        assertEquals(NotePad.LiveFolders.CONTENT_TYPE, mimeType);
    }

    public void testQuery() {
        insertData();

        Cursor cursor = mMockResolver.query(NotePad.Notes.CONTENT_URI, null, null, null, null);
        assertEquals(TEST_NOTE_COUNT, cursor.getCount());

        int titleIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TITLE);
        int noteIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_NOTE);
        int crDateIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CREATE_DATE);
        int modDateIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);

        for (int index = 0; index < TEST_NOTE_COUNT; index++) {
            cursor.moveToPosition(index);
            assertEquals(TEST_NOTES[index].title, cursor.getString(titleIndex));
            assertEquals(TEST_NOTES[index].note, cursor.getString(noteIndex));
            assertEquals(TEST_NOTES[index].createDate, cursor.getLong(crDateIndex));
            assertEquals(TEST_NOTES[index].modDate, cursor.getLong(modDateIndex));
        }

        cursor.close();
    }

    public void testInsert() {
        insertData();

        Cursor cursor = mMockResolver.query(NotePad.Notes.CONTENT_URI, null, null, null, null);
        assertEquals(TEST_NOTE_COUNT, cursor.getCount());
        cursor.close();
    }

    public void testDelete() {
        insertData();

        int rowsDeleted = mMockResolver.delete(NotePad.Notes.CONTENT_URI, null, null);
        assertEquals(TEST_NOTE_COUNT, rowsDeleted);

        Cursor cursor = mMockResolver.query(NotePad.Notes.CONTENT_URI, null, null, null, null);
        assertEquals(0, cursor.getCount());
        cursor.close();
    }

    public void testUpdate() {
        ContentValues values = new ContentValues();
        values.put(NotePad.Notes.COLUMN_NAME_NOTE, "Testing update with this string");

        insertData();

        int rowsUpdated = mMockResolver.update(NotePad.Notes.CONTENT_URI, values, null, null);
        assertEquals(TEST_NOTE_COUNT, rowsUpdated);
    }

    public void testOpenTypedAssetFile() throws FileNotFoundException {
        Uri testNoteIdUri;
        android.content.res.AssetFileDescriptor testAssetDescriptor;

        insertData();

        testNoteIdUri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_ID_URI_BASE, 1);

        testAssetDescriptor = mMockResolver.openTypedAssetFileDescriptor(
                testNoteIdUri,
                MIME_TYPE_TEXT,
                null
        );

        ParcelFileDescriptor testParcelDescriptor = testAssetDescriptor.getParcelFileDescriptor();

        FileDescriptor testDescriptor = testAssetDescriptor.getFileDescriptor();

        assertNotNull(testAssetDescriptor);

        assertNotNull(testParcelDescriptor);

        assertNotNull(testDescriptor);

        assertTrue(testDescriptor.valid());

        testParcelDescriptor.close();
        testAssetDescriptor.close();

        try {
            testAssetDescriptor = mMockResolver.openTypedAssetFileDescriptor(
                    NotePad.Notes.CONTENT_URI,
                    MIME_TYPE_TEXT,
                    null
            );
            fail();
        } catch (FileNotFoundException e) {
        }

        try {
            testAssetDescriptor = mMockResolver.openTypedAssetFileDescriptor(
                    testNoteIdUri,
                    MIME_TYPES_NONE,
                    null
            );
            fail();
        } catch (FileNotFoundException e) {
        }

    }

    public void testWriteDataToPipe() throws FileNotFoundException {

        String[] inputData = {"","",""};

        Uri noteIdUri;

        Cursor noteIdCursor;

        AssetFileDescriptor noteIdAssetDescriptor;

        ParcelFileDescriptor noteIdParcelDescriptor;

        insertData();

        noteIdUri = ContentUris.withAppendedId(
                NotePad.Notes.CONTENT_ID_URI_BASE,
                1
        );

        noteIdCursor = mMockResolver.query(
                noteIdUri,
                null,
                null,
                null,
                null
        );

        assertNotNull(noteIdCursor);
        assertEquals(1,noteIdCursor.getCount());

        noteIdAssetDescriptor = mMockResolver.openTypedAssetFileDescriptor(
                noteIdUri,
                MIME_TYPE_TEXT,
                null
        );

        assertNotNull(noteIdAssetDescriptor);
        noteIdParcelDescriptor = noteIdAssetDescriptor.getParcelFileDescriptor();
        assertNotNull(noteIdParcelDescriptor);

        FileReader fIn = new FileReader(noteIdParcelDescriptor.getFileDescriptor());

        BufferedReader bIn = new BufferedReader(fIn);

        for (int index = 0; index < inputData.length; index++) {
            try {
                inputData[index] = bIn.readLine();
            } catch (IOException e) {

                e.printStackTrace();
                fail();
            }
        }

        assertEquals(TEST_NOTES[0].title, inputData[0]);

        assertEquals(TEST_NOTES[0].note, inputData[2]);
    }

    public void testQueriesOnNotesUri() {
        final String[] TEST_PROJECTION = {
            NotePad.Notes.COLUMN_NAME_TITLE,
            NotePad.Notes.COLUMN_NAME_NOTE,
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE
        };

        final String TITLE_SELECTION = NotePad.Notes.COLUMN_NAME_TITLE + " = " + "?";

        final String SELECTION_COLUMNS =
            TITLE_SELECTION + " OR " + TITLE_SELECTION + " OR " + TITLE_SELECTION;

         final String[] SELECTION_ARGS = { "Note0", "Note1", "Note5" };

         final String SORT_ORDER = NotePad.Notes.COLUMN_NAME_TITLE + " ASC";

        Cursor cursor = mMockResolver.query(
            NotePad.Notes.CONTENT_URI,
            null,
            null,
            null,
            null
        );

         assertEquals(0, cursor.getCount());

        insertData();

        cursor = mMockResolver.query(
            NotePad.Notes.CONTENT_URI,
            null,
            null,
            null,
            null
        );

        assertEquals(TEST_NOTES.length, cursor.getCount());

        Cursor projectionCursor = mMockResolver.query(
              NotePad.Notes.CONTENT_URI,
              TEST_PROJECTION,
              null,
              null,
              null
        );

        assertEquals(TEST_PROJECTION.length, projectionCursor.getColumnCount());

        assertEquals(TEST_PROJECTION[0], projectionCursor.getColumnName(0));
        assertEquals(TEST_PROJECTION[1], projectionCursor.getColumnName(1));
        assertEquals(TEST_PROJECTION[2], projectionCursor.getColumnName(2));

        projectionCursor = mMockResolver.query(
            NotePad.Notes.CONTENT_URI,
            TEST_PROJECTION,
            SELECTION_COLUMNS,
            SELECTION_ARGS,
            SORT_ORDER
        );

        assertEquals(SELECTION_ARGS.length, projectionCursor.getCount());

        int index = 0;

        while (projectionCursor.moveToNext()) {

            assertEquals(SELECTION_ARGS[index], projectionCursor.getString(0));

            index++;
        }

        assertEquals(SELECTION_ARGS.length, index);

    }

    public void testQueriesOnNoteIdUri() {
      final String SELECTION_COLUMNS = NotePad.Notes.COLUMN_NAME_TITLE + " = " + "?";

      final String[] SELECTION_ARGS = { "Note1" };

      final String SORT_ORDER = NotePad.Notes.COLUMN_NAME_TITLE + " ASC";

      final String[] NOTE_ID_PROJECTION = {
           NotePad.Notes._ID,
           NotePad.Notes.COLUMN_NAME_TITLE};

      Uri noteIdUri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_ID_URI_BASE, 1);

      Cursor cursor = mMockResolver.query(
          noteIdUri,
          null,
          null,
          null,
          null
      );

      assertEquals(0,cursor.getCount());

      insertData();

      cursor = mMockResolver.query(
          NotePad.Notes.CONTENT_URI,
          NOTE_ID_PROJECTION,
          SELECTION_COLUMNS,
          SELECTION_ARGS,
          SORT_ORDER
      );

      assertEquals(1, cursor.getCount());

      assertTrue(cursor.moveToFirst());

      int inputNoteId = cursor.getInt(0);

      noteIdUri = ContentUris.withAppendedId(NotePad.Notes.CONTENT_ID_URI_BASE, inputNoteId);

      cursor = mMockResolver.query(noteIdUri,
          NOTE_ID_PROJECTION,
          SELECTION_COLUMNS,
          SELECTION_ARGS,
          SORT_ORDER
      );

      assertEquals(1, cursor.getCount());

      assertTrue(cursor.moveToFirst());

      assertEquals(inputNoteId, cursor.getInt(0));
    }

    public void testInserts() {
        NoteInfo note = new NoteInfo(
            "Note30",
            "Test inserting a note"
        );

        note.setCreationDate(START_DATE + (10 * ONE_DAY_MILLIS));
        note.setModificationDate(START_DATE + (2 * ONE_WEEK_MILLIS));

        Uri rowUri = mMockResolver.insert(
            NotePad.Notes.CONTENT_URI,
            note.getContentValues()
        );

        long noteId = ContentUris.parseId(rowUri);

        Cursor cursor = mMockResolver.query(
            NotePad.Notes.CONTENT_URI,
            null,
            null,
            null,
            null
        );

        assertEquals(1, cursor.getCount());

        assertTrue(cursor.moveToFirst());

        int titleIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_TITLE);
        int noteIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_NOTE);
        int crdateIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_CREATE_DATE);
        int moddateIndex = cursor.getColumnIndex(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE);

        assertEquals(note.title, cursor.getString(titleIndex));
        assertEquals(note.note, cursor.getString(noteIndex));
        assertEquals(note.createDate, cursor.getLong(crdateIndex));
        assertEquals(note.modDate, cursor.getLong(moddateIndex));

        ContentValues values = note.getContentValues();

        values.put(NotePad.Notes._ID, (int) noteId);

        try {
            rowUri = mMockResolver.insert(NotePad.Notes.CONTENT_URI, values);
            fail("Expected insert failure for existing record but insert succeeded.");
        } catch (Exception e) {
        }
    }

    public void testDeletes() {
        final String SELECTION_COLUMNS = NotePad.Notes.COLUMN_NAME_TITLE + " = " + "?";

        final String[] SELECTION_ARGS = { "Note0" };

        int rowsDeleted = mMockResolver.delete(
            NotePad.Notes.CONTENT_URI,
            SELECTION_COLUMNS,
            SELECTION_ARGS
        );

        assertEquals(0, rowsDeleted);

        insertData();

        rowsDeleted = mMockResolver.delete(
            NotePad.Notes.CONTENT_URI,
            SELECTION_COLUMNS,
            SELECTION_ARGS
        );

        assertEquals(1, rowsDeleted);

        Cursor cursor = mMockResolver.query(
            NotePad.Notes.CONTENT_URI,
            null,
            SELECTION_COLUMNS,
            SELECTION_ARGS,
            null
        );

        assertEquals(0, cursor.getCount());
    }

    public void testUpdates() {
        final String SELECTION_COLUMNS = NotePad.Notes.COLUMN_NAME_TITLE + " = " + "?";

        final String[] selectionArgs = { "Note1" };

        ContentValues values = new ContentValues();

        values.put(NotePad.Notes.COLUMN_NAME_NOTE, "Testing an update with this string");

        int rowsUpdated = mMockResolver.update(
            NotePad.Notes.CONTENT_URI,
            values,
            SELECTION_COLUMNS,
            selectionArgs
        );

        assertEquals(0, rowsUpdated);

        insertData();

        rowsUpdated = mMockResolver.update(
            NotePad.Notes.CONTENT_URI,
            values,
            SELECTION_COLUMNS,
            selectionArgs
        );

        assertEquals(1, rowsUpdated);

    }

    private void insertData() {
        for (int index = 0; index < TEST_NOTE_COUNT; index++) {
            mMockResolver.insert(NotePad.Notes.CONTENT_URI, TEST_NOTES[index].getContentValues());
        }
    }

    private static class NoteInfo {
        String title;
        String note;
        long createDate;
        long modDate;

        public NoteInfo(String t, String n) {
            title = t;
            note = n;
            createDate = 0;
            modDate = 0;
        }

        public void setCreationDate(long c) {
            createDate = c;
        }

        public void setModificationDate(long m) {
            modDate = m;
        }

        public ContentValues getContentValues() {
            ContentValues v = new ContentValues();

            v.put(NotePad.Notes.COLUMN_NAME_TITLE, title);
            v.put(NotePad.Notes.COLUMN_NAME_NOTE, note);
            v.put(NotePad.Notes.COLUMN_NAME_CREATE_DATE, createDate);
            v.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, modDate);
            return v;

        }
    }
}