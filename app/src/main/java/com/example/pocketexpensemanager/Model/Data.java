package com.example.pocketexpensemanager.Model;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Data {

    private long amount;
    private String type;
    private String note;
    private String id;
    private String date;        // "Apr 19, 2024"
    private String yearMonth;
    private String fullDate;
    private long timestamp;


    public Data(long amount, String type, String note, String id, String date,
                String yearMonth, String fullDate, long timestamp) {
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.id = id;
        this.date = date;
        this.yearMonth = yearMonth;
        this.fullDate = fullDate;
        this.timestamp = timestamp;
    }


    public Data(long amount, String type, String note, String id, String date) {
        this.amount = amount;
        this.type = type;
        this.note = note;
        this.id = id;
        this.date = date;

        try {
            SimpleDateFormat inFmt = new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH);
            SimpleDateFormat ymFmt = new SimpleDateFormat("yyyy-MM", Locale.US);
            SimpleDateFormat fdFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

            Date parsed = inFmt.parse(date);
            if (parsed != null) {
                this.yearMonth = ymFmt.format(parsed);
                this.fullDate = fdFmt.format(parsed);
                this.timestamp = parsed.getTime();
            } else {
                this.yearMonth = null;
                this.fullDate = null;
                this.timestamp = System.currentTimeMillis();
            }
        } catch (Exception e) {
            this.yearMonth = null;
            this.fullDate = null;
            this.timestamp = System.currentTimeMillis();
        }
    }


    public Data() { }

    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getYearMonth() { return yearMonth; }
    public void setYearMonth(String yearMonth) { this.yearMonth = yearMonth; }

    public String getFullDate() { return fullDate; }
    public void setFullDate(String fullDate) { this.fullDate = fullDate; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
