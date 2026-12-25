package com.rudra.dialer;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.BlockedNumberContract;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_DEFAULT_DIALER = 10;
    private static final int BLUE = Color.parseColor("#007AFF");
    private static final int GREY = Color.parseColor("#8E8E93");

    private FrameLayout content;
    private LinearLayout tabBar;
    private final StringBuilder number = new StringBuilder();
    private TextView numberView;
    private TextView matchView;
    private final String[] tabNames = {"Favourites", "Recents", "Contacts", "Keypad", "Settings"};
    private final int[] tabIcons = {
            R.drawable.tab_favourites,
            R.drawable.tab_recents,
            R.drawable.tab_contacts,
            R.drawable.tab_keypad,
            R.drawable.tab_settings
    };
    private final ImageView[] iconViews = new ImageView[5];
    private final TextView[] labelViews = new TextView[5];
    private int currentTab = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setBackgroundColor(Color.parseColor("#F2F2F7"));
        tabBar.setPadding(0, 20, 0, 20);
        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);

            ImageView icon = new ImageView(this);
            icon.setImageResource(tabIcons[i]);
            cell.addView(icon, new LinearLayout.LayoutParams(84, 84));

            TextView label = new TextView(this);
            label.setText(tabNames[i]);
            label.setTextSize(11);
            label.setGravity(Gravity.CENTER);
            cell.addView(label);

            cell.setOnClickListener(v -> showTab(index));
            iconViews[i] = icon;
            labelViews[i] = label;
            tabBar.addView(cell, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        root.addView(tabBar);

        setContentView(root);
        askPermissions();
        askDefaultDialer();
        showTab(3);
    }

    private void askDefaultDialer() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_DIALER)
                    && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER),
                        REQ_DEFAULT_DIALER);
            }
        } else {
            TelecomManager tm = (TelecomManager) getSystemService(Context.TELECOM_SERVICE);
            if (tm != null && !getPackageName().equals(tm.getDefaultDialerPackage())) {
                Intent i = new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER);
                i.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName());
                startActivityForResult(i, REQ_DEFAULT_DIALER);
            }
        }
    }

    private void askPermissions() {
        String[] perms;
        if (Build.VERSION.SDK_INT >= 33) {
            perms = new String[]{
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.READ_CALL_LOG,
                    Manifest.permission.POST_NOTIFICATIONS
            };
        } else {
            perms = new String[]{
                    Manifest.permission.CALL_PHONE,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.READ_CALL_LOG
            };
        }
        boolean need = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                need = true;
            }
        }
        if (need) {
            ActivityCompat.requestPermissions(this, perms, 1);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        showTab(currentTab);
    }

    private boolean has(String perm) {
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED;
    }

    private void showTab(int index) {
        currentTab = index;
        for (int i = 0; i < 5; i++) {
            int color = (i == index) ? BLUE : GREY;
            iconViews[i].setColorFilter(color);
            labelViews[i].setTextColor(color);
        }
        content.removeAllViews();
        if (index == 0) content.addView(buildFavourites());
        else if (index == 1) content.addView(buildRecents());
        else if (index == 2) content.addView(buildContacts());
        else if (index == 3) content.addView(buildKeypad());
        else content.addView(buildSettings());
    }

    private TextView title(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(32);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(48, 96, 48, 32);
        return t;
    }

    private TextView plainRow(String main, String sub) {
        TextView t = new TextView(this);
        t.setText(sub == null ? main : main + "\n" + sub);
        t.setTextSize(18);
        t.setPadding(48, 28, 48, 28);
        return t;
    }

    private TextView smallButton(String label, String color, View.OnClickListener l) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(15);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 28, 0, 28);
        t.setOnClickListener(l);
        return t;
    }

    private View personRow(final String main, final String sub, final String num,
                           final String nameOnly, boolean red) {
        final LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView text = plainRow(main, sub);
        if (red) text.setTextColor(Color.RED);
        top.addView(text, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView info = new TextView(this);
        info.setText("i");
        info.setTextSize(18);
        info.setTypeface(Typeface.DEFAULT_BOLD);
        info.setTextColor(BLUE);
        info.setGravity(Gravity.CENTER);
        info.setPadding(36, 0, 36, 0);
        top.addView(info, new LinearLayout.LayoutParams(140, 140));
        wrap.addView(top);

        final LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setBackgroundColor(Color.parseColor("#F2F2F7"));
        actions.setVisibility(View.GONE);
        actions.addView(smallButton("Call", "#34C759", v -> startCall(num)),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(smallButton("SMS", "#007AFF", v -> sendSms(num)),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(smallButton("Block", "#FF3B30", v -> blockNumber(num)),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        wrap.addView(actions);

        info.setOnClickListener(v -> actions.setVisibility(
                actions.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        return wrap;
    }

    private View buildFavourites() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(title("Favourites"));
        box.addView(plainRow("No favourites yet", null));
        return box;
    }

    private View buildSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(title("Settings"));
        box.addView(plainRow("Nothing here yet", null));
        return box;
    }

    private View buildRecents() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(title("Recents"));
        scroll.addView(box);

        if (!has(Manifest.permission.READ_CALL_LOG)) {
            box.addView(plainRow("Call log permission needed", null));
            return scroll;
        }

        Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI, null, null, null,
                CallLog.Calls.DATE + " DESC");
        if (c != null) {
            int count = 0;
            SimpleDateFormat f = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
            while (c.moveToNext() && count < 100) {
                String num = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER));
                String name = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME));
                int type = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.TYPE));
                long date = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DATE));
                String label = (name != null && name.length() > 0) ? name : num;
                box.addView(personRow(label, f.format(new Date(date)), num, name,
                        type == CallLog.Calls.MISSED_TYPE));
                count++;
            }
            c.close();
        }
        return scroll;
    }

    private View buildContacts() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(title("Contacts"));
        scroll.addView(box);

        if (!has(Manifest.permission.READ_CONTACTS)) {
            box.addView(plainRow("Contacts permission needed", null));
            return scroll;
        }

        Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
        if (c != null) {
            while (c.moveToNext()) {
                String name = c.getString(c.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                String num = c.getString(c.getColumnIndexOrThrow(
                        ContactsContract.CommonDataKinds.Phone.NUMBER));
                box.addView(personRow(name, num, num, name, false));
            }
            c.close();
        }
        return scroll;
    }

    private String findName(String digits) {
        if (digits.length() < 3 || !has(Manifest.permission.READ_CONTACTS)) return "";
        return CallService.nameFor(this, digits);
    }

    private View buildKeypad() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(24, 96, 24, 24);

        numberView = new TextView(this);
        numberView.setTextSize(36);
        numberView.setGravity(Gravity.CENTER);
        numberView.setText(number.toString());
        box.addView(numberView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        matchView = new TextView(this);
        matchView.setTextSize(14);
        matchView.setTextColor(Color.GRAY);
        matchView.setGravity(Gravity.CENTER);
        box.addView(matchView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 80));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (String k : keys) {
            Button b = new Button(this);
            b.setText(k);
            b.setTextSize(26);
            b.setBackgroundColor(Color.parseColor("#E9E9EB"));
            b.setOnClickListener(v -> {
                number.append(k);
                refreshNumber();
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0;
            p.height = 190;
            p.setMargins(14, 14, 14, 14);
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            grid.addView(b, p);
        }
        box.addView(grid);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, 24, 0, 0);

        View spacer = new View(this);
        row.addView(spacer, new LinearLayout.LayoutParams(0, 10, 1f));

        Button callBtn = new Button(this);
        callBtn.setText("Call");
        callBtn.setTextColor(Color.WHITE);
        callBtn.setBackgroundColor(Color.parseColor("#34C759"));
        callBtn.setOnClickListener(v -> startCall(number.toString()));
        row.addView(callBtn, new LinearLayout.LayoutParams(0, 190, 1f));

        Button delBtn = new Button(this);
        delBtn.setText("Delete");
        delBtn.setBackgroundColor(Color.TRANSPARENT);
        delBtn.setOnClickListener(v -> {
            if (number.length() > 0) {
                number.deleteCharAt(number.length() - 1);
                refreshNumber();
            }
        });
        row.addView(delBtn, new LinearLayout.LayoutParams(0, 190, 1f));

        box.addView(row);
        refreshNumber();
        return box;
    }

    private void refreshNumber() {
        numberView.setText(number.toString());
        matchView.setText(findName(number.toString()));
    }

    private void startCall(String num) {
        if (num == null || num.length() == 0) return;
        if (!has(Manifest.permission.CALL_PHONE)) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE}, 2);
            return;
        }
        Intent i = new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num)));
        startActivity(i);
    }

    private void sendSms(String num) {
        if (num == null || num.length() == 0) return;
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(num)));
        startActivity(i);
    }

    private void blockNumber(String num) {
        if (num == null || num.length() == 0) return;
        try {
            ContentValues v = new ContentValues();
            v.put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, num);
            getContentResolver().insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, v);
            Toast.makeText(this, "Blocked", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Set this app as the default phone app first",
                    Toast.LENGTH_LONG).show();
        }
    }
}
