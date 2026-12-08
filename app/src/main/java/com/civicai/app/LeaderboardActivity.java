
package com.civicai.app;

import android.os.Bundle;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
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

public class LeaderboardActivity extends AppCompatActivity {

    private LinearLayout listContainer;
    private LinearLayout podiumContainer;
    private TextView tvMyRank;

    private String token;

    private static final String BASE_URL =
            ApiConfig.BASE_URL + "api/leaderboard";

    private final int NAVY = Color.rgb(22, 48, 82);
    private final int BLUE = Color.rgb(32, 112, 190);
    private final int BACKGROUND = Color.rgb(244, 247, 252);
    private final int TEXT_DARK = Color.rgb(35, 48, 68);
    private final int TEXT_LIGHT = Color.rgb(115, 128, 148);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences preferences =
                getSharedPreferences("CivicAIPreferences", MODE_PRIVATE);

        token = preferences.getString("JWT_TOKEN", "");

        createLeaderboardUI();

        if (token.isEmpty()) {
            Toast.makeText(this,
                    "Please login again",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadLeaderboard();
    }

    private void createLeaderboardUI() {

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackgroundColor(BACKGROUND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(30));

        scrollView.addView(root);
        setContentView(scrollView);

        // TOP BAR
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, dp(5), 0, dp(20));

        TextView back = text("‹", 36, NAVY, false);
        back.setGravity(Gravity.CENTER);

        topBar.addView(back,
                new LinearLayout.LayoutParams(dp(45), dp(45)));

        back.setOnClickListener(v -> finish());

        TextView heading = text(
                "City Leaderboard", 23, NAVY, true);

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        headingParams.leftMargin = dp(10);
        topBar.addView(heading, headingParams);

        root.addView(topBar);

        // TROPHY
        TextView trophy = text("🏆", 55, NAVY, false);
        trophy.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams trophyParams =
                new LinearLayout.LayoutParams(-1, -2);

        trophyParams.topMargin = dp(15);
        root.addView(trophy, trophyParams);

        TextView title = text(
                "CivicAI Champions", 23, NAVY, true);
        title.setGravity(Gravity.CENTER);

        root.addView(title);

        TextView subtitle = text(
                "Citizens making our city better",
                14, TEXT_LIGHT, false);
        subtitle.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-1, -2);

        subtitleParams.topMargin = dp(5);
        root.addView(subtitle, subtitleParams);

        // PERSONAL RANK CARD
        tvMyRank = text(
                "Your current rank: Loading...",
                16, BLUE, true);

        tvMyRank.setGravity(Gravity.CENTER);
        tvMyRank.setPadding(dp(15), dp(17), dp(15), dp(17));
        tvMyRank.setBackground(rounded(
                Color.rgb(229, 237, 255), 16));

        LinearLayout.LayoutParams rankParams =
                new LinearLayout.LayoutParams(-1, -2);

        rankParams.topMargin = dp(25);
        root.addView(tvMyRank, rankParams);

        // TOP 3 TITLE
        TextView championsTitle = text(
                "🏆 Top 3 Champions", 19, TEXT_DARK, true);

        LinearLayout.LayoutParams championsParams =
                new LinearLayout.LayoutParams(-1, -2);

        championsParams.topMargin = dp(28);
        championsParams.bottomMargin = dp(14);

        root.addView(championsTitle, championsParams);

        // PODIUM
        podiumContainer = new LinearLayout(this);
        podiumContainer.setOrientation(LinearLayout.HORIZONTAL);
        podiumContainer.setGravity(Gravity.CENTER);
        podiumContainer.setPadding(0, dp(8), 0, dp(8));

        root.addView(podiumContainer);

        // ALL CITIZENS TITLE
        TextView listTitle = text(
                "All Citizens", 19, TEXT_DARK, true);

        LinearLayout.LayoutParams listTitleParams =
                new LinearLayout.LayoutParams(-1, -2);

        listTitleParams.topMargin = dp(28);
        listTitleParams.bottomMargin = dp(14);

        root.addView(listTitle, listTitleParams);

        // CITIZEN LIST
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);

        root.addView(listContainer);
    }

    private void loadLeaderboard() {

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                // LOAD CITY LEADERBOARD
                JSONArray array = new JSONArray(
                        makeRequest(BASE_URL));

                // LOAD LOGGED-IN CITIZEN RANK
                JSONObject myRank = null;

                try {
                    myRank = new JSONObject(
                            makeRequest(BASE_URL + "/my-rank"));
                } catch (Exception ignored) {
                    // Keep the public leaderboard available
                }

                JSONObject finalMyRank = myRank;

                runOnUiThread(() -> {
                    displayLeaderboard(array);

                    if (finalMyRank != null) {
                        displayMyRank(finalMyRank);
                    } else {
                        tvMyRank.setText(
                                "Unable to load your personal rank");
                    }
                });

            } catch (Exception e) {

                runOnUiThread(() ->
                        Toast.makeText(
                                this,
                                "Connection error: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    private String makeRequest(String requestUrl)
            throws Exception {

        HttpURLConnection connection = null;

        try {

            URL url = new URL(requestUrl);

            connection = (HttpURLConnection)
                    url.openConnection();

            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "Authorization", "Bearer " + token);

            connection.setRequestProperty(
                    "Accept", "application/json");

            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);

            int responseCode = connection.getResponseCode();

            if (responseCode < 200 || responseCode >= 300) {
                throw new Exception(
                        "Server response: " + responseCode);
            }

            InputStream inputStream =
                    connection.getInputStream();

            BufferedReader reader =
                    new BufferedReader(
                            new InputStreamReader(inputStream));

            StringBuilder response = new StringBuilder();

            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();

            return response.toString();

        } finally {

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private void displayMyRank(JSONObject citizen) {

        String rank = citizen.optString("rank", "null");
        String name = citizen.optString("name", "Citizen");
        int points = citizen.optInt("totalPoints", 0);

        if (rank.equals("null") || rank.isEmpty()) {

            tvMyRank.setText(
                    "Welcome, " + name +
                            "\nYou haven't earned any points yet!");

        } else {

            tvMyRank.setText(
                    "⭐ Your City Rank: #" + rank +
                            "\n" + name +
                            "  •  " + points + " Points");
        }
    }

    private void displayLeaderboard(JSONArray array) {

        listContainer.removeAllViews();
        podiumContainer.removeAllViews();

        if (array.length() == 0) {

            TextView empty = text(
                    "No citizens have earned rewards yet.",
                    15, TEXT_LIGHT, false);

            empty.setGravity(Gravity.CENTER);
            listContainer.addView(empty);

            TextView noChampions = text(
                    "Champions will appear here!",
                    14, TEXT_LIGHT, false);

            noChampions.setGravity(Gravity.CENTER);
            podiumContainer.addView(noChampions);

            return;
        }

        // TOP THREE PODIUM
        addPodium(array, 1, "🥈", "SILVER",
                Color.rgb(220, 225, 235));

        addPodium(array, 0, "🥇", "GOLD",
                Color.rgb(255, 238, 190));

        addPodium(array, 2, "🥉", "BRONZE",
                Color.rgb(245, 218, 195));

        // COMPLETE CITIZEN LIST
        for (int i = 0; i < array.length(); i++) {

            JSONObject citizen = array.optJSONObject(i);

            if (citizen == null) continue;

            String name = citizen.optString(
                    "name", "Citizen");

            int rank = citizen.optInt(
                    "rank", i + 1);

            int points = citizen.optInt(
                    "totalPoints", 0);

            addCitizenCard(rank, name, points);
        }
    }

    private void addPodium(
            JSONArray array,
            int index,
            String medal,
            String position,
            int cardColor) {

        if (index >= array.length()) return;

        JSONObject citizen = array.optJSONObject(index);

        if (citizen == null) return;

        String name = citizen.optString(
                "name", "Citizen");

        int points = citizen.optInt(
                "totalPoints", 0);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(5), dp(14), dp(5), dp(14));
        card.setBackground(rounded(cardColor, 16));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(0, -2, 1);

        params.setMargins(dp(4), 0, dp(4), 0);

        card.setLayoutParams(params);

        TextView medalView = text(
                medal, 29, NAVY, false);

        medalView.setGravity(Gravity.CENTER);

        TextView positionView = text(
                position, 11, NAVY, true);

        positionView.setGravity(Gravity.CENTER);

        TextView nameView = text(
                name, 12, TEXT_DARK, true);

        nameView.setGravity(Gravity.CENTER);
        nameView.setMaxLines(2);

        TextView pointsView = text(
                points + " pts", 13, BLUE, true);

        pointsView.setGravity(Gravity.CENTER);

        card.addView(medalView);
        card.addView(positionView);
        card.addView(nameView);
        card.addView(pointsView);

        podiumContainer.addView(card);
    }

    private void addCitizenCard(
            int rank, String name, int points) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));

        int cardColor = rank == 1
                ? Color.rgb(255, 247, 225)
                : Color.WHITE;

        card.setBackground(rounded(cardColor, 18));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        cardParams.bottomMargin = dp(12);

        card.setLayoutParams(cardParams);

        // RANK
        String rankText;

        if (rank == 1) {
            rankText = "🥇";
        } else if (rank == 2) {
            rankText = "🥈";
        } else if (rank == 3) {
            rankText = "🥉";
        } else {
            rankText = "#" + rank;
        }

        TextView rankView = text(
                rankText, 21, NAVY, true);

        rankView.setGravity(Gravity.CENTER);

        card.addView(rankView,
                new LinearLayout.LayoutParams(dp(55), -2));

        // CITIZEN DETAILS
        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        detailsParams.leftMargin = dp(12);

        TextView nameView = text(
                name, 16, TEXT_DARK, true);

        TextView pointsView = text(
                points + " points", 13, TEXT_LIGHT, false);

        LinearLayout.LayoutParams pointsParams =
                new LinearLayout.LayoutParams(-2, -2);

        pointsParams.topMargin = dp(5);

        details.addView(nameView);
        details.addView(pointsView, pointsParams);

        card.addView(details, detailsParams);

        // POINTS BADGE
        TextView pointsBadge = text(
                "★ " + points, 14, BLUE, true);

        pointsBadge.setGravity(Gravity.CENTER);
        pointsBadge.setPadding(
                dp(10), dp(8), dp(10), dp(8));

        pointsBadge.setBackground(rounded(
                Color.rgb(229, 239, 255), 12));

        card.addView(pointsBadge);

        listContainer.addView(card);
    }

    private TextView text(
            String value,
            float size,
            int color,
            boolean bold) {

        TextView view = new TextView(this);

        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    private GradientDrawable rounded(
            int color, int radius) {

        GradientDrawable drawable =
                new GradientDrawable();

        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(int value) {

        return (int) (value *
                getResources().getDisplayMetrics().density
                + 0.5f);
    }
}
