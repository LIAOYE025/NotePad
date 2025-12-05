package com.example.android.notepad;

import android.app.ListActivity;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ContextMenu.ContextMenuInfo;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.AdapterView.AdapterContextMenuInfo;
public class CategoriesList extends ListActivity {

    private static final int MENU_ITEM_INSERT = Menu.FIRST;
    private static final int MENU_ITEM_EDIT = Menu.FIRST + 1;
    private static final int MENU_ITEM_DELETE = Menu.FIRST + 2;
    private static final int MENU_ITEM_BACK = Menu.FIRST + 3;

    private static final String[] PROJECTION = new String[] {
        NotePad.Categories._ID, // 0
        NotePad.Categories.COLUMN_NAME_CATEGORY_NAME, // 1
        NotePad.Categories.COLUMN_NAME_CREATE_DATE, // 2
        NotePad.Categories.COLUMN_NAME_MODIFICATION_DATE // 3
    };

    private static final int COLUMN_INDEX_TITLE = 1;
    
    private Cursor mCursor;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setResult(RESULT_CANCELED);
        

        Intent intent = getIntent();

        if (intent.getData() == null) {
            intent.setData(NotePad.Categories.CONTENT_URI);
        }

        mCursor = managedQuery(
            getIntent().getData(),
            PROJECTION,
            null,
            null,
            NotePad.Categories.DEFAULT_SORT_ORDER
        );

        String[] dataColumns = { NotePad.Categories.COLUMN_NAME_CATEGORY_NAME };
        
        int[] viewIDs = { android.R.id.text1 };

        SimpleCursorAdapter adapter
            = new SimpleCursorAdapter(
                    this,
                    R.layout.categorieslist_item,
                    mCursor,
                    dataColumns,
                    viewIDs
            );

        setListAdapter(adapter);
    }
    
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);

        menu.add(0, MENU_ITEM_INSERT, 0, R.string.menu_add_category);

        menu.add(0, MENU_ITEM_BACK, 0, R.string.menu_back);
        
        return true;
    }
    
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
        case MENU_ITEM_INSERT:
            Intent intent = new Intent(Intent.ACTION_INSERT, getIntent().getData());
            intent.setClass(this, CategoryEditor.class);
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            startActivity(intent);
            return true;
        case MENU_ITEM_BACK:
            Intent backIntent = new Intent(this, NotesList.class);
            backIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(backIntent);
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    
    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, view, menuInfo);
        menu.add(0, MENU_ITEM_EDIT, 0, R.string.menu_edit_category);
        menu.add(0, MENU_ITEM_DELETE, 0, R.string.menu_delete_category);
    }
    
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;
        info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        switch (item.getItemId()) {
        case MENU_ITEM_EDIT: {
            Uri categoryUri = ContentUris.withAppendedId(getIntent().getData(), info.id);
            Intent intent = new Intent(Intent.ACTION_EDIT, categoryUri);
            intent.setClass(this, CategoryEditor.class);
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            startActivity(intent);
            return true;
        }
        case MENU_ITEM_DELETE: {
            Uri categoryUri = ContentUris.withAppendedId(getIntent().getData(), info.id);
            getContentResolver().delete(categoryUri, null, null);
            Intent backIntent = new Intent(this, NotesList.class);
            backIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            backIntent.putExtra("showAllNotes", true);
            startActivity(backIntent);
            finish();
            return true;
        }
        }
        return super.onContextItemSelected(item);
    }
    
    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {

        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        String action = getIntent().getAction();
        
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {

            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            Intent intent = new Intent(Intent.ACTION_EDIT, uri);
            intent.setClass(this, CategoryEditor.class);
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            startActivity(intent);
        }
    }
}