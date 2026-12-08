
package com.civicai.app;

import android.os.Bundle;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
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

public class RewardsActivity extends AppCompatActivity {

    private LinearLayout historyContainer;
    private TextView txtTotalPoints;
    private TextView txtHistoryCount;

    private static final String REWARDS_URL =
            ApiConfig.BASE_URL + "api/rewards/my";
    private final int NAVY = Color.rgb(22, 48, 82);
    private final int BLUE = Color.rgb(32, 112, 190);
    private final int BACKGROUND = Color.rgb(244, 247, 252);
    private final int TEXT_DARK = Color.rgb(35, 48, 68);
    private final int TEXT_LIGHT = Color.rgb(115, 128, 148);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView mainScroll = new ScrollView(this);
        mainScroll.setFillViewport(true);
        mainScroll.setBackgroundColor(BACKGROUND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(30));

        mainScroll.addView(root);
        setContentView(mainScroll);

        // TOP BAR
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, dp(5), 0, dp(20));

        TextView back = new TextView(this);
        back.setText("‹");
        back.setTextSize(36);
        back.setTextColor(NAVY);
        back.setGravity(Gravity.CENTER);

        topBar.addView(back, new LinearLayout.LayoutParams(dp(45), dp(45)));
        back.setOnClickListener(v -> finish());

        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);

        TextView title = text("My Rewards", 23, NAVY, true);
        TextView subtitle = text(
                "Your contribution matters!", 13, TEXT_LIGHT, false);

        heading.addView(title);
        heading.addView(subtitle);

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        headingParams.leftMargin = dp(10);
        topBar.addView(heading, headingParams);

        // LEADERBOARD TROPHY
        TextView trophy = text("🏆", 27, NAVY, false);
        trophy.setGravity(Gravity.CENTER);
        trophy.setPadding(dp(8), dp(5), dp(8), dp(5));
        trophy.setOnClickListener(v -> {
            Intent intent = new Intent(
                    RewardsActivity.this,
                    LeaderboardActivity.class
            );
            startActivity(intent);
        });

        topBar.addView(trophy);
        root.addView(topBar);

        // REWARD POINTS CARD
        LinearLayout pointsCard = new LinearLayout(this);
        pointsCard.setOrientation(LinearLayout.VERTICAL);
        pointsCard.setPadding(dp(24), dp(25), dp(24), dp(25));
        pointsCard.setBackground(roundedGradient(
                new int[]{
                        Color.rgb(24, 76, 137),
                        Color.rgb(44, 137, 215)
                }, 24));

        TextView rewardLabel = text(
                "YOUR TOTAL REWARD POINTS",
                13, Color.WHITE, true);

        pointsCard.addView(rewardLabel);

        LinearLayout pointsRow = new LinearLayout(this);
        pointsRow.setGravity(Gravity.CENTER_VERTICAL);
        pointsRow.setPadding(0, dp(12), 0, dp(5));

        TextView star = text(
                "★", 42, Color.rgb(255, 220, 110), true);
        pointsRow.addView(star);

        txtTotalPoints = text("...", 42, Color.WHITE, true);

        LinearLayout.LayoutParams pointsParams =
                new LinearLayout.LayoutParams(-2, -2);

        pointsParams.leftMargin = dp(14);
        pointsRow.addView(txtTotalPoints, pointsParams);

        pointsCard.addView(pointsRow);

        TextView pointsMessage = text(
                "Keep making your city better!",
                14, Color.rgb(230, 240, 255), false);

        pointsCard.addView(pointsMessage);
        root.addView(pointsCard);

        // HOW TO EARN
        TextView earnTitle = text(
                "How to earn rewards", 19, TEXT_DARK, true);

        LinearLayout.LayoutParams sectionParams =
                new LinearLayout.LayoutParams(-1, -2);

        sectionParams.topMargin = dp(27);
        sectionParams.bottomMargin = dp(12);

        root.addView(earnTitle, sectionParams);

        LinearLayout earnCard = new LinearLayout(this);
        earnCard.setOrientation(LinearLayout.VERTICAL);
        earnCard.setPadding(dp(18), dp(18), dp(18), dp(18));
        earnCard.setBackground(rounded(Color.WHITE, 18));

        LinearLayout earnRow = new LinearLayout(this);
        earnRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView earnIcon = text("🎯", 29, TEXT_DARK, false);
        earnRow.addView(earnIcon);

        LinearLayout earnText = new LinearLayout(this);
        earnText.setOrientation(LinearLayout.VERTICAL);

        TextView earnHeading = text(
                "Resolve a civic complaint",
                15, TEXT_DARK, true);

        TextView earnDescription = text(
                "Earn points when your submitted complaint is resolved.",
                12, TEXT_LIGHT, false);

        earnText.addView(earnHeading);
        earnText.addView(earnDescription);

        LinearLayout.LayoutParams earnTextParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        earnTextParams.leftMargin = dp(13);
        earnRow.addView(earnText, earnTextParams);

        earnCard.addView(earnRow);

        View earnDivider = new View(this);
        earnDivider.setBackgroundColor(Color.rgb(232, 237, 244));

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));

        dividerParams.topMargin = dp(15);
        dividerParams.bottomMargin = dp(15);

        earnCard.addView(earnDivider, dividerParams);

        TextView earnPoints = text(
                "+20 POINTS PER RESOLVED COMPLAINT",
                13, BLUE, true);

        earnCard.addView(earnPoints);
        root.addView(earnCard);

        // HISTORY SECTION
        LinearLayout historyHeader = new LinearLayout(this);
        historyHeader.setGravity(Gravity.CENTER_VERTICAL);

        TextView historyTitle = text(
                "Reward History", 19, TEXT_DARK, true);

        historyHeader.addView(historyTitle);

        txtHistoryCount = text("0 rewards", 12, TEXT_LIGHT, false);

        LinearLayout.LayoutParams countParams =
                new LinearLayout.LayoutParams(-2, -2);

        countParams.leftMargin = dp(10);
        historyHeader.addView(txtHistoryCount, countParams);

        LinearLayout.LayoutParams historyHeaderParams =
                new LinearLayout.LayoutParams(-1, -2);

        historyHeaderParams.topMargin = dp(28);
        historyHeaderParams.bottomMargin = dp(14);

        root.addView(historyHeader, historyHeaderParams);

        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);

        root.addView(historyContainer);

        loadRewards();
    }

    private void loadRewards() {

        SharedPreferences preferences =
                getSharedPreferences("CivicAIPreferences", MODE_PRIVATE);

        if (preferences.getBoolean("DEMO_MODE", false)) {
            txtTotalPoints.setText("Demo");
            txtHistoryCount.setText("Demo mode");

            addHistoryItem(
                    "Rewards are available when connected to your account.",
                    0);
            return;
        }

        String token = preferences.getString("JWT_TOKEN", "");

        if (token.isEmpty()) {
            txtTotalPoints.setText("--");
            Toast.makeText(this,
                    "Please login again", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {
                URL url = new URL(REWARDS_URL);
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

                    JSONObject result =
                            new JSONObject(response.toString());

                    int totalPoints =
                            result.optInt("totalPoints", 0);

                    JSONArray history =
                            result.optJSONArray("history");

                    runOnUiThread(() -> {

                        txtTotalPoints.setText(
                                String.valueOf(totalPoints));

                        historyContainer.removeAllViews();

                        int count = history == null ? 0 : history.length();

                        txtHistoryCount.setText(
                                count + (count == 1
                                        ? " reward" : " rewards"));

                        if (count == 0) {
                            addHistoryItem(
                                    "No rewards earned yet. Resolve your first complaint to earn points!",
                                    0);
                            return;
                        }

                        for (int i = 0; i < count; i++) {

                            JSONObject item = history.optJSONObject(i);

                            if (item == null) continue;

                            String reason = item.optString(
                                    "reason", "Complaint resolved");

                            int points = item.optInt("points", 0);

                            addHistoryItem(reason, points);
                        }
                    });

                } else {
                    runOnUiThread(() ->
                            Toast.makeText(this,
                                    "Unable to load rewards",
                                    Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this,
                                "Connection error",
                                Toast.LENGTH_SHORT).show());
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private void addHistoryItem(String reason, int points) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(17), dp(16), dp(17));
        card.setBackground(rounded(Color.WHITE, 17));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);

        TextView icon = text("🏆", 25, TEXT_DARK, false);
        card.addView(icon);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        TextView reasonText = text(reason, 14, TEXT_DARK, true);
        details.addView(reasonText);

        TextView statusText = text(
                "Successfully earned", 11, TEXT_LIGHT, false);

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(-2, -2);

        statusParams.topMargin = dp(5);
        details.addView(statusText, statusParams);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        detailsParams.leftMargin = dp(13);
        card.addView(details, detailsParams);

        if (points > 0) {
            TextView pointsText = text(
                    "+" + points,
                    18, Color.rgb(24, 145, 91), true);

            card.addView(pointsText);
        }

        historyContainer.addView(card);
    }

    private TextView text(
            String value, float size, int color, boolean bold) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private GradientDrawable rounded(int color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private GradientDrawable roundedGradient(
            int[] colors, int radius) {

        GradientDrawable drawable =
                new GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        colors);

        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }
}
