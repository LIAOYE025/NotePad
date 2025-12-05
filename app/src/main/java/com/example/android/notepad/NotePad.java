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

import android.net.Uri;
import android.provider.BaseColumns;

public final class NotePad {
    public static final String AUTHORITY = "com.google.provider.NotePad";

    private NotePad() {
    }

    public static final class Notes implements BaseColumns {

        private Notes() {}

        public static final String TABLE_NAME = "notes";

        private static final String SCHEME = "content://";

        private static final String PATH_NOTES = "/notes";

        private static final String PATH_NOTE_ID = "/notes/";

        public static final int NOTE_ID_PATH_POSITION = 1;

        private static final String PATH_LIVE_FOLDER = "/live_folders/notes";

        public static final Uri CONTENT_URI =  Uri.parse(SCHEME + AUTHORITY + PATH_NOTES);

        public static final Uri CONTENT_ID_URI_BASE
            = Uri.parse(SCHEME + AUTHORITY + PATH_NOTE_ID);

        public static final Uri CONTENT_ID_URI_PATTERN
            = Uri.parse(SCHEME + AUTHORITY + PATH_NOTE_ID + "/#");

        public static final Uri LIVE_FOLDER_URI
            = Uri.parse(SCHEME + AUTHORITY + PATH_LIVE_FOLDER);

        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/vnd.google.note";
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.google.note";

        public static final String DEFAULT_SORT_ORDER = "modified DESC";


        public static final String COLUMN_NAME_TITLE = "title";


        public static final String COLUMN_NAME_NOTE = "note";


        public static final String COLUMN_NAME_CREATE_DATE = "created";

        public static final String COLUMN_NAME_MODIFICATION_DATE = "modified";
        
        public static final String COLUMN_NAME_CATEGORY_ID = "category_id";

    }


    public static final class Categories implements BaseColumns {


        private Categories() {}


        public static final String TABLE_NAME = "categories";

        private static final String SCHEME = "content://";


        private static final String PATH_CATEGORIES = "/categories";


        private static final String PATH_CATEGORY_ID = "/categories/";

        public static final int CATEGORY_ID_PATH_POSITION = 1;

        public static final Uri CONTENT_URI =  Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORIES);

        public static final Uri CONTENT_ID_URI_BASE
            = Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORY_ID);

        public static final Uri CONTENT_ID_URI_PATTERN
            = Uri.parse(SCHEME + AUTHORITY + PATH_CATEGORY_ID + "/#");

        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/vnd.google.category";

        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.google.category";

        public static final String DEFAULT_SORT_ORDER = "name ASC";
        public static final String COLUMN_NAME_CATEGORY_NAME = "name";

        public static final String COLUMN_NAME_CREATE_DATE = "created";

        public static final String COLUMN_NAME_MODIFICATION_DATE = "modified";
    }

    public static final class Todos implements BaseColumns {

        private Todos() {}

        public static final String TABLE_NAME = "todos";

        private static final String SCHEME = "content://";

        private static final String PATH_TODOS = "/todos";

        private static final String PATH_TODO_ID = "/todos/";

        public static final int TODO_ID_PATH_POSITION = 1;

        public static final Uri CONTENT_URI =  Uri.parse(SCHEME + AUTHORITY + PATH_TODOS);

        public static final Uri CONTENT_ID_URI_BASE
            = Uri.parse(SCHEME + AUTHORITY + PATH_TODO_ID);

        public static final Uri CONTENT_ID_URI_PATTERN
            = Uri.parse(SCHEME + AUTHORITY + PATH_TODO_ID + "/#");

        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/vnd.google.todo";

        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/vnd.google.todo";

        public static final String DEFAULT_SORT_ORDER = "created DESC";

        public static final String COLUMN_NAME_TITLE = "title";
        public static final String COLUMN_NAME_DESCRIPTION = "description";

        public static final String COLUMN_NAME_CREATE_DATE = "created";

        public static final String COLUMN_NAME_MODIFICATION_DATE = "modified";

        public static final String COLUMN_NAME_DUE_DATE = "due_date";

        public static final String COLUMN_NAME_COMPLETED = "completed";

        public static final String COLUMN_NAME_PRIORITY = "priority";
        
        public static final int PRIORITY_LOW = 0;
        public static final int PRIORITY_MEDIUM = 1;
        public static final int PRIORITY_HIGH = 2;

    }
}