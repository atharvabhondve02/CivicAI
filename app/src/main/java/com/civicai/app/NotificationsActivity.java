
package com.civicai.app;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class NotificationsActivity extends AppCompatActivity {

    private LinearLayout notificationContainer;
    private TextView unreadCount;
    private String token;

    private static final String API_URL =
            ApiConfig.BASE_URL + "api/notifications";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences preferences =
                getSharedPreferences("CivicAIPreferences", MODE_PRIVATE);

        token = preferences.getString("JWT_TOKEN", "");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(245, 248, 252));
        root.setPadding(20, 20, 20, 20);

        TextView back = new TextView(this);
        back.setText("←  Back");
        back.setTextSize(17);
        back.setTextColor(Color.rgb(25, 65, 110));
        back.setPadding(4, 10, 4, 18);
        back.setOnClickListener(v -> finish());
        root.addView(back);

        TextView heading = new TextView(this);
        heading.setText("Notifications");
        heading.setTextSize(26);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(Color.rgb(25, 55, 90));
        root.addView(heading);

        unreadCount = new TextView(this);
        unreadCount.setText("Loading notifications...");
        unreadCount.setTextSize(14);
        unreadCount.setTextColor(Color.DKGRAY);
        unreadCount.setPadding(0, 8, 0, 12);
        root.addView(unreadCount);

        TextView markAll = new TextView(this);
        markAll.setText("Mark all as read");
        markAll.setTextSize(14);
        markAll.setTypeface(null, Typeface.BOLD);
        markAll.setTextColor(Color.rgb(30, 105, 190));
        markAll.setGravity(Gravity.END);
        markAll.setPadding(0, 8, 0, 14);
        markAll.setOnClickListener(v -> markAllAsRead());
        root.addView(markAll);

        ScrollView scrollView = new ScrollView(this);

        notificationContainer = new LinearLayout(this);
        notificationContainer.setOrientation(LinearLayout.VERTICAL);

        scrollView.addView(notificationContainer);

        root.addView(scrollView,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        setContentView(root);

        loadNotifications();
    }

    private void loadNotifications() {

        if (token == null || token.isEmpty()) {
            Toast.makeText(this,
                    "Please login again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(API_URL);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("GET");
                connection.setRequestProperty(
                        "Authorization", "Bearer " + token);
                connection.setRequestProperty(
                        "Accept", "application/json");

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {

                    InputStream inputStream = connection.getInputStream();

                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(inputStream));

                    StringBuilder response = new StringBuilder();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }

                    reader.close();
                    inputStream.close();

                    JSONArray notifications =
                            new JSONArray(response.toString());

                    runOnUiThread(() ->
                            displayNotifications(notifications));

                } else {
                    runOnUiThread(() ->
                            Toast.makeText(this,
                                    "Unable to load notifications.",
                                    Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Connection error.",
                                Toast.LENGTH_SHORT).show());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void displayNotifications(JSONArray notifications) {

        notificationContainer.removeAllViews();

        int unread = 0;

        for (int i = 0; i < notifications.length(); i++) {
            if (!notifications.optJSONObject(i).optBoolean("read", false)) {
                unread++;
            }
        }

        unreadCount.setText(
                unread + " unread notification(s)");

        if (notifications.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText("No notifications yet.");
            empty.setTextSize(16);
            empty.setTextColor(Color.GRAY);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(20, 60, 20, 60);
            notificationContainer.addView(empty);
            return;
        }

        for (int i = 0; i < notifications.length(); i++) {

            JSONObject item = notifications.optJSONObject(i);

            if (item == null) continue;

            long id = item.optLong("id");
            String title = item.optString("title", "Notification");
            String message = item.optString("message", "");
            String createdAt = item.optString("createdAt", "");
            boolean isRead = item.optBoolean("read", false);

            addNotificationCard(
                    id, title, message, createdAt, isRead);
        }
    }

    private void addNotificationCard(
            long id,
            String title,
            String message,
            String createdAt,
            boolean isRead) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 16, 16, 16);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(18);
        background.setStroke(
                isRead ? 1 : 2,
                isRead ? Color.LTGRAY : Color.rgb(45, 125, 210));

        card.setBackground(background);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);

        cardParams.setMargins(0, 0, 0, 14);
        card.setLayoutParams(cardParams);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(17);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(Color.rgb(25, 55, 90));

        card.addView(titleView);

        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setTextSize(14);
        messageView.setTextColor(Color.DKGRAY);
        messageView.setPadding(0, 9, 0, 9);

        card.addView(messageView);

        TextView dateView = new TextView(this);
        dateView.setText(createdAt.replace("T", " "));
        dateView.setTextSize(12);
        dateView.setTextColor(Color.GRAY);

        card.addView(dateView);

        TextView statusView = new TextView(this);
        statusView.setText(isRead ? "READ" : "UNREAD");
        statusView.setTextSize(12);
        statusView.setTypeface(null, Typeface.BOLD);
        statusView.setTextColor(
                isRead ? Color.GRAY : Color.rgb(30, 105, 190));
        statusView.setPadding(0, 10, 0, 0);

        card.addView(statusView);

        if (!isRead) {
            card.setOnClickListener(v -> markAsRead(id));
        }

        notificationContainer.addView(card);
    }

    private void markAsRead(long id) {
        updateReadStatus("/" + id + "/read");
    }

    private void markAllAsRead() {
        updateReadStatus("/read-all");
    }

    private void updateReadStatus(String endpoint) {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(API_URL + endpoint);
                connection = (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("PUT");
                connection.setRequestProperty(
                        "Authorization", "Bearer " + token);
                connection.setRequestProperty(
                        "Accept", "application/json");

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                int responseCode = connection.getResponseCode();

                if (responseCode >= 200 && responseCode < 300) {
                    runOnUiThread(this::loadNotifications);
                } else {
                    runOnUiThread(() ->
                            Toast.makeText(this,
                                    "Could not update notification.",
                                    Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Connection error.",
                                Toast.LENGTH_SHORT).show());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }
}
