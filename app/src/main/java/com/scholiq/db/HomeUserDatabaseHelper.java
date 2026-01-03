package com.scholiq.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.google.gson.Gson;
import com.scholiq.dto.HomeUser;

public class HomeUserDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "MyAppDatabase.db";
    private static final int DATABASE_VERSION = 1;

    private static final String TABLE_USER = "homeUser";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_USER_DATA = "userData";

    public HomeUserDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_USER_TABLE = "CREATE TABLE " + TABLE_USER + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_USER_DATA + " TEXT)";
        db.execSQL(CREATE_USER_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USER);
        onCreate(db);
    }

    // Save User
    public void saveUser(HomeUser user) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();

        Gson gson = new Gson();
        String userJson = gson.toJson(user);
        values.put(COLUMN_USER_DATA, userJson);

        db.insert(TABLE_USER, null, values);
        db.close();
    }

    // Get User
    public HomeUser getUser() {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_USER + " ORDER BY " + COLUMN_ID + " DESC LIMIT 1";
        Cursor cursor = db.rawQuery(query, null);

        HomeUser user = null;
        if (cursor.moveToFirst()) {
            String userJson = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_USER_DATA));
            Gson gson = new Gson();
            user = gson.fromJson(userJson, HomeUser.class);
        }
        cursor.close();
        db.close();
        return user;
    }
}