/*
 * Copyright (C) 2007 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.android.notepad;

import com.example.android.notepad.NotePad;

import android.app.ListActivity;
import android.app.LoaderManager;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.CursorLoader;
import android.content.Intent;
import android.content.Loader;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.TextUtils;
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
import android.text.format.DateFormat;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.SearchView;
import android.app.SearchManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotesList extends ListActivity implements LoaderManager.LoaderCallbacks<Cursor> {

    // For logging and debugging
    private static final String TAG = "NotesList";
    
    // Loader IDs
    private static final int NOTES_LOADER = 0;
    private static final int CATEGORIES_LOADER = 1;
    private static final String[] PROJECTION = new String[] {
            NotePad.Notes._ID, // 0
            NotePad.Notes.COLUMN_NAME_TITLE, // 1
            NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, // 2
            NotePad.Notes.COLUMN_NAME_CATEGORY_ID // 3
    };

    private static final int COLUMN_INDEX_TITLE = 1;

    private static final int COLUMN_INDEX_MODIFICATION_DATE = 2;

    private static final int COLUMN_INDEX_CATEGORY = 3;

    private String mSearchQuery = null;

    private long mCurrentCategoryId = -1;

    private Map<Long, String> mCategoryMap = new HashMap<>();

    private SimpleCursorAdapter mAdapter;

    private SearchView mSearchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);

            // The user does not need to hold down the key to use menu shortcuts.
            setDefaultKeyMode(DEFAULT_KEYS_SHORTCUT);

            Intent intent = getIntent();

            if (intent.getData() == null) {
                intent.setData(NotePad.Notes.CONTENT_URI);
            }

            if (intent.getBooleanExtra("showAllNotes", false)) {
                mCurrentCategoryId = -1; // Reset to show all notes
            }

            getListView().setOnCreateContextMenuListener(this);

            String[] dataColumns = { NotePad.Notes.COLUMN_NAME_TITLE, NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, NotePad.Notes.COLUMN_NAME_CATEGORY_ID } ;

            int[] viewIDs = { android.R.id.text1, android.R.id.text2, R.id.category };

            mAdapter = new SimpleCursorAdapter(
                      this,                             // The Context for the ListView
                      R.layout.noteslist_item_with_category, // Points to the XML for a list item
                      null,                             // Initially no cursor
                      dataColumns,
                      viewIDs
              ) {
                @Override
                public void setViewText(TextView v, String text) {
                    try {
                        if (v.getId() == android.R.id.text2) {
                            // Format the date for display
                            try {
                                long timestamp = Long.parseLong(text);
                                CharSequence formattedDate = DateFormat.format("yyyy-MM-dd HH:mm:ss", timestamp);
                                v.setText(formattedDate);
                            } catch (NumberFormatException e) {
                                super.setViewText(v, text);
                            }
                        } else if (v.getId() == R.id.category) {
                            // Display category name or "Uncategorized" using cached data
                            try {
                                long categoryId = Long.parseLong(text);
                                if (categoryId == -1 || categoryId == 0) {
                                    v.setText(getString(R.string.menu_uncategorized));
                                    v.setBackgroundColor(0xFFEEEEEE); // Light gray background
                                } else {
                                    // Get category name from cache
                                    String categoryName = mCategoryMap.get(categoryId);
                                    if (categoryName != null) {
                                        v.setText(categoryName);
                                        v.setBackgroundColor(0xFFE0E0FF); // Light blue background
                                    } else {
                                        v.setText(getString(R.string.menu_uncategorized));
                                        v.setBackgroundColor(0xFFEEEEEE); // Light gray background
                                    }
                                }
                            } catch (NumberFormatException e) {
                                v.setText(getString(R.string.menu_uncategorized));
                                v.setBackgroundColor(0xFFEEEEEE); // Light gray background
                            }
                        } else {
                            super.setViewText(v, text);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error in setViewText", e);
                        // Set default values in case of error
                        if (v.getId() == R.id.category) {
                            v.setText(getString(R.string.menu_uncategorized));
                            v.setBackgroundColor(0xFFEEEEEE);
                        } else {
                            super.setViewText(v, text);
                        }
                    }
                }
            };

            // Sets the ListView's adapter to be the cursor adapter that was just created.
            setListAdapter(mAdapter);
            
            // Initialize the loaders
            getLoaderManager().initLoader(NOTES_LOADER, null, this);
            getLoaderManager().initLoader(CATEGORIES_LOADER, null, this);
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate", e);
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        
        // Check if we need to show all notes (e.g., after deleting a category)
        if (intent.getBooleanExtra("showAllNotes", false)) {
            mCurrentCategoryId = -1; // Reset to show all notes
            refreshNotes(); // Refresh the notes list to show all notes
        }
    }
    
    @Override
    public void onBackPressed() {
        // If there's an active search, clear it and show all notes
        if (mSearchQuery != null && !mSearchQuery.isEmpty()) {
            mSearchQuery = null;
            mCurrentCategoryId = -1; // Reset to show all notes
            
            // Clear the search view
            if (mSearchView != null) {
                mSearchView.setQuery("", false);
                mSearchView.clearFocus();
                mSearchView.setIconified(true);
            }
            
            refreshNotes();
        } else {
            // Otherwise, use the default back behavior
            super.onBackPressed();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate menu from XML resource
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_options_menu, menu);
        
        // Get the SearchView and configure it
        mSearchView = (SearchView) menu.findItem(R.id.menu_search).getActionView();
        
        // Configure search view properties
        mSearchView.setQueryHint(getString(R.string.search_hint));
        mSearchView.setIconifiedByDefault(true); // Iconify the widget by default
        
        // Set up a query listener
        mSearchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                mSearchQuery = query;
                refreshNotes();
                return true;
            }
            
            @Override
            public boolean onQueryTextChange(String newText) {
                mSearchQuery = newText;
                refreshNotes();
                return true;
            }
        });
        
        // Set up a close listener
        mSearchView.setOnCloseListener(new SearchView.OnCloseListener() {
            @Override
            public boolean onClose() {
                mSearchQuery = null;
                mCurrentCategoryId = -1; // Reset to show all notes when closing search
                refreshNotes();
                return false;
            }
        });
        
        // Set up a focus change listener to handle when search view loses focus
        mSearchView.setOnQueryTextFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus && mSearchQuery != null) {
                    // When search view loses focus and there was a search query,
                    // clear the search and show all notes
                    mSearchQuery = null;
                    mCurrentCategoryId = -1;
                    refreshNotes();
                }
            }
        });

        Intent intent = new Intent(null, getIntent().getData());
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);

        return super.onCreateOptionsMenu(menu);
    }

    private void refreshNotes() {
        // Restart the notes loader to trigger a new query with updated filters
        getLoaderManager().restartLoader(NOTES_LOADER, null, this);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        super.onPrepareOptionsMenu(menu);

        // The paste menu item is enabled if there is data on the clipboard.
        ClipboardManager clipboard = (ClipboardManager)
                getSystemService(Context.CLIPBOARD_SERVICE);

        MenuItem mPasteItem = menu.findItem(R.id.menu_paste);

        // If the clipboard contains an item, enables the Paste option on the menu.
        if (clipboard.hasPrimaryClip()) {
            mPasteItem.setEnabled(true);
        } else {
            // If the clipboard is empty, disables the menu's Paste option.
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

            menu.addIntentOptions(
                Menu.CATEGORY_ALTERNATIVE,  // Add the Intents as options in the alternatives group.
                Menu.NONE,                  // A unique item ID is not required.
                Menu.NONE,                  // The alternatives don't need to be in order.
                null,                       // The caller's name is not excluded from the group.
                specifics,                  // These specific options must appear first.
                intent,                     // These Intent objects map to the options in specifics.
                Menu.NONE,                  // No flags are required.
                items                       // The menu items generated from the specifics-to-
                                            // Intents mapping
            );
                // If the Edit menu item exists, adds shortcuts for it.
                if (items[0] != null) {

                    // Sets the Edit menu item shortcut to numeric "1", letter "e"
                    items[0].setShortcut('1', 'e');
                }
            } else {
                // If the list is empty, removes any existing alternative actions from the menu
                menu.removeGroup(Menu.CATEGORY_ALTERNATIVE);
            }

        // Add category filter options
        addCategoryMenuItems(menu);

        // Displays the menu
        return true;
    }

    private void addCategoryMenuItems(Menu menu) {
        // Remove any existing category menu items
        menu.removeGroup(Menu.CATEGORY_SECONDARY);
        
        // Add "All Notes" option
        MenuItem allNotes = menu.add(Menu.CATEGORY_SECONDARY, R.id.menu_all_notes, Menu.NONE, 
                                     R.string.menu_all_notes);
        allNotes.setCheckable(true);
        allNotes.setChecked(mCurrentCategoryId == -1);
        
        // Add "Uncategorized" option
        MenuItem uncategorized = menu.add(Menu.CATEGORY_SECONDARY, R.id.menu_uncategorized, Menu.NONE, 
                                         R.string.menu_uncategorized);
        uncategorized.setCheckable(true);
        uncategorized.setChecked(mCurrentCategoryId == 0);

        for (Map.Entry<Long, String> entry : mCategoryMap.entrySet()) {
            long categoryId = entry.getKey();
            String categoryName = entry.getValue();
            
            // Create an intent to store the category ID
            Intent categoryIntent = new Intent();
            categoryIntent.putExtra(NotePad.Categories._ID, categoryId);
            
            // Add the category as a menu item
            MenuItem categoryItem = menu.add(Menu.CATEGORY_SECONDARY, 
                                           R.id.menu_category_start + (int)categoryId, 
                                           Menu.NONE, categoryName);
            categoryItem.setCheckable(true);
            categoryItem.setChecked(mCurrentCategoryId == categoryId);
            categoryItem.setIntent(categoryIntent);
        }
        
        // Set the group to be checkable (only one can be checked at a time)
        menu.setGroupCheckable(Menu.CATEGORY_SECONDARY, true, true);
    }
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        try {
            int itemId = item.getItemId();
            
            // Handle item selection
            if (itemId == R.id.menu_add) {
                Intent intent = new Intent(Intent.ACTION_INSERT, getIntent().getData());
                intent.addCategory(Intent.CATEGORY_DEFAULT);
                startActivity(intent);
                return true;
            }
            else if (itemId == R.id.menu_paste) {

                ClipboardManager clipboard = (ClipboardManager)
                        getSystemService(Context.CLIPBOARD_SERVICE);

                // Gets the content of the clipboard as a ClipData object
                ClipData clip = clipboard.getPrimaryClip();

                // If the clipboard contains data, paste it into the notes list
                if (clip != null) {
                    // Gets the first item from the clipboard data
                    ClipData.Item itemClip = clip.getItemAt(0);

                    // Gets the URI of the first item
                    Uri uri = itemClip.getUri();

                    // If the URI is not null, inserts a new note with the URI
                    if (uri != null) {
                        // Creates a new Intent to insert the URI into the notes list
                        Intent intent = new Intent(Intent.ACTION_INSERT, uri);
                        intent.addCategory(Intent.CATEGORY_DEFAULT);
                        startActivity(intent);
                    }
                }
                return true;
            }
            else if (itemId == R.id.menu_categories) {
                // Start the Categories activity
                Intent intent = new Intent(this, CategoriesList.class);
                startActivity(intent);
                return true;
            }
            else if (itemId == R.id.menu_todos) {
                // Start the TodoList activity
                Intent intent = new Intent(this, TodoList.class);
                startActivity(intent);
                return true;
            }
            else if (itemId == R.id.menu_all_notes) {
                // Clear category filter
                mCurrentCategoryId = -1;
                refreshNotes();
                return true;
            }
            else if (itemId == R.id.menu_uncategorized) {
                // Filter for uncategorized notes
                mCurrentCategoryId = 0;
                refreshNotes();
                return true;
            }
            else {
                if (itemId >= R.id.menu_category_start && itemId < R.id.menu_category_start + 1000) {
                    // Set the category filter
                    mCurrentCategoryId = itemId - R.id.menu_category_start;
                    refreshNotes();
                    return true;
                }
            }
            
            // For any other menu item, let the superclass handle it
            return super.onOptionsItemSelected(item);
        } catch (Exception e) {
            Log.e(TAG, "Error in onOptionsItemSelected", e);
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenuInfo menuInfo) {

        // The data from the menu item.
        AdapterView.AdapterContextMenuInfo info;

        // Tries to get the position of the item in the ListView that was long-pressed.
        try {
            // Casts the incoming data object into the type for AdapterView objects.
            info = (AdapterView.AdapterContextMenuInfo) menuInfo;
        } catch (ClassCastException e) {
            // If the menu object can't be cast, logs an error.
            Log.e(TAG, "bad menuInfo", e);
            return;
        }

        Cursor cursor = (Cursor) getListAdapter().getItem(info.position);

        if (cursor == null) {

            return;
        }

        // Inflate menu from XML resource
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.list_context_menu, menu);

        // Sets the menu header to be the title of the selected note.
        menu.setHeaderTitle(cursor.getString(COLUMN_INDEX_TITLE));

        Intent intent = new Intent(null, Uri.withAppendedPath(getIntent().getData(), 
                                        Integer.toString((int) info.id) ));
        intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                new ComponentName(this, NotesList.class), null, intent, 0, null);
    }
    @Override
    public boolean onContextItemSelected(MenuItem item) {
        // The data from the menu item.
        AdapterView.AdapterContextMenuInfo info;
        try {
            // Casts the data object in the item into the type for AdapterView objects.
            info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        } catch (ClassCastException e) {

            // If the object can't be cast, logs an error
            Log.e(TAG, "bad menuInfo", e);

            // Triggers default processing of the menu item.
            return false;
        }
        // Appends the selected note's ID to the URI sent with the incoming Intent.
        Uri noteUri = ContentUris.withAppendedId(getIntent().getData(), info.id);

        /*
         * Gets the menu item's ID and compares it to known actions.
         */
        int id = item.getItemId();
        if (id == R.id.context_open) {
            // Launch activity to view/edit the currently selected item
            Intent intent = new Intent(Intent.ACTION_EDIT, noteUri);
            intent.addCategory(Intent.CATEGORY_DEFAULT);
            startActivity(intent);
            return true;
        } else if (id == R.id.context_copy) { //BEGIN_INCLUDE(copy)
            // Gets a handle to the clipboard service.
            ClipboardManager clipboard = (ClipboardManager)
                    getSystemService(Context.CLIPBOARD_SERVICE);

            // Copies the notes URI to the clipboard. In effect, this copies the note itself
            clipboard.setPrimaryClip(ClipData.newUri(   // new clipboard item holding a URI
                    getContentResolver(),               // resolver to retrieve URI info
                    "Note",                             // label for the clip
                    noteUri));                          // the URI

            // Returns to the caller and skips further processing.
            return true;
            //END_INCLUDE(copy)
        } else if (id == R.id.context_delete) {
            // Delete the note asynchronously to avoid blocking the UI thread
            final Uri noteUriToDelete = noteUri;
            
            // Use AsyncTask to perform the delete operation in the background
            new AsyncTask<Void, Void, Boolean>() {
                @Override
                protected Boolean doInBackground(Void... params) {
                    try {
                        // Deletes the note from the provider by passing in a URI in note ID format.
                        // This operation is performed in the background thread
                        getContentResolver().delete(
                                noteUriToDelete,  // The URI of the provider
                                null,     // No where clause is needed, since only a single note ID is being
                                // passed in.
                                null      // No where clause is used, so no where arguments are needed.
                        );
                        return true;
                    } catch (Exception e) {
                        Log.e(TAG, "Error deleting note", e);
                        return false;
                    }
                }
                
                @Override
                protected void onPostExecute(Boolean success) {
                    if (!success) {
                        // Show a toast message to inform the user about the error
                        android.widget.Toast.makeText(NotesList.this, 
                            R.string.error_delete_note, android.widget.Toast.LENGTH_SHORT).show();
                    }
                    // The loader will automatically update the UI when the data changes
                }
            }.execute();

            return true;
        }
        return super.onContextItemSelected(item);
    }
    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        try {
            // Constructs a new URI from the incoming URI and the row ID
            Uri uri = ContentUris.withAppendedId(getIntent().getData(), id);

            // Gets the action from the incoming Intent
            String action = getIntent().getAction();

            // Handles requests for note data
            if (Intent.ACTION_PICK.equals(action) || Intent.ACTION_GET_CONTENT.equals(action)) {
                setResult(RESULT_OK, new Intent().setData(uri));
            } else {
                Intent intent = new Intent(Intent.ACTION_EDIT, uri);
                intent.addCategory(Intent.CATEGORY_DEFAULT);
                startActivity(intent);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onListItemClick", e);
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
        }
    }

    // LoaderManager.LoaderCallbacks<Cursor> implementation
    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args) {
        if (id == NOTES_LOADER) {
            // Load notes data
            String selection = null;
            String[] selectionArgs = null;
            
            // Build selection conditions
            StringBuilder selectionBuilder = new StringBuilder();
            List<String> selectionArgsList = new ArrayList<String>();
            
            // Add search condition if present
            if (mSearchQuery != null && !mSearchQuery.isEmpty()) {
                selectionBuilder.append(NotePad.Notes.COLUMN_NAME_TITLE).append(" LIKE ? OR ")
                               .append(NotePad.Notes.COLUMN_NAME_NOTE).append(" LIKE ?");
                selectionArgsList.add("%" + mSearchQuery + "%");
                selectionArgsList.add("%" + mSearchQuery + "%");
            }
            
            // Add category filter if present
            if (mCurrentCategoryId > 0) {
                if (selectionBuilder.length() > 0) {
                    selectionBuilder.append(" AND ");
                }
                selectionBuilder.append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID).append(" = ?");
                selectionArgsList.add(String.valueOf(mCurrentCategoryId));
            } else if (mCurrentCategoryId == 0) {
                // Filter for uncategorized notes
                if (selectionBuilder.length() > 0) {
                    selectionBuilder.append(" AND ");
                }
                selectionBuilder.append("(").append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID).append(" IS NULL OR ")
                               .append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID).append(" = ? OR ")
                               .append(NotePad.Notes.COLUMN_NAME_CATEGORY_ID).append(" = ?)");
                selectionArgsList.add("0");
                selectionArgsList.add("-1");
            }
            
            // Convert to arrays
            if (selectionBuilder.length() > 0) {
                selection = selectionBuilder.toString();
                selectionArgs = selectionArgsList.toArray(new String[0]);
            }
            
            return new CursorLoader(
                    this,
                    getIntent().getData(),
                    PROJECTION,
                    selection,
                    selectionArgs,
                    NotePad.Notes.DEFAULT_SORT_ORDER
            );
        } else if (id == CATEGORIES_LOADER) {
            // Load categories data for caching
            return new CursorLoader(
                    this,
                    NotePad.Categories.CONTENT_URI,
                    new String[]{NotePad.Categories._ID, NotePad.Categories.COLUMN_NAME_CATEGORY_NAME},
                    null, null, null
            );
        }
        return null;
    }

    @Override
    public void onLoadFinished(Loader<Cursor> loader, Cursor data) {
        try {
            if (loader.getId() == NOTES_LOADER) {
                // Update the adapter with the new cursor
                mAdapter.swapCursor(data);
            } else if (loader.getId() == CATEGORIES_LOADER) {
                // Update the category cache
                mCategoryMap.clear();
                if (data != null && data.moveToFirst()) {
                    do {
                        try {
                            long id = data.getLong(data.getColumnIndex(NotePad.Categories._ID));
                            String name = data.getString(data.getColumnIndex(NotePad.Categories.COLUMN_NAME_CATEGORY_NAME));
                            mCategoryMap.put(id, name);
                        } catch (Exception e) {
                            Log.e(TAG, "Error loading category data", e);
                            // Continue processing other categories even if one fails
                        }
                    } while (data.moveToNext());
                }
                // Refresh the notes list to update category names
                mAdapter.notifyDataSetChanged();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error in onLoadFinished", e);
            // Show error message to user
            Toast.makeText(this, R.string.error_message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader) {
        if (loader.getId() == NOTES_LOADER) {
            mAdapter.swapCursor(null);
        } else if (loader.getId() == CATEGORIES_LOADER) {
            mCategoryMap.clear();
        }
    }
}