package com.example.android.notepad;

import com.example.android.notepad.NotePad;

import android.app.ListActivity;
import android.app.LoaderManager;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.CursorLoader;
import android.content.Intent;
import android.content.Loader;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ContextMenu.ContextMenuInfo;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.SearchView;
import android.app.SearchManager;

import java.util.Calendar;
import java.util.Date;

public class TodoList extends ListActivity implements LoaderManager.LoaderCallbacks<Cursor> {

    private static final String TAG = "TodoList";
    private static final int TODOS_LOADER = 0;

    private static final String[] PROJECTION = new String[] {
            NotePad.Todos._ID,
            NotePad.Todos.COLUMN_NAME_TITLE,
            NotePad.Todos.COLUMN_NAME_MODIFICATION_DATE,
            NotePad.Todos.COLUMN_NAME_DUE_DATE,
            NotePad.Todos.COLUMN_NAME_COMPLETED,
            NotePad.Todos.COLUMN_NAME_PRIORITY
    };

    private static final int COLUMN_INDEX_TITLE = 1;
    private static final int COLUMN_INDEX_MODIFICATION_DATE = 2;
    private static final int COLUMN_INDEX_DUE_DATE = 3;
    private static final int COLUMN_INDEX_COMPLETED = 4;
    private static final int COLUMN_INDEX_PRIORITY = 5;
    
    private String mSearchQuery = null;
    private SimpleCursorAdapter mAdapter;
    private SearchView mSearchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

            Intent intent = getIntent();

            if (intent.getData() == null) {
                intent.setData(NotePad.Todos.CONTENT_URI);
            }

            getListView().setOnCreateContextMenuListener(this);

            String[] dataColumns = { 
                NotePad.Todos.COLUMN_NAME_TITLE, 
                NotePad.Todos.COLUMN_NAME_MODIFICATION_DATE, 
                NotePad.Todos.COLUMN_NAME_DUE_DATE,
                NotePad.Todos.COLUMN_NAME_COMPLETED,
                NotePad.Todos.COLUMN_NAME_PRIORITY
            };

            int[] viewIDs = { 
                android.R.id.text1, 
                android.R.id.text2, 
                R.id.priority_indicator,
                R.id.completed_indicator
            };

        mAdapter = new SimpleCursorAdapter(
                  this,
                  R.layout.todoslist_item,
                  null,
                  dataColumns,
                  viewIDs
          ) {
                @Override
                public void setViewText(TextView v, String text) {
                    try {
                        if (v.getId() == android.R.id.text2) {
                            try {
                                long timestamp = Long.parseLong(text);
                                if (timestamp > 0) {
                                    CharSequence formattedDate = DateFormat.format("yyyy-MM-dd", timestamp);
                                    v.setText("Due: " + formattedDate);
                                    
                                    Calendar now = Calendar.getInstance();
                                    Calendar dueDate = Calendar.getInstance();
                                    dueDate.setTimeInMillis(timestamp);
                                    
                                    now.set(Calendar.HOUR_OF_DAY, 0);
                                    now.set(Calendar.MINUTE, 0);
                                    now.set(Calendar.SECOND, 0);
                                    now.set(Calendar.MILLISECOND, 0);
                                    
                                    dueDate.set(Calendar.HOUR_OF_DAY, 0);
                                    dueDate.set(Calendar.MINUTE, 0);
                                    dueDate.set(Calendar.SECOND, 0);
                                    dueDate.set(Calendar.MILLISECOND, 0);
                                    
                                    if (dueDate.before(now)) {
                                        v.setTextColor(0xFFFF0000);
                                    } else if (dueDate.equals(now)) {
                                        v.setTextColor(0xFFFFA500);
                                    } else {
                                        v.setTextColor(v.getTextColors().getDefaultColor());
                                    }
                                } else {
                                    v.setText("No due date");
                                    v.setTextColor(v.getTextColors().getDefaultColor());
                                }
                            } catch (NumberFormatException e) {
                                v.setText("No due date");
                                v.setTextColor(v.getTextColors().getDefaultColor());
                            }
                        } else if (v.getId() == R.id.priority_indicator) {
                            try {
                                int priority = Integer.parseInt(text);
                                int priorityColor;
                                
                                switch (priority) {
                                    case 0:
                                        priorityColor = 0xFFFF0000;
                                        break;
                                    case 1:
                                        priorityColor = 0xFFFFA500;
                                        break;
                                    case 2:
                                        priorityColor = 0xFF00AA00;
                                        break;
                                    default:
                                        priorityColor = 0xFFFFA500;
                                        break;
                                }
                                
                                v.setBackgroundColor(priorityColor);
                                v.setText("");
                            } catch (NumberFormatException e) {
                                v.setBackgroundColor(0xFFFFA500);
                                v.setText("");
                            }
                        } else if (v.getId() == R.id.completed_indicator) {
                            try {
                                int completed = Integer.parseInt(text);
                                if (completed == 1) {
                                    v.setText("✓");
                                    v.setTextColor(0xFF00AA00);
                                } else {
                                    v.setText("○");
                                    v.setTextColor(0xFFAAAAAA);
                                }
                            } catch (NumberFormatException e) {
                                v.setText("○");
                                v.setTextColor(0xFFAAAAAA);
                            }
                        } else {
                            super.setViewText(v, text);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in setViewText", e);
                        if (v.getId() == android.R.id.text2) {
                            v.setText("No due date");
                            v.setTextColor(v.getTextColors().getDefaultColor());
                        } else if (v.getId() == R.id.priority_indicator) {
                            v.setBackgroundColor(0xFFFFA500);
                            v.setText("");
                        } else if (v.getId() == R.id.completed_indicator) {
                            v.setText("○");
                            v.setTextColor(0xFFAAAAAA);
                        } else {
                            super.setViewText(v, text);
                        }
                    }
                }
            };

            setListAdapter(mAdapter);
            getLoaderManager().initLoader(TODOS_LOADER, null, this);
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    public void onBackPressed() {
        if (mSearchQuery != null && !mSearchQuery.isEmpty()) {
            mSearchQuery = null;
            
            if (mSearchView != null) {
                mSearchView.setQuery("", false);
                mSearchView.clearFocus();
                mSearchView.setIconified(true);
            }
            
            refreshTodos();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.todos_list_options_menu, menu);
        
        mSearchView = (SearchView) menu.findItem(R.id.menu_search).getActionView();
        
        mSearchView.setQueryHint(getString(R.string.search_hint));
        mSearchView.setIconifiedByDefault(true);
        
        mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                mSearchQuery = query;
                refreshTodos();
                return true;
            }
            
            @Override
            public boolean onQueryTextChange(String newText) {
                mSearchQuery = newText;
                refreshTodos();
                return true;
            }
        });
        
        mSearchView.setOnCloseListener(new SearchView.OnCloseListener() {
            @Override
            public boolean onClose() {
                mSearchQuery = null;
                refreshTodos();
                return false;
            }
        });
        
        mSearchView.setOnQueryTextFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus && mSearchQuery != null) {
                    mSearchQuery = null;
                    refreshTodos();
                }
            }
        });

        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, TodoList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }
    
    private void refreshTodos() {
        getLoaderManager().restartLoader(TODOS_LOADER, null, this);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);

        MenuItem mPasteItem = menu.findItem(R.id.menu_paste);

        if (clipboard.hasPrimaryClip()) {
            mPasteItem.setEnabled(true);
        } else {
            mPasteItem.setEnabled(false);
        }

        final boolean haveItems = getListAdapter().getCount() > 0;

        if (haveItems) {

            Uri uri = ContentUris.withAppendedId(getIntent().getData(), getSelectedItemId());

            Intent[] specifics = new Intent[1];

            specifics[0] = new Intent(Intent.ACTION_EDIT, uri);

            MenuItem[] items = new MenuItem[1];

            Intent intent = new Intent(null, uri);

            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);

            menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                    new ComponentName(this, TodoList.class), specifics,
                    intent, 0, items);

            if (items[0] != null) {
                items[0].setVisible(true);
            }
        } else {
            MenuItem editItem = menu.findItem(R.id.menu_edit);
            if (editItem != null) {
                editItem.setVisible(false);
            }
            
            MenuItem deleteItem = menu.findItem(R.id.menu_delete);
            if (deleteItem != null) {
                deleteItem.setVisible(false);
            }
        }

        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.menu_add) {
            startActivity(new Intent(Intent.ACTION_INSERT, getIntent().getData()));
            return true;
        } else if (id == R.id.menu_paste) {
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);

            ClipData clip = clipboard.getPrimaryClip();

            if (clip != null) {
                ClipData.Item itemClip = clip.getItemAt(0);

                CharSequence text = itemClip.getText();

                if (text != null && text.length() > 0) {
                    ContentValues values = new ContentValues();
                    values.put(NotePad.Todos.COLUMN_NAME_TITLE, text.toString());
                    
                    Uri todoUri = getContentResolver().insert(
                        getIntent().getData(), values);
                    
                    if (todoUri != null) {
                        Toast.makeText(this, "Todo created: " + todoUri.toString(), Toast.LENGTH_SHORT).show();
                    }
                }
            }
            return true;
        } else if (id == R.id.menu_search) {
            return true;
        } else if (id == R.id.menu_back_to_notes) {
            Intent intent = new Intent(this, NotesList.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenuInfo menuInfo) {

        AdapterView.AdapterContextMenuInfo info;

        try {
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);
        if (cursor == null) {
            return;
        }

        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.todos_context_menu, menu);

        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        Intent intent = new Intent(null, ContentUris.withAppendedId(getIntent().getData(), info.id));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, TodoList.class), null, intent, 0, null);
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        AdapterView.AdapterContextMenuInfo info;

        try {
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {
            Log.e(TAG, "bad menuInfo", e);
            return false;
        }

        int id = item.getItemId();
        if (id == R.id.menu_edit) {
            Uri todoUri = ContentUris.withAppendedId(getIntent().getData(), info.id);

            Intent editIntent = new Intent(Intent.ACTION_EDIT, todoUri);

            startActivity(editIntent);
            return true;
        } else if (id == R.id.menu_delete) {
            deleteTodo(info.id);
            return true;
        } else if (id == R.id.menu_toggle_complete) {
            toggleCompleteStatus(info.id);
            return true;
        } else {
            return super.onContextItemSelected(item);
        }
    }

    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);

        String action = getIntent().getAction();
        if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
            setResult(RESULT_OK, new Intent().setData(uri));
        } else {
            startActivity(new Intent(Intent.ACTION_EDIT, uri));
        }
    }

    private void deleteTodo(long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        getContentResolver().delete(uri, null, null);
    }

    private void toggleCompleteStatus(long id) {
        Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);
        
        Cursor cursor = getContentResolver().query(
            uri, 
            new String[] { NotePad.Todos.COLUMN_NAME_COMPLETED }, 
            null, 
            null, 
            null);
        
        if (cursor != null && cursor.moveToFirst()) {
            int completed = cursor.getInt(0);
            cursor.close();
            
            ContentValues values = new ContentValues();
            values.put(NotePad.Todos.COLUMN_NAME_COMPLETED, completed == 0 ? 1 : 0);
            values.put(NotePad.Todos.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
            
            getContentResolver().update(uri, values, null, null);
        }
    }

    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args) {
        if (id == TODOS_LOADER) {
            String selection = null;
            String[] selectionArgs = null;
            
            if (mSearchQuery != null && !TextUtils.isEmpty(mSearchQuery)) {
                selection = NotePad.Todos.COLUMN_NAME_TITLE + " LIKE ?";
                selectionArgs = new String[] { "%" + mSearchQuery + "%" };
            }
            
            return new CursorLoader(
                this,
                getIntent().getData(),
                PROJECTION,
                selection,
                selectionArgs,
                NotePad.Todos.DEFAULT_SORT_ORDER
            );
        }
        return null;
    }

    @Override
    public void onLoadFinished(Loader<Cursor> loader, Cursor data) {
        mAdapter.swapCursor(data);
    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader) {
        mAdapter.swapCursor(null);
    }
}