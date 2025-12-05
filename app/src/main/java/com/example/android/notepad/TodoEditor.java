package com.example.android.notepad;

import static com.example.android.notepad.R.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.ComponentName;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
public class TodoEditor extends Activity {
    private static final String TAG = "TodoEditor";

    private static final String[] PROJECTION =
        new String[] {
            NotePad.Todos._ID,
            NotePad.Todos.COLUMN_NAME_TITLE,
            NotePad.Todos.COLUMN_NAME_DESCRIPTION,
            NotePad.Todos.COLUMN_NAME_DUE_DATE,
            NotePad.Todos.COLUMN_NAME_PRIORITY,
            NotePad.Todos.COLUMN_NAME_COMPLETED
    };

    // A label for the saved state of the activity
    private static final String ORIGINAL_CONTENT = "origContent";

    // This Activity can be started by more than one action. Each action is represented
    // as a "state" constant
    private static final int STATE_EDIT = 0;
    private static final int STATE_INSERT = 1;

    // Global mutable variables
    private int mState;
    private Uri mUri;
    private Cursor mCursor;
    private EditText mTitle;
    private EditText mContent;
    private Button mDueDateButton;
    private Spinner mPrioritySpinner;
    private CheckBox mCompleted;
    private String mOriginalContent;
    private long mDueDate = 0; // Store due date as timestamp

    // Date format for displaying due date
    private SimpleDateFormat mDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final Intent intent = getIntent();

        // Gets the action that triggered the intent filter for this Activity
        final String action = intent.getAction();

        // For an edit action:
        if (Intent.ACTION_EDIT.equals(action)) {

            // Sets the Activity state to EDIT, and gets the URI for the data to be edited.
            mState = STATE_EDIT;
            mUri = intent.getData();

            // For an insert or paste action:
        } else if (Intent.ACTION_INSERT.equals(action)
                || Intent.ACTION_PASTE.equals(action)) {

            mState = STATE_INSERT;
            mUri = getContentResolver().insert(intent.getData(), null);

            if (mUri == null) {

                // Writes the log identifier, a message, and the URI that failed.
                Log.e(TAG, "Failed to insert new todo into " + getIntent().getData());

                // Closes the activity.
                finish();
                return;
            }

            setResult(RESULT_OK, (new Intent()).setAction(mUri.toString()));

        } else {


            Log.e(TAG, "Unknown action, exiting");
            finish();
            return;
        }

        mCursor = managedQuery(
            mUri,         // The URI that gets multiple todos from the provider.
            PROJECTION,   // A projection that returns the todo ID and todo content for each todo.
            null,         // No "where" clause selection criteria.
            null,         // No "where" clause selection values.
            null          // Use the default sort order (modification date, descending)
        );

        // Sets the layout for this Activity. See res/layout/todo_editor.xml
        setContentView(R.layout.todo_editor);

        // Gets handles to the views in the layout.
        mTitle = (EditText) findViewById(R.id.title);
        mContent = (EditText) findViewById(R.id.content);
        mDueDateButton = (Button) findViewById(R.id.due_date_button);
        mPrioritySpinner = (Spinner) findViewById(R.id.priority);
        mCompleted = (CheckBox) findViewById(R.id.completed);
        
        // Set up the priority spinner adapter
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.priority_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        mPrioritySpinner.setAdapter(adapter);

        // Set up the due date button click listener
        mDueDateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker();
            }
        });

        /*
         * If this Activity had stopped previously, its state was written the ORIGINAL_CONTENT
         * location in the saved Instance state. This gets the state.
         */
        if (savedInstanceState != null) {
            mOriginalContent = savedInstanceState.getString(ORIGINAL_CONTENT);
        }
    }
    @Override
    protected void onResume() {
        super.onResume();

        /*
         * mCursor is initialized, since onCreate() always precedes onResume for any running
         * process. This tests that it's not null, since it should always contain data.
         */
        if (mCursor != null) {
            // Requery in case something changed while paused (such as the title)
            mCursor.requery();

            /* Moves to the first record. Always call moveToFirst() before accessing data in
             * a Cursor for the first time. The semantics of using a Cursor are that when it is
             * created, its internal index is pointing to a "place" immediately before the first
             * record.
             */
            mCursor.moveToFirst();

            // Modifies the window title for the Activity according to the current Activity state.
            if (mState == STATE_EDIT) {
                // Set the title of the Activity to include the todo title
                int colTitleIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_TITLE);
                String title = mCursor.getString(colTitleIndex);
                Resources res = getResources();
                String text = String.format(res.getString(R.string.title_edit), title);
                setTitle(text);
            // Sets the title to "create" for inserts
            } else if (mState == STATE_INSERT) {
                setTitle(getText(R.string.title_create));
            }


            // Gets the todo title from the Cursor and puts it in the TextView
            int colTitleIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_TITLE);
            String title = mCursor.getString(colTitleIndex);
            mTitle.setTextKeepState(title);

            // Gets the todo content from the Cursor and puts it in the TextView
            int colContentIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_DESCRIPTION);
            String content = mCursor.getString(colContentIndex);
            mContent.setTextKeepState(content);

            // Gets the due date from the Cursor
            int colDueDateIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_DUE_DATE);
            if (!mCursor.isNull(colDueDateIndex)) {
                mDueDate = mCursor.getLong(colDueDateIndex);
                updateDueDateButton();
            } else {
                mDueDate = 0;
                mDueDateButton.setText(R.string.todo_no_due_date);
            }

            // Gets the priority from the Cursor
            int colPriorityIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_PRIORITY);
            int priority = mCursor.getInt(colPriorityIndex);
            switch (priority) {
                case NotePad.Todos.PRIORITY_HIGH:
                    mPrioritySpinner.setSelection(0); // Assuming High is at index 0
                    break;
                case NotePad.Todos.PRIORITY_MEDIUM:
                    mPrioritySpinner.setSelection(1); // Assuming Medium is at index 1
                    break;
                case NotePad.Todos.PRIORITY_LOW:
                    mPrioritySpinner.setSelection(2); // Assuming Low is at index 2
                    break;
                default:
                    mPrioritySpinner.setSelection(1); // Default to Medium
                    break;
            }

            // Gets the completion status from the Cursor
            int colCompletedIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_COMPLETED);
            int completed = mCursor.getInt(colCompletedIndex);
            mCompleted.setChecked(completed == 1);

            // Stores the original todo text, to allow the user to revert changes.
            if (mOriginalContent == null) {
                mOriginalContent = content;
            }

        } else {
            setTitle(getText(R.string.error_title));
            mTitle.setText(getText(R.string.error_message));
            mContent.setText(getText(R.string.error_message));
        }
    }
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        // Save away the original text, so we still have it if the activity
        // needs to be killed while paused.
        outState.putString(ORIGINAL_CONTENT, mOriginalContent);
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mCursor != null) {

            // Get the current todo text.
            String title = mTitle.getText().toString();
            String content = mContent.getText().toString();
            int length = title.length() + content.length();

            if (isFinishing() && (length == 0)) {
                setResult(RESULT_CANCELED);
                deleteTodo();

            } else if (mState == STATE_EDIT) {
                // Creates a map to contain the new values for the columns
                updateTodo(title, content, null);
            } else if (mState == STATE_INSERT) {
                updateTodo(title, content, title);
                mState = STATE_EDIT;
          }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate menu from XML resource
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.editor_options_menu, menu);

        // Only add extra menu items for a saved todo 
        if (mState == STATE_EDIT) {
            Intent intent = new Intent(null, mUri);
            intent.addCategory(Intent.CATEGORY_ALTERNATIVE);
            menu.addIntentOptions(Menu.CATEGORY_ALTERNATIVE, 0, 0,
                    new ComponentName(this, TodoEditor.class), null, intent, 0, null);
        }

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        // Check if todo has changed and enable/disable the revert option
        int colContentIndex = mCursor.getColumnIndex(NotePad.Todos.COLUMN_NAME_DESCRIPTION);
        String savedContent = mCursor.getString(colContentIndex);
        String currentContent = mContent.getText().toString();
        if (savedContent.equals(currentContent)) {
            menu.findItem(R.id.menu_revert).setVisible(false);
        } else {
            menu.findItem(R.id.menu_revert).setVisible(true);
        }
        return super.onPrepareOptionsMenu(menu);
    }
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle all of the possible menu actions.
        int id = item.getItemId();
        if(id== R.id.menu_save) {
            String title = mTitle.getText().toString();
            String content = mContent.getText().toString();
            updateTodo(title, content, null);
            finish();
        } else if (id == R.id.menu_delete) {
            deleteTodo();
            finish();
        } else if (id == R.id.menu_revert) {
            cancelTodo();
        }
        return super.onOptionsItemSelected(item);
    }

    private final void updateTodo(String title, String content, String displayTitle) {

        // Sets up a map to contain values to be updated in the provider.
        ContentValues values = new ContentValues();
        values.put(NotePad.Todos.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());

        // If the action is to insert a new todo, this creates an initial title for it.
        if (mState == STATE_INSERT) {

            // If no title was provided as an argument, create one from the todo text.
            if (displayTitle == null) {
  
                // Get the todo's length
                int length = title.length();

                displayTitle = title.substring(0, Math.min(30, length));
                if (length > 30) {
                    int lastSpace = displayTitle.lastIndexOf(' ');
                    if (lastSpace > 0) {
                        displayTitle = displayTitle.substring(0, lastSpace);
                    }
                }
            }
            // In the values map, sets the value of the title
            values.put(NotePad.Todos.COLUMN_NAME_TITLE, displayTitle);
        } else if (title != null) {
            // In the values map, sets the value of the title
            values.put(NotePad.Todos.COLUMN_NAME_TITLE, title);
        }

        // This puts the desired todo title into the map.
        if (title != null) {
            values.put(NotePad.Todos.COLUMN_NAME_TITLE, title);
        }

        // This puts the desired todo content into the map.
        values.put(NotePad.Todos.COLUMN_NAME_DESCRIPTION, content);
        
        // This puts the due date into the map.
        if (mDueDate > 0) {
            values.put(NotePad.Todos.COLUMN_NAME_DUE_DATE, mDueDate);
        } else {
            values.putNull(NotePad.Todos.COLUMN_NAME_DUE_DATE);
        }
        
        // This puts the priority into the map.
        int priority = NotePad.Todos.PRIORITY_MEDIUM; // Default to medium
        int spinnerPosition = mPrioritySpinner.getSelectedItemPosition();
        switch (spinnerPosition) {
            case 0: // High
                priority = NotePad.Todos.PRIORITY_HIGH;
                break;
            case 1: // Medium
                priority = NotePad.Todos.PRIORITY_MEDIUM;
                break;
            case 2: // Low
                priority = NotePad.Todos.PRIORITY_LOW;
                break;
            default:
                priority = NotePad.Todos.PRIORITY_MEDIUM;
                break;
        }
        values.put(NotePad.Todos.COLUMN_NAME_PRIORITY, priority);
        
        // This puts the completion status into the map.
        int completed = mCompleted.isChecked() ? 1 : 0;
        values.put(NotePad.Todos.COLUMN_NAME_COMPLETED, completed);

        getContentResolver().update(
                mUri,    // The URI for the record to update.
                values,  // The map of column names and new values to apply to them.
                null,    // No selection criteria are used, so no where columns are necessary.
                null     // No where columns are used, so no where arguments are necessary.
            );
    }
    private final void cancelTodo() {
        if (mCursor != null) {
            if (mState == STATE_EDIT) {
                // Put the original todo text back into the database
                mCursor.close();
                mCursor = null;
                ContentValues values = new ContentValues();
                values.put(NotePad.Todos.COLUMN_NAME_DESCRIPTION, mOriginalContent);
                getContentResolver().update(mUri, values, null, null);
            } else if (mState == STATE_INSERT) {
                // We inserted an empty todo, make sure to delete it
                deleteTodo();
            }
        }
        setResult(RESULT_CANCELED);
        finish();
    }

    private final void deleteTodo() {
        if (mCursor != null) {
            mCursor.close();
            mCursor = null;
            getContentResolver().delete(mUri, null, null);
            mTitle.setText("");
            mContent.setText("");
        }
    }

    private void showDatePicker() {
        // Get current date if there's already a due date set
        Calendar calendar = Calendar.getInstance();
        if (mDueDate > 0) {
            calendar.setTimeInMillis(mDueDate);
        }
        
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        
        DatePickerDialog datePickerDialog = new DatePickerDialog(
            this,
            new DatePickerDialog.OnDateSetListener() {
                @Override
                public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(year, month, dayOfMonth);
                    mDueDate = selectedDate.getTimeInMillis();
                    updateDueDateButton();
                }
            },
            year, month, day);
        
        datePickerDialog.show();
    }

    private void updateDueDateButton() {
        if (mDueDate > 0) {
            mDueDateButton.setText(mDateFormat.format(mDueDate));
        } else {
            mDueDateButton.setText(R.string.todo_no_due_date);
        }
    }

    public static class LinedEditText extends EditText {
        private Paint mPaint;

        public LinedEditText(Context context) {
            super(context);
            initPaint();
        }

        public LinedEditText(Context context, AttributeSet attrs) {
            super(context, attrs);
            initPaint();
        }

        public LinedEditText(Context context, AttributeSet attrs, int defStyle) {
            super(context, attrs, defStyle);
            initPaint();
        }

        private void initPaint() {
            // Initialize the paint for drawing lines
            mPaint = new Paint();
            mPaint.setColor(Color.BLACK); // Line color
            mPaint.setStyle(Paint.Style.STROKE);
            mPaint.setStrokeWidth(1f); // Line thickness
        }

        @Override
        protected void onDraw(Canvas canvas) {
            // Draw the existing text
            super.onDraw(canvas);

            int count = getLineCount();
            Rect r = new Rect();
            for (int i = 0; i < count; i++) {
                int baseline = getLineBounds(i, r);
                // Draw underline (at the bottom of each line of text)
                canvas.drawLine(r.left, baseline + 1, r.right, baseline + 1, mPaint);
            }
        }
    }
}