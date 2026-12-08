
package com.civicai.app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.app.AlertDialog;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.UUID;

public class ScanActivity extends AppCompatActivity {

    LinearLayout cameraPreview, aiResultCard;
    Button btnCapture, btnGallery;
    Button btnConfirmCategory, btnChangeCategory;
    TextView btnBack, tvDetectedCategory, tvConfidence;
    ProgressBar confidenceProgress;

    AIHelper aiHelper;

    String selectedCategory = "";
    Float aiConfidence = null;

    String selectedImagePath = "";

    ActivityResultLauncher<Void> cameraLauncher;
    ActivityResultLauncher<String> galleryLauncher;

    String[] categories = {
            "Pothole",
            "Garbage",
            "Broken Streetlight",
            "Water Leakage",
            "Damaged Road"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scan);

        cameraPreview = findViewById(R.id.cameraPreview);
        aiResultCard = findViewById(R.id.aiResultCard);

        btnCapture = findViewById(R.id.btnCapture);
        btnGallery = findViewById(R.id.btnGallery);
        btnBack = findViewById(R.id.btnBack);

        tvDetectedCategory = findViewById(R.id.tvDetectedCategory);
        tvConfidence = findViewById(R.id.tvConfidence);
        confidenceProgress = findViewById(R.id.confidenceProgress);

        btnConfirmCategory = findViewById(R.id.btnConfirmCategory);
        btnChangeCategory = findViewById(R.id.btnChangeCategory);

        try {
            aiHelper = new AIHelper(this);
        } catch (Exception e) {
            Toast.makeText(this,
                    "AI model loading failed: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                bitmap -> {
                    if (bitmap != null) {
                        try {
                            selectedImagePath = saveCameraImage(bitmap);
                            showImage(bitmap);
                        } catch (Exception e) {
                            Toast.makeText(this,
                                    "Unable to save camera image",
                                    Toast.LENGTH_LONG).show();
                        }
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

        btnCapture.setOnClickListener(v ->
                cameraLauncher.launch(null));

        btnGallery.setOnClickListener(v ->
                galleryLauncher.launch("image/*"));

        btnBack.setOnClickListener(v -> finish());

        btnConfirmCategory.setOnClickListener(v -> {

            if (!selectedCategory.isEmpty()) {

                if (selectedImagePath.isEmpty()) {
                    Toast.makeText(this,
                            "Please capture or select an image first",
                            Toast.LENGTH_SHORT).show();
                    return;
                }

                Intent intent = new Intent(
                        ScanActivity.this,
                        ComplaintDetailsActivity.class
                );

                intent.putExtra("CATEGORY", selectedCategory);
                intent.putExtra("IMAGE_PATH", selectedImagePath);

                if (aiConfidence != null) {
                    intent.putExtra("AI_CONFIDENCE", aiConfidence);
                }

                startActivity(intent);
            }
        });

        btnChangeCategory.setOnClickListener(v ->
                showCategoryOptions());
    }

    private String saveCameraImage(Bitmap bitmap) throws IOException {

        File directory = new File(getCacheDir(), "complaint_images");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Unable to create image folder");
        }

        File imageFile = new File(
                directory,
                UUID.randomUUID() + ".jpg"
        );

        FileOutputStream outputStream =
                new FileOutputStream(imageFile);

        bitmap.compress(
                Bitmap.CompressFormat.JPEG,
                90,
                outputStream
        );

        outputStream.flush();
        outputStream.close();

        return imageFile.getAbsolutePath();
    }

    private String saveGalleryImage(Uri uri) throws IOException {

        String mimeType = getContentResolver().getType(uri);

        String extension = ".jpg";

        if (mimeType != null) {
            if (mimeType.equalsIgnoreCase("image/png")) {
                extension = ".png";
            } else if (mimeType.equalsIgnoreCase("image/webp")) {
                extension = ".webp";
            } else if (mimeType.equalsIgnoreCase("image/jpeg")) {
                extension = ".jpg";
            } else {
                throw new IOException("Unsupported image type");
            }
        }

        File directory = new File(getCacheDir(), "complaint_images");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Unable to create image folder");
        }

        File imageFile = new File(
                directory,
                UUID.randomUUID() + extension
        );

        InputStream inputStream =
                getContentResolver().openInputStream(uri);

        if (inputStream == null) {
            throw new IOException("Unable to open selected image");
        }

        FileOutputStream outputStream =
                new FileOutputStream(imageFile);

        byte[] buffer = new byte[8192];
        int bytesRead;

        try {
            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
            }
        } finally {
            inputStream.close();
            outputStream.close();
        }

        return imageFile.getAbsolutePath();
    }

    private void showImage(Bitmap bitmap) {

        ImageView imageView = createImageView();
        imageView.setImageBitmap(bitmap);

        displayImage(imageView);
        runPrediction(bitmap);
    }

    private void showImage(Uri uri) {

        try {
            selectedImagePath = saveGalleryImage(uri);

            InputStream inputStream =
                    getContentResolver().openInputStream(uri);

            if (inputStream == null) {
                throw new IOException("Unable to open selected image");
            }

            Bitmap bitmap;

            try {
                bitmap = BitmapFactory.decodeStream(inputStream);
            } finally {
                inputStream.close();
            }

            if (bitmap == null) {
                throw new IOException("Unable to read selected image");
            }

            ImageView imageView = createImageView();
            imageView.setImageBitmap(bitmap);

            displayImage(imageView);
            runPrediction(bitmap);

        } catch (Exception e) {

            selectedImagePath = "";

            Toast.makeText(this,
                    "Image error: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void runPrediction(Bitmap bitmap) {

        if (aiHelper == null) {
            Toast.makeText(this,
                    "AI model is not available",
                    Toast.LENGTH_LONG).show();
            return;
        }

        try {
            String result = aiHelper.predict(bitmap);

            int start = result.lastIndexOf(" (");
            int end = result.lastIndexOf("%)");

            if (start == -1 || end == -1 || end <= start) {
                Toast.makeText(this,
                        "Prediction: " + result,
                        Toast.LENGTH_LONG).show();
                return;
            }

            selectedCategory = result.substring(0, start);

            aiConfidence = Float.parseFloat(
                    result.substring(start + 2, end)
            );

            tvDetectedCategory.setText(
                    selectedCategory + " detected"
            );

            tvConfidence.setText(String.format(
                    Locale.US,
                    "%.1f%% model confidence",
                    aiConfidence
            ));

            confidenceProgress.setProgress(
                    Math.max(0, Math.min(100, Math.round(aiConfidence)))
            );

            aiResultCard.setVisibility(View.VISIBLE);

        } catch (Exception e) {

            Toast.makeText(this,
                    "Prediction failed: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showCategoryOptions() {

        new AlertDialog.Builder(this)
                .setTitle("Choose correct category")
                .setItems(categories, (dialog, which) -> {

                    selectedCategory = categories[which];

                    aiConfidence = null;

                    tvDetectedCategory.setText(
                            selectedCategory + " (selected by you)"
                    );

                    tvConfidence.setText("Manual category selection");

                    confidenceProgress.setProgress(0);
                })
                .show();
    }

    private ImageView createImageView() {

        ImageView imageView = new ImageView(this);

        imageView.setLayoutParams(
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.MATCH_PARENT
                )
        );

        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);

        return imageView;
    }

    private void displayImage(ImageView imageView) {

        cameraPreview.removeAllViews();
        cameraPreview.addView(imageView);
    }

    @Override
    protected void onDestroy() {

        if (aiHelper != null) {
            aiHelper.close();
        }

        super.onDestroy();
    }
}
