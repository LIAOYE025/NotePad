package com.example.android.notepad;

import android.app.Activity;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

public class TitleEditor extends Activity {

    public static final String EDIT_TITLE_ACTION = "com.android.notepad.action.EDIT_TITLE";
    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID, // 0
            NotePad.Notes.COLUMN_NAME_TITLE, // 1
    };
    private static final int COLUMN_INDEX_TITLE = 1;

    private Cursor mCursor;

    private EditText mText;

    private Uri mUri;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.title_editor);
        mUri = getIntent().getData();


        mCursor = managedQuery(
            mUri,
            PROJECTION,
            null,
            null,
            null
        );

        // Gets the View ID for the EditText box
        mText = (EditText) this.findViewById(R.id.title);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mCursor != null) {
            mCursor.moveToFirst();
            mText.setText(mCursor.getString(COLUMN_INDEX_TITLE));
        }
    }

    @Override
    protected void onPause() {
        super.onPause();


        if (mCursor != null) {


            ContentValues values = new ContentValues();


            values.put(NotePad.Notes.COLUMN_NAME_TITLE, mText.getText().toString());
            getContentResolver().update(
                mUri,
                values,
                null,
                null
            );

        }
    }

    public void onClickOk(View v) {
        finish();
    }
    
    public void onClickCancel(View v) {
        // Discard changes by not updating the cursor
        mCursor = null;
        finish();
    }
}
