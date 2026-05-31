package com.touchboost.j2me;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class GameLibraryView extends LinearLayout {
    public interface Listener {
        void onImportClicked();

        void onGameClicked(GameLibraryEntry entry);

        void onGameDeleteRequested(GameLibraryEntry entry);
    }

    private final Listener listener;

    public GameLibraryView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(Color.rgb(18, 25, 33));
        setPadding(dp(20), dp(24), dp(20), dp(20));
    }

    public void render(List<GameLibraryEntry> entries) {
        removeAllViews();
        addHeader();
        if (entries.isEmpty()) {
            addEmptyState();
            return;
        }
        addGameList(entries);
    }

    private void addHeader() {
        LinearLayout header = new LinearLayout(getContext());
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("J2ME Touch Boost", 24, Color.rgb(235, 241, 245));
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, titleParams);

        Button importButton = new Button(getContext());
        importButton.setText("Import");
        importButton.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onImportClicked();
            }
        });
        header.addView(importButton);
        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void addEmptyState() {
        TextView empty = text("No imported J2ME games yet", 18, Color.rgb(190, 202, 214));
        empty.setGravity(Gravity.CENTER);
        addView(empty, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void addGameList(List<GameLibraryEntry> entries) {
        ScrollView scrollView = new ScrollView(getContext());
        LinearLayout list = new LinearLayout(getContext());
        list.setOrientation(VERTICAL);
        list.setPadding(0, dp(18), 0, 0);
        scrollView.addView(list);

        for (final GameLibraryEntry entry : entries) {
            list.addView(gameRow(entry));
        }
        addView(scrollView, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private View gameRow(final GameLibraryEntry entry) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackgroundColor(Color.rgb(29, 39, 50));
        row.setClickable(true);
        row.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onGameClicked(entry);
            }
        });
        row.setOnLongClickListener(new OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onGameDeleteRequested(entry);
                return true;
            }
        });

        row.addView(text(entry.j2mePackage.name, 20, Color.WHITE));
        row.addView(text(entry.j2mePackage.vendor + " · " + entry.j2mePackage.version, 14, Color.rgb(170, 184, 198)));
        row.addView(text("Imported at " + entry.importedAt, 12, Color.rgb(126, 142, 158)));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(params);
        return row;
    }

    private TextView text(String value, int sp, int color) {
        TextView textView = new TextView(getContext());
        textView.setText(value);
        textView.setTextSize(sp);
        textView.setTextColor(color);
        return textView;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
