package com.rudra.dialer;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private FrameLayout content;
    private final StringBuilder number = new StringBuilder();
    private TextView numberView;
    private TextView nameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        BottomNavigationView nav = new BottomNavigationView(this);
        Menu m = nav.getMenu();
        m.add(0, 1, 0, "Favourites").setIcon(R.drawable.ic_star);
        m.add(0, 2, 1, "Recents").setIcon(R.drawable.ic_recents);
        m.add(0, 3, 2, "Contacts").setIcon(R.drawable.ic_contacts);
        m.add(0, 4, 3, "Keypad").setIcon(R.drawable.ic_keypad);
        m.add(0, 5, 4, "Settings").setIcon(R.drawable.ic_settings);
        nav.setItemIconTintList(null);
        nav.setOnItemSelectedListener((MenuItem item) -> {
            show(item.getItemId());
            return true;
        });
        root.addView(nav, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        askPermissions();
        nav.setSelectedItemId(4);
    }

    private void askPermissions() {
        List<String> need = new ArrayList<>();
        String[] all = {
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_PHONE_STATE
        };
        for (String p : all) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                need.add(p);
            }
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!need.isEmpty()) {
            ActivityCompat.requestPermissions(this, need.toArray(new String[0]), 10);
        }
    }

    private void show(int id) {
        content.removeAllViews();
        if (id == 1) content.addView(favouritesView());
        else if (id == 2) content.addView(recentsView());
        else if (id == 3) content.addView(contactsView());
        else if (id == 4) content.addView(keypadView());
        else content.addView(settingsView());
    }

    private View titled(String title, View body) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(30);
        t.setPadding(40, 60, 40, 20);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        l.addView(t);
        l.addView(body, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return l;
    }

    private boolean has(String perm) {
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED;
    }

    private View listOf(List<String> items, List<String> numbers) {
        ListView lv = new ListView(this);
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items));
        lv.setOnItemClickListener((p, v, pos, id) -> call(numbers.get(pos)));
        return lv;
    }

    private View favouritesView() {
        List<String> names = new ArrayList<>();
        List<String> nums = new ArrayList<>();
        if (has(Manifest.permission.READ_CONTACTS)) {
            Cursor c = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    ContactsContract.CommonDataKinds.Phone.STARRED + "=1", null,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            if (c != null) {
                while (c.moveToNext()) {
                    names.add(c.getString(0) + "   " + c.getString(1));
                    nums.add(c.getString(1));
                }
                c.close();
            }
        }
        if (names.isEmpty()) names.add("No favourites yet");
        return titled("Favourites", listOf(names, nums));
    }

    private View recentsView() {
        List<String> items = new ArrayList<>();
        List<String> nums = new ArrayList<>();
        if (has(Manifest.permission.READ_CALL_LOG)) {
            Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE},
                    null, null, CallLog.Calls.DATE + " DESC");
            if (c != null) {
                int count = 0;
                while (c.moveToNext() && count < 50) {
                    String name = c.getString(0);
                    String num = c.getString(1);
                    int type = c.getInt(2);
                    String tag = type == CallLog.Calls.MISSED_TYPE ? "  (missed)"
                            : type == CallLog.Calls.OUTGOING_TYPE ? "  (outgoing)" : "";
                    items.add((name == null || name.isEmpty() ? num : name) + tag);
                    nums.add(num);
                    count++;
                }
                c.close();
            }
        }
        if (items.isEmpty()) items.add("No recent calls");
        return titled("Recents", listOf(items, nums));
    }

    private View contactsView() {
        List<String> items = new ArrayList<>();
        List<String> nums = new ArrayList<>();
        if (has(Manifest.permission.READ_CONTACTS)) {
            Cursor c = getContentResolver().query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
            if (c != null) {
                while (c.moveToNext()) {
                    items.add(c.getString(0));
                    nums.add(c.getString(1));
                }
                c.close();
            }
        }
        if (items.isEmpty()) items.add("No contacts");
        return titled("Contacts", listOf(items, nums));
    }

    private String lookupName(String num) {
        if (num.length() < 3 || !has(Manifest.permission.READ_CONTACTS)) return "";
        Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(num));
        Cursor c = getContentResolver().query(uri,
                new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
        String r = "";
        if (c != null) {
            if (c.moveToFirst()) r = c.getString(0);
            c.close();
        }
        return r;
    }

    private View keypadView() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(24, 40, 24, 24);

        nameView = new TextView(this);
        nameView.setTextSize(18);
        nameView.setGravity(Gravity.CENTER);
        nameView.setTextColor(0xFF8E8E93);
        numberView = new TextView(this);
        numberView.setTextSize(36);
        numberView.setGravity(Gravity.CENTER);
        numberView.setText(number.toString());

        l.addView(numberView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 140));
        l.addView(nameView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 80));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (String k : keys) {
            Button b = new Button(this);
            b.setText(k);
            b.setTextSize(24);
            b.setOnClickListener(v -> {
                number.append(k);
                refreshNumber();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0;
            p.height = 160;
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            grid.addView(b, p);
        }
        l.addView(grid);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 24, 0, 0);

        Button callBtn = new Button(this);
        callBtn.setText("Call");
        callBtn.setTextColor(0xFFFFFFFF);
        callBtn.setBackgroundColor(0xFF34C759);
        callBtn.setOnClickListener(v -> call(number.toString()));
        row.addView(callBtn, new LinearLayout.LayoutParams(0, 160, 2f));

        Button del = new Button(this);
        del.setText("Delete");
        del.setOnClickListener(v -> {
            if (number.length() > 0) {
                number.deleteCharAt(number.length() - 1);
                refreshNumber();
            }
        });
        row.addView(del, new LinearLayout.LayoutParams(0, 160, 1f));
        l.addView(row);
        return l;
    }

    private void refreshNumber() {
        numberView.setText(number.toString());
        nameView.setText(lookupName(number.toString()));
    }

    private View settingsView() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(40, 20, 40, 20);

        TextView info = new TextView(this);
        info.setTextSize(16);
        info.setText("Make this app your phone's default dialer so it handles all calls.");
        l.addView(info);

        Button b = new Button(this);
        b.setText("Set as default dialer");
        b.setOnClickListener(v -> requestDefaultDialer());
        l.addView(b);
        return titled("Settings", l);
    }

    private void requestDefaultDialer() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 20);
            }
        } else {
            Intent i = new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER);
            i.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName());
            startActivity(i);
        }
    }

    private void call(String num) {
        if (num == null || num.isEmpty()) return;
        if (!has(Manifest.permission.CALL_PHONE)) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE}, 11);
            return;
        }
        startActivity(new Intent(Intent.ACTION_CALL,
                Uri.parse("tel:" + Uri.encode(num))));
    }
}
