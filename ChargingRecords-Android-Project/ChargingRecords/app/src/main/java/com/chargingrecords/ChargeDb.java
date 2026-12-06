package com.chargingrecords;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;

public class ChargeDb extends SQLiteOpenHelper {
    public ChargeDb(Context c) { super(c, "charging_records.db", null, 1); }
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE sessions (_id INTEGER PRIMARY KEY AUTOINCREMENT, start_ms INTEGER, end_ms INTEGER, start_pct INTEGER, end_pct INTEGER, max_pct INTEGER, mode TEXT, plug TEXT, max_current INTEGER, max_voltage INTEGER, complete INTEGER)");
    }
    public void onUpgrade(SQLiteDatabase db,int a,int b) {}
    public long start(long time,int pct,String plug,String mode,int current,int voltage) {
        ContentValues v=new ContentValues(); v.put("start_ms",time); v.put("start_pct",pct);
        v.put("end_ms",time); v.put("end_pct",pct); v.put("max_pct",pct); v.put("plug",plug);
        v.put("mode",mode); v.put("max_current",current); v.put("max_voltage",voltage); v.put("complete",0);
        return getWritableDatabase().insert("sessions",null,v);
    }
    public void update(long id,long time,int pct,String mode,int current,int voltage,boolean done) {
        ContentValues v=new ContentValues(); v.put("end_ms",time); v.put("end_pct",pct);
        v.put("max_pct",pct); v.put("mode",mode); v.put("max_current",current);
        v.put("max_voltage",voltage); v.put("complete",done?1:0);
        getWritableDatabase().update("sessions",v,"_id=?",new String[]{String.valueOf(id)});
    }
    public Cursor all() { return getReadableDatabase().rawQuery("SELECT * FROM sessions ORDER BY start_ms DESC",null); }
    public Cursor latest() { return getReadableDatabase().rawQuery("SELECT * FROM sessions ORDER BY start_ms DESC LIMIT 1",null); }
    public int count() { Cursor c=getReadableDatabase().rawQuery("SELECT COUNT(*) FROM sessions",null); c.moveToFirst(); int n=c.getInt(0); c.close(); return n; }
}
