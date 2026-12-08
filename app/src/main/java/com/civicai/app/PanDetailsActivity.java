
package com.civicai.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class PanDetailsActivity extends AppCompatActivity {

    private TextView btnPanBack;
    private TextView btnPanProtean;
    private TextView btnPanIncomeTax;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pan_details);

        btnPanBack = findViewById(R.id.btnPanBack);
        btnPanProtean = findViewById(R.id.btnPanProtean);
        btnPanIncomeTax = findViewById(R.id.btnPanIncomeTax);

        btnPanBack.setOnClickListener(v -> finish());

        btnPanProtean.setOnClickListener(v ->
                openWebsite("https://www.protean-tinpan.com/"));

        btnPanIncomeTax.setOnClickListener(v ->
                openWebsite("https://www.incometax.gov.in/"));
    }

    private void openWebsite(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to open website",
                    Toast.LENGTH_SHORT).show();
        }
    }
}
