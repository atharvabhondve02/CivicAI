
package com.civicai.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

public class RoleSelectionActivity extends AppCompatActivity {

    LinearLayout btnCitizen;
    LinearLayout btnOfficer;
    LinearLayout btnAdmin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        btnCitizen = findViewById(R.id.btnCitizen);
        btnOfficer = findViewById(R.id.btnOfficer);
        btnAdmin = findViewById(R.id.btnAdmin);

        btnCitizen.setOnClickListener(v ->
                openLogin("CITIZEN")
        );

        btnOfficer.setOnClickListener(v ->
                openLogin("OFFICER")
        );

        btnAdmin.setOnClickListener(v ->
                openLogin("ADMIN")
        );
    }

    private void openLogin(String role) {

        Intent intent = new Intent(
                RoleSelectionActivity.this,
                MainActivity.class
        );

        intent.putExtra("EXPECTED_ROLE", role);

        startActivity(intent);
    }
}
