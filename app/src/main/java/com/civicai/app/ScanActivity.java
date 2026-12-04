package com.civicai.app;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

public class ScanActivity extends AppCompatActivity {

    LinearLayout cameraPreview;
    Button btnCapture, btnGallery;
    TextView btnBack;

    ActivityResultLauncher<Void> cameraLauncher;
    ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        cameraPreview = findViewById(R.id.cameraPreview);
        btnCapture = findViewById(R.id.btnCapture);
        btnGallery = findViewById(R.id.btnGallery);
        btnBack = findViewById(R.id.btnBack);

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                bitmap -> {
                    if (bitmap != null) {
                        showImage(bitmap);
                    }
                }
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        showImage(uri);
                    }
                }
        );

        btnCapture.setOnClickListener(v -> cameraLauncher.launch(null));

        btnGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        btnBack.setOnClickListener(v -> finish());
    }

    private void showImage(Bitmap bitmap) {
        ImageView imageView = createImageView();
        imageView.setImageBitmap(bitmap);
        displayImage(imageView);

        Toast.makeText(this,
                "Photo captured successfully!",
                Toast.LENGTH_SHORT).show();
    }

    private void showImage(Uri uri) {
        ImageView imageView = createImageView();
        imageView.setImageURI(uri);
        displayImage(imageView);

        Toast.makeText(this,
                "Photo selected successfully!",
                Toast.LENGTH_SHORT).show();
    }

    private ImageView createImageView() {
        ImageView imageView = new ImageView(this);
        imageView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
        ));
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        return imageView;
    }

    private void displayImage(ImageView imageView) {
        cameraPreview.removeAllViews();
        cameraPreview.addView(imageView);
    }
}
