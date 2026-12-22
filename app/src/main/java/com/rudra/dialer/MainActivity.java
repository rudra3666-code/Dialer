package com.rudra.dialer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private TextView numberView;
    private final StringBuilder number = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 48, 24, 24);

        numberView = new TextView(this);
        numberView.setTextSize(36);
        numberView.setGravity(Gravity.CENTER);
        root.addView(numberView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 220));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        for (String k : keys) {
            Button b = new Button(this);
            b.setText(k);
            b.setTextSize(24);
            b.setOnClickListener(v -> {
                number.append(k);
                numberView.setText(number.toString());
            });
            GridLayout.LayoutParams p = new GridLayout.LayoutParams();
            p.width = 0;
            p.height = 170;
            p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            grid.addView(b, p);
        }
        root.addView(grid);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        Button callBtn = new Button(this);
        callBtn.setText("Call");
        callBtn.setOnClickListener(v -> makeCall());
        row.addView(callBtn, new LinearLayout.LayoutParams(0, 170, 2f));

        Button delBtn = new Button(this);
        delBtn.setText("Delete");
        delBtn.setOnClickListener(v -> {
            if (number.length() > 0) {
                number.deleteCharAt(number.length() - 1);
                numberView.setText(number.toString());
            }
        });
        row.addView(delBtn, new LinearLayout.LayoutParams(0, 170, 1f));

        root.addView(row);
        setContentView(root);
    }

    private void makeCall() {
        if (number.length() == 0) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE}, 1);
            return;
        }
        Intent i = new Intent(Intent.ACTION_CALL,
                Uri.parse("tel:" + Uri.encode(number.toString())));
        startActivity(i);
    }
}
