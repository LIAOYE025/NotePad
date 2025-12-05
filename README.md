# NotePad8 AC

一个功能丰富的Android笔记应用，基于Google官方NotePad示例扩展而来，增加了分类管理和待办事项功能。
## 目录

- [应用概述](#应用概述)
- [功能特性](#功能特性)
- [技术架构](#技术架构)
- [核心代码解析](#核心代码解析)
- [系统要求](#系统要求)
- [安装与运行](#安装与运行)
- [项目结构](#项目结构)
- [使用说明](#使用说明)
- [开发说明](#开发说明)

## 应用概述

NotePad8 AC是一个功能完备的Android笔记应用，不仅支持基本的笔记创建和编辑功能，还增加了分类管理和待办事项两大核心功能。应用采用SQLite数据库存储数据，通过ContentProvider提供统一的数据访问接口，实现了良好的数据管理和用户体验。

## 功能特性

### 笔记管理
- ✏️ **创建笔记**：支持创建新笔记，自动记录创建和修改时间
- 📝 **富文本编辑**：提供带行号的文本编辑器，支持自动大写首字母
- 🏷️ **分类管理**：为笔记分配分类，便于组织和管理
- 🔍 **搜索功能**：支持按标题和内容搜索笔记
- 📅 **时间戳**：显示笔记的创建和修改时间

### 分类管理
- 📁 **创建分类**：支持创建自定义分类
- ✏️ **编辑分类**：修改分类名称和属性
- 🗑️ **删除分类**：删除不需要的分类
- 🔗 **关联笔记**：将笔记与分类关联，便于组织

### 待办事项
- ✅ **创建待办**：创建带有标题和描述的待办事项
- 📅 **截止日期**：为待办事项设置截止日期，过期自动标红
- 🎯 **优先级设置**：三级优先级（高/中/低），用不同颜色标识
- ✅ **完成状态**：标记待办事项的完成状态
- 📊 **状态筛选**：按状态筛选（全部/进行中/已完成/已过期）
- 🔍 **搜索功能**：支持按标题和描述搜索待办事项
## 技术架构

### 数据模型

应用采用SQLite数据库存储数据，通过ContentProvider提供统一的数据访问接口。主要数据表包括：

1. **notes表**：存储笔记信息
   - _ID：主键
   - title：笔记标题
   - note：笔记内容
   - created：创建时间
   - modified：修改时间
   - category_id：所属分类ID

2. **categories表**：存储分类信息
   - _ID：主键
   - name：分类名称
   - created：创建时间
   - modified：修改时间

3. **todos表**：存储待办事项信息
   - _ID：主键
   - title：待办标题
   - description：待办描述
   - created：创建时间
   - modified：修改时间
   - due_date：截止日期
   - completed：完成状态
   - priority：优先级（0-高，1-中，2-低）

### 核心组件

1. **NotePadProvider**：内容提供者，管理SQLite数据库操作
   - 支持三种数据表的CRUD操作
   - 使用UriMatcher处理不同类型的URI请求
   - 实现了数据投影映射和查询优化

2. **NotesList**：笔记列表界面
   - 使用LoaderManager异步加载数据
   - 实现了搜索和分类筛选功能
   - 自定义适配器显示笔记标题、修改时间和分类

3. **NoteEditor**：笔记编辑界面
   - 使用自定义LinedEditText实现带行号的编辑器
   - 支持保存和撤销操作
   - 自动保存功能

4. **CategoriesList**：分类列表界面
   - 管理所有分类
   - 支持创建、编辑和删除分类

5. **TodoList**：待办事项列表界面
   - 使用LoaderManager异步加载数据
   - 实现搜索和筛选功能
   - 自定义适配器显示待办事项的优先级、截止日期和完成状态

## 核心代码解析

### 数据契约类 (NotePad.java)

NotePad类定义了应用的数据契约，包括所有表名、列名和URI常量。这是数据访问的基础，确保整个应用使用一致的常量引用。

```java
// 笔记表定义
public static final class Notes implements BaseColumns {
    public static final String TABLE_NAME = "notes";
    public static final Uri CONTENT_URI = Uri.parse(SCHEME + AUTHORITY + PATH_NOTES);
    public static final String COLUMN_NAME_TITLE = "title";
    public static final String COLUMN_NAME_NOTE = "note";
    public static final String COLUMN_NAME_CATEGORY_ID = "category_id";
    // ... 其他列定义
}

// 分类表定义
public static final class Categories implements BaseColumns {
    public static final String TABLE_NAME = "categories";
    public static final String COLUMN_NAME_CATEGORY_NAME = "name";
    // ... 其他列定义
}

// 待办事项表定义
public static final class Todos implements BaseColumns {
    public static final String TABLE_NAME = "todos";
    public static final String COLUMN_NAME_TITLE = "title";
    public static final String COLUMN_NAME_PRIORITY = "priority";
    public static final int PRIORITY_HIGH = 2;
    public static final int PRIORITY_MEDIUM = 1;
    public static final int PRIORITY_LOW = 0;
    // ... 其他列定义
}
```

### 内容提供者 (NotePadProvider.java)

NotePadProvider是应用的数据访问层，负责管理SQLite数据库和处理所有数据请求。

```java
public class NotePadProvider extends ContentProvider {
    // 数据库帮助类
    private static class DatabaseHelper extends SQLiteOpenHelper {
        @Override
        public void onCreate(SQLiteDatabase db) {
            // 创建笔记表
            db.execSQL("CREATE TABLE " + NotePad.Notes.TABLE_NAME + " ("
                    + NotePad.Notes._ID + " INTEGER PRIMARY KEY,"
                    + NotePad.Notes.COLUMN_NAME_TITLE + " TEXT,"
                    + NotePad.Notes.COLUMN_NAME_NOTE + " TEXT,"
                    + NotePad.Notes.COLUMN_NAME_CREATE_DATE + " INTEGER,"
                    + NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE + " INTEGER,"
                    + "category_id INTEGER"
                    + ");");
            
            // 创建分类表
            db.execSQL("CREATE TABLE " + NotePad.Categories.TABLE_NAME + " ("
                    + NotePad.Categories._ID + " INTEGER PRIMARY KEY,"
                    + NotePad.Categories.COLUMN_NAME_CATEGORY_NAME + " TEXT NOT NULL,"
                    + NotePad.Categories.COLUMN_NAME_CREATE_DATE + " INTEGER,"
                    + NotePad.Categories.COLUMN_NAME_MODIFICATION_DATE + " INTEGER"
                    + ");");
            
            // 创建待办事项表
            db.execSQL("CREATE TABLE " + NotePad.Todos.TABLE_NAME + " ("
                    + NotePad.Todos._ID + " INTEGER PRIMARY KEY,"
                    + NotePad.Todos.COLUMN_NAME_TITLE + " TEXT,"
                    + NotePad.Todos.COLUMN_NAME_DESCRIPTION + " TEXT,"
                    + NotePad.Todos.COLUMN_NAME_CREATE_DATE + " INTEGER,"
                    + NotePad.Todos.COLUMN_NAME_MODIFICATION_DATE + " INTEGER,"
                    + NotePad.Todos.COLUMN_NAME_DUE_DATE + " INTEGER,"
                    + NotePad.Todos.COLUMN_NAME_COMPLETED + " INTEGER,"
                    + NotePad.Todos.COLUMN_NAME_PRIORITY + " INTEGER"
                    + ");");
        }
    }
    
    // 查询方法
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, 
            String[] selectionArgs, String sortOrder) {
        // 构建查询
        SQLiteQueryBuilder qb = new SQLiteQueryBuilder();
        
        // 根据URI类型设置表
        switch (sUriMatcher.match(uri)) {
            case NOTES:
                qb.setTables(NotePad.Notes.TABLE_NAME);
                qb.setProjectionMap(sNotesProjectionMap);
                break;
            case CATEGORIES:
                qb.setTables(NotePad.Categories.TABLE_NAME);
                qb.setProjectionMap(sCategoriesProjectionMap);
                break;
            case TODOS:
                qb.setTables(NotePad.Todos.TABLE_NAME);
                qb.setProjectionMap(sTodosProjectionMap);
                break;
            // ... 其他URI类型处理
        }
        
        // 执行查询
        Cursor c = qb.query(mOpenHelper.getReadableDatabase(), 
                projection, selection, selectionArgs, null, null, sortOrder);
        
        // 设置通知URI
        c.setNotificationUri(getContext().getContentResolver(), uri);
        return c;
    }
}
```

### 笔记列表 (NotesList.java)

NotesList类是笔记列表的主界面，实现了搜索、分类筛选和笔记管理功能。

```java
public class NotesList extends ListActivity implements LoaderManager.LoaderCallbacks<Cursor> {
    // 自定义适配器，用于显示笔记列表
    mAdapter = new SimpleCursorAdapter(
              this,                             // The Context for the ListView
              R.layout.noteslist_item_with_category, // Points to the XML for a list item
              null,                             // Initially no cursor
              dataColumns,
              viewIDs
      ) {
        @Override
        public void setViewText(TextView v, String text) {
            // 自定义视图文本显示逻辑
            if (v.getId() == android.R.id.text2) {
                // 格式化日期显示
                long timestamp = Long.parseLong(text);
                CharSequence formattedDate = DateFormat.format("yyyy-MM-dd HH:mm:ss", timestamp);
                v.setText(formattedDate);
            } else if (v.getId() == R.id.category) {
                // 显示分类名称
                long categoryId = Long.parseLong(text);
                if (categoryId == -1 || categoryId == 0) {
                    v.setText(getString(R.string.menu_uncategorized));
                } else {
                    String categoryName = mCategoryMap.get(categoryId);
                    v.setText(categoryName);
                }
            } else {
                super.setViewText(v, text);
            }
        }
    };
    
    // 搜索功能实现
    private void searchNotes(String query) {
        mSearchQuery = query;
        refreshNotes();
    }
    
    // 按分类筛选笔记
    private void filterByCategory(long categoryId) {
        mCurrentCategoryId = categoryId;
        refreshNotes();
    }
}
```

### 待办事项列表 (TodoList.java)

TodoList类是待办事项列表的主界面，实现了搜索、筛选和待办事项管理功能。

```java
public class TodoList extends ListActivity implements LoaderManager.LoaderCallbacks<Cursor> {
    // 自定义适配器，用于显示待办事项列表
    mAdapter = new SimpleCursorAdapter(
              this,
              R.layout.todoslist_item,
              null,
              dataColumns,
              viewIDs
      ) {
        @Override
        public void setViewText(TextView v, String text) {
            if (v.getId() == android.R.id.text2) {
                // 格式化截止日期显示
                long timestamp = Long.parseLong(text);
                if (timestamp > 0) {
                    CharSequence formattedDate = DateFormat.format("yyyy-MM-dd", timestamp);
                    v.setText("Due: " + formattedDate);
                    
                    // 根据截止日期设置颜色
                    Calendar now = Calendar.getInstance();
                    Calendar dueDate = Calendar.getInstance();
                    dueDate.setTimeInMillis(timestamp);
                    
                    if (dueDate.before(now)) {
                        v.setTextColor(0xFFFF0000); // 红色表示过期
                    } else if (dueDate.equals(now)) {
                        v.setTextColor(0xFFFFA500); // 橙色表示今天到期
                    }
                } else {
                    v.setText("No due date");
                }
            } else if (v.getId() == R.id.priority_indicator) {
                // 根据优先级设置颜色
                int priority = Integer.parseInt(text);
                int priorityColor;
                switch (priority) {
                    case 0: // 高优先级
                        priorityColor = 0xFFFF0000;
                        break;
                    case 1: // 中优先级
                        priorityColor = 0xFFFFA500;
                        break;
                    case 2: // 低优先级
                        priorityColor = 0xFF00AA00;
                        break;
                    default:
                        priorityColor = 0xFFFFA500;
                        break;
                }
                v.setBackgroundColor(priorityColor);
            } else if (v.getId() == R.id.completed_indicator) {
                // 显示完成状态
                int completed = Integer.parseInt(text);
                if (completed == 1) {
                    v.setText("✓");
                    v.setTextColor(0xFF00AA00); // 绿色表示已完成
                } else {
                    v.setText("○");
                    v.setTextColor(0xFFAAAAAA); // 灰色表示未完成
                }
            } else {
                super.setViewText(v, text);
            }
        }
    };
}
```

## 系统要求

- **最低Android版本**：API 11 (Android 3.0)
- **目标Android版本**：API 23 (Android 6.0)
- **开发工具**：Android Studio
- **构建工具**：Gradle

## 安装与运行

1. **克隆项目**
   ```bash
   git clone [项目仓库地址]
   cd NotePad8-AC
   ```

2. **使用Android Studio打开**
   - 启动Android Studio
   - 选择"Open an existing Android Studio project"
   - 选择项目根目录

3. **同步项目**
   - 等待Gradle同步完成
   - 确保所有依赖项正确下载

4. **运行应用**
   - 连接Android设备或启动模拟器
   - 点击工具栏上的运行按钮
   - 选择目标设备

## 项目结构

```
app/
├── src/main/
│   ├── java/com/example/android/notepad/
│   │   ├── NotesList.java          # 笔记列表活动
│   │   ├── NoteEditor.java         # 笔记编辑器
│   │   ├── CategoriesList.java     # 分类列表活动
│   │   ├── CategoryEditor.java     # 分类编辑器
│   │   ├── TodoList.java           # 待办事项列表活动
│   │   ├── TodoEditor.java         # 待办事项编辑器
│   │   ├── NotePadProvider.java    # 数据提供者
│   │   ├── NotePad.java            # 数据契约和常量
│   │   ├── TitleEditor.java         # 标题编辑器
│   │   └── NotesLiveFolder.java    # 实时文件夹功能
│   ├── res/
│   │   ├── layout/                 # 布局文件
│   │   │   ├── note_editor.xml     # 笔记编辑界面
│   │   │   ├── todo_editor.xml     # 待办事项编辑界面
│   │   │   ├── noteslist_item.xml  # 笔记列表项布局
│   │   │   └── ...                 # 其他布局文件
│   │   ├── menu/                   # 菜单资源
│   │   │   ├── list_options_menu.xml
│   │   │   ├── editor_options_menu.xml
│   │   │   └── ...                 # 其他菜单文件
│   │   ├── values/                 # 字符串和数组资源
│   │   │   ├── strings.xml         # 字符串资源
│   │   │   └── arrays.xml          # 数组资源
│   │   └── drawable/               # 图片资源
│   └── AndroidManifest.xml         # 应用清单文件
├── build.gradle                    # 应用构建配置
└── ...                             # 其他项目文件
```

## 使用说明

### 笔记功能

1. **查看笔记列表**
   - 启动应用后进入笔记列表界面
   - 列表显示所有笔记的标题、修改时间和分类

   <img src="screenshots/notes_page.png" alt="笔记页面" width="30%">

2. **创建新笔记**
   - 点击菜单中的"New note"或使用快捷键
   - 输入笔记内容
   - 点击保存按钮或使用返回键自动保存

   <img src="screenshots/notes_editor.png" alt="笔记编写页面" width="30%">

3. **编辑笔记**
   - 点击列表中的笔记项
   - 在编辑器中修改内容
   - 保存更改

4. **管理分类**
   - 在编辑笔记时选择分类
   - 或通过菜单进入分类管理界面

   <img src="screenshots/notes_categories.png" alt="笔记分类" width="30%">

   <img src="screenshots/notes_categorize.png" alt="对笔记进行归类" width="30%">

5. **搜索笔记**
   - 使用搜索框输入关键词
   - 系统会实时过滤显示匹配的笔记

   <img src="screenshots/notes_search.png" alt="笔记搜索" width="30%">

### 分类功能

1. **查看分类列表**
   - 通过菜单选择"Categories"进入分类管理

2. **创建分类**
   - 点击"New category"
   - 输入分类名称
   - 保存分类

   <img src="screenshots/add_category.png" alt="添加分类" width="30%">

3. **编辑分类**
   - 点击列表中的分类项
   - 修改分类名称
   - 保存更改

   <img src="screenshots/edit_add_category.png" alt="修改或添加分类" width="30%">

4. **删除分类**
   - 长按分类项打开上下文菜单
   - 选择删除选项

### 待办事项功能

1. **查看待办列表**
   - 通过菜单选择"Todos"进入待办事项列表

   <img src="screenshots/todos_page.png" alt="代办页面" width="30%">

2. **创建待办事项**
   - 点击"New Todo"
   - 填写标题和描述
   - 设置截止日期和优先级
   - 保存待办事项

   <img src="screenshots/add_todo_page.png" alt="添加代办页面" width="30%">

   <img src="screenshots/todos_editor.png" alt="编写代办" width="30%">

3. **管理待办事项**
   - 点击列表项编辑待办事项
   - 使用复选框标记完成状态
   - 长按打开上下文菜单进行复制或删除

   <img src="screenshots/todos_updated.png" alt="代办更新后页面" width="30%">

   <img src="screenshots/todos_check.png" alt="可对代办进行勾选 表示已经完成" width="30%">

4. **筛选待办事项**
   - 使用菜单选项按状态筛选
   
   <img src="screenshots/todos_search.png" alt="代办搜索" width="30%">

## 开发说明

### 技术特点

1. **MVC架构**：清晰分离数据模型、视图和控制器
2. **异步加载**：使用LoaderManager实现数据的异步加载
3. **自定义视图**：实现带行号的文本编辑器
4. **响应式UI**：适配不同屏幕尺寸和方向
5. **数据持久化**：使用SQLite数据库和ContentProvider

### 扩展功能

相比原始Google NotePad示例，本项目增加了以下功能：
1. **分类系统**：完整的分类管理功能
2. **待办事项**：功能完备的待办事项管理系统
3. **UI优化**：改进的用户界面和交互体验
4. **搜索功能**：增强的搜索和筛选能力
