package com.example.finalProject;

import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.a3.R;
import com.google.api.client.extensions.android.http.AndroidHttp;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.vision.v1.Vision;
import com.google.api.services.vision.v1.VisionRequestInitializer;
import com.google.api.services.vision.v1.model.AnnotateImageRequest;
import com.google.api.services.vision.v1.model.BatchAnnotateImagesRequest;
import com.google.api.services.vision.v1.model.BatchAnnotateImagesResponse;
import com.google.api.services.vision.v1.model.EntityAnnotation;
import com.google.api.services.vision.v1.model.Feature;
import com.google.api.services.vision.v1.model.Image;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.a3.BuildConfig;

public class PhotoActivity extends AppCompatActivity {
    private SQLiteDatabase mydb;
//    private final String API_KEY = "AIzaSyCxzXRipZxkT-rwrZs0MAkLYGR6OPRulWc";
    private static final String API_KEY = BuildConfig.API_KEY;
    static final int CAMERA_REQUEST = 100;
    ImageView photoDisplay;
    Bitmap capturedImage;
    private TextView tags_textbox;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_photo);
        photoDisplay = findViewById(R.id.photoDisplay);

        mydb = this.openOrCreateDatabase("mydb", Context.MODE_PRIVATE, null);

//        mydb.execSQL("DROP TABLE IF EXISTS IMAGES");

        mydb.execSQL("CREATE TABLE IF NOT EXISTS IMAGES(" +
                "IMG BLOB, " +
                "DATE_TIME STRING, " +
                "TAGS STRING, " +
                "TYPE STRING)");
    }

    public void camera(View view) {
        // Check camera permission at runtime
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST);
        } else {
            // Permission already granted
            Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            startActivityForResult(intent, CAMERA_REQUEST);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        Log.d("CAMERA", "onActivityResult triggered");
        if (requestCode == CAMERA_REQUEST && resultCode == RESULT_OK) {
            Bundle extras = data.getExtras();
            if (extras == null) {
                Log.e("CAMERA", "Extras bundle is null!");
                return;
            }

            capturedImage = (Bitmap) extras.get("data");
            if (capturedImage == null) {
                Log.e("CAMERA", "Captured image is null!");
            } else {
                Log.d("CAMERA", "Bitmap received: " + capturedImage.getWidth() + "x" + capturedImage.getHeight());
                photoDisplay.setImageBitmap(capturedImage);
            }
        }
//        if (requestCode == CAMERA_REQUEST && resultCode == RESULT_OK) {
//            Bundle extras = data.getExtras();
//            capturedImage = (Bitmap) extras.get("data");
//            photoDisplay.setImageBitmap(capturedImage);
//        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            // Try launching camera again
            Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
            startActivityForResult(intent, CAMERA_REQUEST);
        }
    }

    public void save(View view) {
        ImageView imgView = findViewById(R.id.photoDisplay);
        imgView.setDrawingCacheEnabled(true);
        imgView.buildDrawingCache();
        Bitmap bmp = imgView.getDrawingCache();
        if (bmp == null) {
            return;
        }

        // Get tags that user inputs
        EditText tags = findViewById(R.id.tags_textbox);
        String singleTags = cleanTags(tags != null ? tags.getText().toString() : "") ;

        String now = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());

        ContentValues cv = new ContentValues();
        cv.put("IMG", bitmapToBytes(bmp));
        cv.put("DATE_TIME", now);
        cv.put("TAGS", singleTags);
        cv.put("TYPE", "img");

        mydb.insert("IMAGES", null, cv);
    }

    public void find(View view) {
        EditText tag = findViewById(R.id.find_text);
        String rawInput = tag.getText().toString().trim().toLowerCase();

        ArrayList<String> keywords = new ArrayList<>();

        // Parse CSV keywords
        if (!rawInput.isEmpty()) {
            for (String s : rawInput.split(",")) {
                s = s.trim();
                if (!s.isEmpty()) keywords.add(s);
            }
        }

        StringBuilder sql = new StringBuilder(
                "SELECT IMG, DATE_TIME, TAGS FROM IMAGES"
        );

        ArrayList<String> argsList = new ArrayList<>();
        boolean hasWhere = false;

        // Apply OR logic for keywords
        if (!keywords.isEmpty()) {
            sql.append(" WHERE (");

            for (int i = 0; i < keywords.size(); i++) {
                sql.append("((',' || TAGS || ',') LIKE ?)");
                argsList.add("%," + keywords.get(i) + ",%");
                if (i < keywords.size() - 1) sql.append(" OR ");
            }

            sql.append(")");
            hasWhere = true;
        }

        sql.append(" ORDER BY DATE_TIME DESC");

        String[] args = argsList.isEmpty() ? null : argsList.toArray(new String[0]);

        // Run the query
        ArrayList<ImageItem> list = new ArrayList<>();
        Cursor c = mydb.rawQuery(sql.toString(), args);

        try {
            while (c.moveToNext()) {
                byte[] blob = c.getBlob(c.getColumnIndexOrThrow("IMG"));
                Bitmap bmp = BitmapFactory.decodeByteArray(blob, 0, blob.length);
                String date = c.getString(c.getColumnIndexOrThrow("DATE_TIME"));
                String tags = c.getString(c.getColumnIndexOrThrow("TAGS"));

                list.add(new ImageItem(bmp, tags, date));
            }
        } finally {
            c.close();
        }

        SimpleImageListAdapter adapter =
                new SimpleImageListAdapter(this, R.layout.list_item, list);

        ListView lv = findViewById(R.id.resultList);
        lv.setAdapter(adapter);
    }



    private static byte[] bitmapToBytes(Bitmap bmp) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
        return bos.toByteArray();
    }

    private static String cleanTags(String raw) {
        if (raw == null) return "";
        String[] parts = raw.split(",");
        ArrayList<String> cleaned = new ArrayList<>();
        for (String p : parts) {
            String t = p.trim().toLowerCase();
            if (!t.isEmpty()) cleaned.add(t);
        }
        return String.join(",", cleaned);
    }

    private void fillSearch(int imageViewId, int infoViewId, int idx,
                            ArrayList<byte[]> imgs,
                            ArrayList<String> dates,
                            ArrayList<String> tags) {
        ImageView iv = findViewById(imageViewId);
        TextView tv = findViewById(infoViewId);

        if (iv == null || tv == null) {
            return;
        }
        if (idx < imgs.size()) {
            iv.setBackground(null);
            iv.setImageBitmap(bytesToBitmap(imgs.get(idx)));
            tv.setText("tags: " + tags.get(idx) + "\nsaved: " + dates.get(idx));
        } else {
            // Gray placeholder
            iv.setImageBitmap(null);
            iv.setBackground(new android.graphics.drawable.ColorDrawable(0xFFCCCCCC));
            tv.setText("unavailable");
        }
    }
    private static android.graphics.Bitmap bytesToBitmap(byte[] data) {
        return android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length);
    }

    public void back(View view) {
        finish(); // closes the current activity and returns to MainActivity
    }

    public void tags(View view) {
        if (capturedImage == null) {
            Toast.makeText(this, "Please take a photo first.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Run Vision API in a background thread
        new Thread(() -> {
            try {
                myVision(capturedImage);
            } catch (IOException e) {
                Log.e("Vision", "Error: " + e);
                runOnUiThread(() ->
                        Toast.makeText(this, "Classification failed.", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
    // Send captured image to google cloud vision API to get labels
    // API returns detected objects (labels) w/ confidence scores
    private void myVision(Bitmap bitmap) throws IOException {
        //1. ENCODE image.
        ByteArrayOutputStream bout = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, bout);
        com.google.api.services.vision.v1.model.Image myimage = new Image();
        myimage.encodeContent(bout.toByteArray());

        //2. PREPARE AnnotateImageRequest
        AnnotateImageRequest annotateImageRequest = new AnnotateImageRequest();
        annotateImageRequest.setImage(myimage);
        com.google.api.services.vision.v1.model.Feature f = new Feature();
        f.setType("LABEL_DETECTION");
        // Limit to top 3 results
        f.setMaxResults(3);
        // Attach features to request
        annotateImageRequest.setFeatures(Collections.singletonList(f));

        //3.BUILD the Vision
        HttpTransport httpTransport = AndroidHttp.newCompatibleTransport();
        GsonFactory jsonFactory = GsonFactory.getDefaultInstance();
        // Vision.Builder sets up client w/ API key and request initializer
        Vision.Builder builder = new Vision.Builder(httpTransport, jsonFactory, null);
        builder.setVisionRequestInitializer(new VisionRequestInitializer(API_KEY));
        Vision vision = builder.build();

        // 4. CALL Vision API
        BatchAnnotateImagesRequest batchRequest = new BatchAnnotateImagesRequest();
        batchRequest.setRequests(Collections.singletonList(annotateImageRequest));

        // Create and execute Vision API call
        Vision.Images.Annotate task = vision.images().annotate(batchRequest);
        task.setDisableGZipContent(true);
        BatchAnnotateImagesResponse response = task.execute();

//        // 5. Log and show raw JSON in the TextView
//        String jsonOutput = response.toPrettyString();
//        Log.v("MYTAG", jsonOutput);
//
//        // Update UI on main thread
//        EditText tagsBox = findViewById(R.id.tags_textbox);
//        runOnUiThread(() -> tagsBox.setText(jsonOutput));
        // Extract label annotations
        List<EntityAnnotation> labels = response.getResponses().get(0).getLabelAnnotations();

        // Build a simple comma-separated list of the top 3 descriptions
        StringBuilder tagsBuilder = new StringBuilder();
        if (labels != null) {
            for (int i = 0; i < Math.min(labels.size(), 2); i++) {
                if (i > 0) tagsBuilder.append(", ");
                tagsBuilder.append(labels.get(i).getDescription());
            }
        }

        String tagsResult = tagsBuilder.toString();
        Log.v("MYTAG", "Top labels: " + tagsResult);

        // Update UI with just the tag names
        runOnUiThread(() -> {
            EditText tagsBox = findViewById(R.id.tags_textbox);
            tagsBox.setText(tagsResult);
            Toast.makeText(this, "Tags: " + tagsResult, Toast.LENGTH_SHORT).show();
        });

    }

}
