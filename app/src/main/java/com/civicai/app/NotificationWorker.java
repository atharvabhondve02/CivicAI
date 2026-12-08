
package com.civicai.app;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class NotificationWorker extends Worker {

    private static final String API_URL =
            ApiConfig.BASE_URL + "api/notifications";
    private static final String LAST_ID_KEY =
            "LAST_NOTIFIED_NOTIFICATION_ID";

    public NotificationWorker(
            @NonNull Context context,
            @NonNull WorkerParameters workerParams
    ) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {

        Context context = getApplicationContext();

        SharedPreferences preferences =
                context.getSharedPreferences(
                        "CivicAIPreferences",
                        Context.MODE_PRIVATE
                );

        if (preferences.getBoolean("DEMO_MODE", false)) {
            return Result.success();
        }

        String token = preferences.getString("JWT_TOKEN", "");

        if (token.isEmpty()) {
            return Result.success();
        }

        HttpURLConnection connection = null;

        try {
            URL url = new URL(API_URL);

            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + token
            );

            connection.setRequestProperty(
                    "Accept",
                    "application/json"
            );

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            int responseCode = connection.getResponseCode();

            if (responseCode == 401 || responseCode == 403) {
                return Result.success();
            }

            if (responseCode < 200 || responseCode >= 300) {
                return Result.retry();
            }

            InputStream inputStream = connection.getInputStream();

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream)
            );

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();

            JSONArray notifications =
                    new JSONArray(response.toString());

            long lastSeenId =
                    preferences.getLong(LAST_ID_KEY, -1);

            long highestId = lastSeenId;

            // First run: establish a baseline without alerting
            // for notifications that already existed.
            if (lastSeenId == -1) {

                for (int i = 0; i < notifications.length(); i++) {
                    JSONObject item =
                            notifications.optJSONObject(i);

                    if (item != null) {
                        highestId = Math.max(
                                highestId,
                                item.optLong("id", 0)
                        );
                    }
                }

                preferences.edit()
                        .putLong(LAST_ID_KEY, highestId)
                        .apply();

                return Result.success();
            }

            for (int i = 0; i < notifications.length(); i++) {

                JSONObject notification =
                        notifications.optJSONObject(i);

                if (notification == null) {
                    continue;
                }

                long id = notification.optLong("id", 0);

                highestId = Math.max(highestId, id);

                boolean isRead =
                        notification.optBoolean("read", false);

                if (id <= lastSeenId || isRead) {
                    continue;
                }

                String title =
                        notification.optString(
                                "title",
                                "CivicAI Update"
                        );

                String message =
                        notification.optString(
                                "message",
                                "You have a new complaint update."
                        );

                NotificationHelper.showNotification(
                        context,
                        title,
                        message,
                        (int) (id % Integer.MAX_VALUE)
                );
            }

            preferences.edit()
                    .putLong(LAST_ID_KEY, highestId)
                    .apply();

            return Result.success();

        } catch (Exception e) {
            return Result.retry();

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
