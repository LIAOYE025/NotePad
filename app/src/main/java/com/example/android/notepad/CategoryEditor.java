package com.example.android.notepad;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

public class CategoryEditor extends Activity {

    public static final int SAVE_ID = Menu.FIRST;
    public static final int DISCARD_ID = Menu.FIRST + 1;

    enum State { EDIT, INSERT }

    private EditText mNameText;

    private State mState;

    private Uri mUri;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        setContentView(R.layout.category_editor);

        final Intent intent = getIntent();

        final String action = intent.getAction();
        if (Intent.ACTION_EDIT.equals(action)) {
            mState = State.EDIT;
            mUri = intent.getData();
        } else if (Intent.ACTION_INSERT.equals(action)) {
            mState = State.INSERT;

            ContentValues initialValues = new ContentValues();
            initialValues.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, "");
            initialValues.put(NotePad.Categories.COLUMN_NAME_CREATE_DATE, System.currentTimeMillis());
            initialValues.put(NotePad.Categories.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
            
            mUri = getContentResolver().insert(intent.getData(), initialValues);

            if (mUri == null) {
                finish();
                return;
            }
            setResult(RESULT_OK, new Intent().setData(mUri));
        } else {
            finish();
            return;
        }

        mNameText = (EditText) findViewById(R.id.category_name);

        if (mState == State.EDIT) {
            Cursor cursor = managedQuery(mUri, null, null, null, null);
            if (cursor == null || !cursor.moveToFirst()) {
                finish();
                return;
            }
            mNameText.setText(cursor.getString(
                cursor.getColumnIndexOrThrow(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME)));
        }
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        
        // Build the menus that are shown when editing.
        if (mState == State.EDIT) {
            menu.add(0, SAVE_ID, 0, R.string.menu_save)
                .setShortcut('1', 's')
                .setIcon(android.R.drawable.ic_menu_save);
            menu.add(0, DISCARD_ID, 0, R.string.menu_discard)
                .setShortcut('0', 'd')
                .setIcon(android.R.drawable.ic_menu_close_clear_cancel);
        } else {
            // For INSERT state, add both Save and Cancel options
            menu.add(0, SAVE_ID, 0, R.string.menu_save)
                .setShortcut('1', 's')
                .setIcon(android.R.drawable.ic_menu_save);
            menu.add(0, DISCARD_ID, 0, R.string.menu_discard)
                .setShortcut('0', 'd')
                .setIcon(android.R.drawable.ic_menu_close_clear_cancel);
        }
        
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
        case SAVE_ID:
            finish();
            return true;
        case DISCARD_ID:
            cancelCategory();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        saveCategory();
    }
    private void saveCategory() {
        String categoryName = mNameText.getText().toString();
        if (categoryName == null || categoryName.trim().length() == 0) {
            Toast.makeText(this, R.string.error_category_name_required, Toast.LENGTH_SHORT).show();
            return;
        }

        ContentValues values = new ContentValues();
        values.put(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, categoryName);
        values.put(NotePad.Categories.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());

        try {
            getContentResolver().update(mUri, values, null, null);
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_saving_category, Toast.LENGTH_SHORT).show();
        }
    }
    private void cancelCategory() {
        if (mState == State.INSERT) {
            // We inserted an empty category, so delete it
            getContentResolver().delete(mUri, null, null);
        }
        setResult(RESULT_CANCELED);
        finish();
    }
}