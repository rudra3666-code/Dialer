package com.rudra.dialer;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.BlockedNumberContract;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final int blue = Color.parseColor("#2563EB");
    private final int grey = Color.parseColor("#64748B");
    private final int dark = Color.parseColor("#1E293B");
    private final int light = Color.parseColor("#F1F5F9");
    private final int line = Color.parseColor("#D8DEE9");

    private final String[] names = {"Favorites", "Recents", "Contacts", "Keypad", "Settings"};
    private final ImageView[] icons = new ImageView[5];
    private final TextView[] labels = new TextView[5];
    private final View[] pills = new View[5];
    private final StringBuilder number = new StringBuilder();

    private FrameLayout content;
    private TextView numberView;
    private TextView subView;
    private int currentTab = 3;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int[] res = {R.drawable.tab_favourites, R.drawable.tab_recents, R.drawable.tab_contacts,
                R.drawable.tab_keypad, R.drawable.tab_settings};

        Uri data = getIntent().getData();
        if (data != null && "tel".equals(data.getScheme())) {
            number.append(data.getSchemeSpecificPart());
        }

        LinearLayout root = column();
        root.setBackgroundColor(Color.WHITE);
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));

        View divider = new View(this);
        divider.setBackgroundColor(line);
        root.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        LinearLayout bar = new LinearLayout(this);
        bar.setBackgroundColor(Color.parseColor("#F8FAFC"));
        bar.setPadding(0, dp(10), 0, 0);
        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout cell = column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            icons[i] = new ImageView(this);
            icons[i].setImageResource(res[i]);
            cell.addView(icons[i], new LinearLayout.LayoutParams(dp(28), dp(28)));
            labels[i] = text(names[i], 11, grey);
            cell.addView(labels[i]);
            pills[i] = new View(this);
            pills[i].setBackground(round(Color.parseColor("#DBE4FB"), 4, 0));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(40), dp(6));
            pp.topMargin = dp(6);
            cell.addView(pills[i], pp);
            cell.setOnClickListener(v -> showTab(index));
            bar.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
            if (i == 0) cell.setVisibility(View.GONE); // Favorites hata diya
        }
        root.addView(bar);
        setContentView(root);

        askPermissions();
        askDefaultDialer();
        showTab(3);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private GradientDrawable round(int color, int radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private boolean has(String p) {
        return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
    }

    private void askPermissions() {
        String[] p = Build.VERSION.SDK_INT >= 33
                ? new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALL_LOG, Manifest.permission.POST_NOTIFICATIONS}
                : new String[]{Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALL_LOG};
        ActivityCompat.requestPermissions(this, p, 1);
    }

    private void askDefaultDialer() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
                startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 10);
            }
        } else {
            Intent i = new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER);
            i.putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName());
            startActivity(i);
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        showTab(currentTab);
    }

    private void showTab(int index) {
        currentTab = index;
        for (int i = 0; i < 5; i++) {
            int c = i == index ? blue : grey;
            icons[i].setColorFilter(c);
            labels[i].setTextColor(c);
            pills[i].setVisibility(i == index ? View.VISIBLE : View.INVISIBLE);
        }
        content.removeAllViews();
        if (index == 3) content.addView(keypad());
        else content.addView(listPage(index));
    }

    private View keypad() {
        LinearLayout box = column();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(12), dp(16), dp(12), dp(12));

        numberView = text("", 36, Color.BLACK);
        numberView.setSingleLine(true);
        box.addView(numberView, new LinearLayout.LayoutParams(-1, dp(52)));
        subView = text("", 16, grey);
        subView.setOnClickListener(v -> addContact());
        box.addView(subView, new LinearLayout.LayoutParams(-1, dp(36)));

        String[][] keys = {{"1", "oo"}, {"2", "ABC"}, {"3", "DEF"}, {"4", "GHI"}, {"5", "JKL"},
                {"6", "MNO"}, {"7", "PQRS"}, {"8", "TUV"}, {"9", "WXYZ"}, {"*", ""}, {"0", "+"}, {"#", ""}};
        LinearLayout row = null;
        for (int i = 0; i < keys.length; i++) {
            if (i % 3 == 0) {
                row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER);
                box.addView(row, new LinearLayout.LayoutParams(-1, 0, 1f));
            }
            final String digit = keys[i][0];
            LinearLayout key = column();
            key.setGravity(Gravity.CENTER);
            key.setBackground(round(light, 24, line));
            TextView d = text(digit, 34, dark);
            d.setTypeface(Typeface.DEFAULT_BOLD);
            d.setIncludeFontPadding(false);
            key.addView(d);
            if (keys[i][1].length() > 0) key.addView(text(keys[i][1], 13, grey));
            key.setOnClickListener(v -> type(digit));
            if (digit.equals("0")) {
                key.setOnLongClickListener(v -> {
                    type("+");
                    return true;
                });
            }
            LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, -1, 1f);
            kp.setMargins(dp(10), dp(6), dp(10), dp(6));
            row.addView(key, kp);
        }

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        ImageView add = picture(R.drawable.ic_add_contact, 22);
        add.setOnClickListener(v -> addContact());
        ImageView call = picture(R.drawable.ic_call, 20);
        GradientDrawable green = new GradientDrawable();
        green.setShape(GradientDrawable.OVAL);
        green.setColor(Color.parseColor("#10B981"));
        call.setBackground(green);
        call.setOnClickListener(v -> startCall(number.toString()));
        ImageView del = picture(R.drawable.ic_backspace, 22);
        del.setOnClickListener(v -> {
            if (number.length() > 0) {
                number.deleteCharAt(number.length() - 1);
                refresh();
            }
        });
        del.setOnLongClickListener(v -> {
            number.setLength(0);
            refresh();
            return true;
        });
        ImageView[] three = {add, call, del};
        for (ImageView b : three) {
            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(80), dp(80));
            ap.setMargins(dp(22), dp(8), dp(22), dp(8));
            actions.addView(b, ap);
        }
        box.addView(actions);
        refresh();
        return box;
    }

    private ImageView picture(int res, int pad) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setPadding(dp(pad), dp(pad), dp(pad), dp(pad));
        return v;
    }

    private void type(String s) {
        number.append(s);
        refresh();
    }

    private void refresh() {
        numberView.setText(number.toString());
        String name = has(Manifest.permission.READ_CONTACTS)
                ? CallService.nameFor(this, number.toString()) : "";
        if (name.length() > 0) subView.setText(name);
        else subView.setText(number.length() > 0 ? "Add to Contacts" : "");
    }

    private void addContact() {
        if (number.length() == 0) return;
        Intent i = new Intent(Intent.ACTION_INSERT_OR_EDIT);
        i.setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE);
        i.putExtra(ContactsContract.Intents.Insert.PHONE, number.toString());
        startActivity(i);
    }

    private View listPage(int index) {
        ScrollView scroll = new ScrollView(this);
        LinearLayout box = column();
        box.setPadding(dp(16), dp(32), dp(16), dp(16));
        scroll.addView(box);
        TextView title = text(names[index], 32, dark);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.START);
        title.setPadding(0, 0, 0, dp(16));
        box.addView(title);

        if (index == 4) {
            TextView t = text("Set as default phone app", 17, blue);
            t.setBackground(round(light, 18, line));
            t.setPadding(dp(16), dp(18), dp(16), dp(18));
            t.setOnClickListener(v -> askDefaultDialer());
            box.addView(t);

            TextView about = text("About\n\nVersion 0.0.3\nThanks for downloading this app\nRudra Prasad", 16, dark);
            about.setBackground(round(light, 18, line));
            about.setPadding(dp(16), dp(20), dp(16), dp(20));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(16);
            box.addView(about, lp);
        } else {
            load(box, index);
        }
        return scroll;
    }

    // लिस्ट बैकग्राउंड में पढ़ी जाती है, ताकि ऐप अटके नहीं
    private void load(final LinearLayout box, final int index) {
        final boolean calls = index == 1;
        if (!has(calls ? Manifest.permission.READ_CALL_LOG : Manifest.permission.READ_CONTACTS)) {
            message(box, "Permission needed");
            return;
        }
        new Thread(() -> {
            final java.util.ArrayList<String[]> list = new java.util.ArrayList<>();
            Cursor c = getContentResolver().query(
                    calls ? CallLog.Calls.CONTENT_URI : ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    null, null, null,
                    calls ? CallLog.Calls.DATE + " DESC"
                            : ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            if (c != null) {
                SimpleDateFormat f = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
                while (c.moveToNext() && !(calls && list.size() >= 100)) {
                    String num = c.getString(c.getColumnIndexOrThrow(calls ? CallLog.Calls.NUMBER
                            : ContactsContract.CommonDataKinds.Phone.NUMBER));
                    String name = c.getString(c.getColumnIndexOrThrow(calls ? CallLog.Calls.CACHED_NAME
                            : ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                    String sub = num;
                    boolean missed = false;
                    if (calls) {
                        sub = f.format(new Date(c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DATE))));
                        missed = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.TYPE))
                                == CallLog.Calls.MISSED_TYPE;
                    }
                    String main = name != null && name.length() > 0 ? name : num;
                    list.add(new String[]{main, sub, num, missed ? "1" : ""});
                }
                c.close();
            }
            runOnUiThread(() -> {
                if (list.isEmpty()) message(box, "Nothing here yet");
                else showRows(box, list, 0);
            });
        }).start();
    }

    // एक बार में 30 ही पंक्तियाँ बनती हैं
    private void showRows(final LinearLayout box, final java.util.ArrayList<String[]> list, int from) {
        final int end = Math.min(from + 30, list.size());
        for (int i = from; i < end; i++) {
            String[] r = list.get(i);
            person(box, r[0], r[1], r[2], r[3].length() > 0);
        }
        if (end < list.size()) {
            final TextView more = text("Show more", 16, blue);
            more.setPadding(0, dp(16), 0, dp(16));
            more.setOnClickListener(v -> {
                box.removeView(more);
                showRows(box, list, end);
            });
            box.addView(more);
        }
    }

    private void message(LinearLayout box, String s) {
        TextView t = text(s, 16, grey);
        t.setPadding(0, dp(32), 0, 0);
        box.addView(t);
    }

    private void recents(LinearLayout box) {
        if (!has(Manifest.permission.READ_CALL_LOG)) {
            message(box, "Call log permission needed");
            return;
        }
        Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI, null, null, null,
                CallLog.Calls.DATE + " DESC");
        if (c == null) return;
        SimpleDateFormat f = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
        int count = 0;
        while (count < 100 && c.moveToNext()) {
            String num = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.NUMBER));
            String name = c.getString(c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME));
            int type = c.getInt(c.getColumnIndexOrThrow(CallLog.Calls.TYPE));
            long date = c.getLong(c.getColumnIndexOrThrow(CallLog.Calls.DATE));
            String main = name != null && name.length() > 0 ? name : num;
            person(box, main, f.format(new Date(date)), num, type == CallLog.Calls.MISSED_TYPE);
            count++;
        }
        c.close();
    }

    private void contacts(LinearLayout box, boolean starredOnly) {
        if (!has(Manifest.permission.READ_CONTACTS)) {
            message(box, "Contacts permission needed");
            return;
        }
        Cursor c = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null,
                starredOnly ? ContactsContract.CommonDataKinds.Phone.STARRED + "=1" : null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
        if (c == null) return;
        while (c.moveToNext()) {
            String name = c.getString(c.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
            String num = c.getString(c.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.NUMBER));
            person(box, name, num, num, false);
        }
        if (c.getCount() == 0) message(box, starredOnly ? "No favorites yet" : "No contacts");
        c.close();
    }

    private void person(LinearLayout box, String main, String sub, String num, boolean missed) {
        LinearLayout card = column();
        card.setBackground(round(light, 18, line));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(10), dp(8), dp(10));
        LinearLayout words = column();
        TextView a = text(main == null || main.length() == 0 ? "Unknown" : main, 17,
                missed ? Color.RED : dark);
        a.setGravity(Gravity.START);
        TextView b = text(sub, 13, grey);
        b.setGravity(Gravity.START);
        words.addView(a);
        words.addView(b);
        top.addView(words, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView info = text("i", 18, blue);
        info.setTypeface(Typeface.DEFAULT_BOLD);
        top.addView(info, new LinearLayout.LayoutParams(dp(48), dp(48)));
        card.addView(top);

        final LinearLayout actions = new LinearLayout(this);
        actions.setVisibility(View.GONE);
        String[] titles = {"Call", "SMS", "Block"};
        View.OnClickListener[] taps = {v -> startCall(num), v -> sendSms(num), v -> block(num)};
        for (int i = 0; i < 3; i++) {
            TextView t = text(titles[i], 15, i == 2 ? Color.RED : blue);
            t.setPadding(0, dp(12), 0, dp(12));
            t.setOnClickListener(taps[i]);
            actions.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        card.addView(actions);
        info.setOnClickListener(v -> actions.setVisibility(
                actions.getVisibility() == View.GONE ? View.VISIBLE : View.GONE));

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.bottomMargin = dp(8);
        box.addView(card, cp);
    }

    private void startCall(String num) {
        if (num == null || num.length() == 0) return;
        if (!has(Manifest.permission.CALL_PHONE)) {
            askPermissions();
            return;
        }
        // placeCall: इमरजेंसी नंबर पर फ़ोन की अपनी कॉल स्क्रीन खुलती है
        getSystemService(TelecomManager.class).placeCall(Uri.fromParts("tel", num, null), null);
    }

    private void sendSms(String num) {
        if (num == null || num.length() == 0) return;
        startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(num))));
    }

    private void block(String num) {
        if (num == null || num.length() == 0) return;
        try {
            ContentValues v = new ContentValues();
            v.put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, num);
            getContentResolver().insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, v);
            Toast.makeText(this, "Blocked", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Set as default phone app first", Toast.LENGTH_LONG).show();
        }
    }
}
