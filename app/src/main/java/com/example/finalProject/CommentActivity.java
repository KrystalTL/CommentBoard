package com.example.finalProject;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.a3.R;
import com.example.a3.BuildConfig;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CommentActivity extends AppCompatActivity {

    private SQLiteDatabase mydb;
    private static final String API_KEY = BuildConfig.API_KEY;
    private CheckBox sketchesCheckbox;

    ArrayList<String> previousComments = new ArrayList<>();
    ArrayList<CommentItem> commentData = new ArrayList<>();
    CommentListAdapter commentAdapter;
    OkHttpClient client = new OkHttpClient();
    String[][] friends = {
            {"Mickey Mouse", "mickey", "Playful and cheerful"},
            {"Elsa", "elsa", "Calm and magical"},
            {"Buzz Lightyear", "buzz", "Heroic explorer"},
            {"Stitch", "stitch", "Chaotic but sweet"},
            {"WALL-E", "walle", "Quient emotional robot"}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_comment);

        mydb = this.openOrCreateDatabase("mydb", Context.MODE_PRIVATE, null);
//
//        MyDBHelper helper = new MyDBHelper(this);
//        mydb = helper.getReadableDatabase();

        commentAdapter = new CommentListAdapter(this, R.layout.list_comments, commentData);
        ListView lv = findViewById(R.id.commentList);
        lv.setAdapter(commentAdapter);
    }

    public void find(View v) {
        sketchesCheckbox = findViewById(R.id.sketchesCheckbox);
        EditText tagBox = findViewById(R.id.tags_textbox);
        ListView lv = findViewById(R.id.resultList);

        Boolean includeSketches = sketchesCheckbox.isChecked();
        String input = tagBox.getText().toString().trim().toLowerCase();

        ArrayList<ImageItem> results = new ArrayList<>();

        // Parse the tags
        ArrayList<String> keywords = new ArrayList<>();
        if (!input.isEmpty()) {
            for (String s : input.split(",")) {
                String k = s.trim();
                if (!k.isEmpty()) keywords.add(k);
            }
        }

        // Build SQL
        StringBuilder sql = new StringBuilder("SELECT IMG, TAGS, DATE_TIME, TYPE FROM IMAGES");
        ArrayList<String> argsList = new ArrayList<>();

        boolean hasWhere = false;

        // Exclude sketches if box is unchecked
        if (!includeSketches) {
            sql.append(" WHERE TYPE = 'img'");
            hasWhere = true;
        }

        // Tag Filters
        if (!keywords.isEmpty()) {
            if (!hasWhere) {
                sql.append(" WHERE ");
            } else {
                sql.append(" AND ");
            }

            sql.append(" (");
            for (int i = 0; i < keywords.size(); i++) {
                sql.append("((',' || TAGS || ',') LIKE ?)");
                argsList.add("%," + keywords.get(i) + ",%");
                if (i < keywords.size() - 1) sql.append(" OR ");
            }
            sql.append(") ");

        }

        sql.append(" ORDER BY DATE_TIME DESC");
        String[] args = argsList.toArray(new String[0]);

        // Run the query
        Cursor c = mydb.rawQuery(sql.toString(), args);
        try {
            while (c.moveToNext()) {
                byte[] blob = c.getBlob(c.getColumnIndexOrThrow("IMG"));
                Bitmap bmp = BitmapFactory.decodeByteArray(blob, 0, blob.length);

                String date = c.getString(c.getColumnIndexOrThrow("DATE_TIME"));
                String tags = c.getString(c.getColumnIndexOrThrow("TAGS"));

                results.add(new ImageItem(bmp, tags, date));
            }
        } finally {
            c.close();
        }

        // Set adapter
        ImageListAdapter adapter = new ImageListAdapter(this, R.layout.list_check, results);
        lv.setAdapter(adapter);
        lv.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        lv.setOnItemClickListener((parent, view1, position, id) -> {
            adapter.setSelectedPosition(position);  // Update adapter selection
            adapter.notifyDataSetChanged();

            ImageItem selected = results.get(position);

            TextView selectedLabel = findViewById(R.id.tags_selection);
            selectedLabel.setText(selected.tags);
        });
    }

    public void commentButton(View v) {
        Log.e("COMMENT_BUTTON", "Pressed comment button!");
        TextView selectedLabel = findViewById(R.id.tags_selection);
        String selectedTags = selectedLabel.getText().toString().trim();

        if (selectedTags.isEmpty()) {
            Toast.makeText(this, "No image selected!", Toast.LENGTH_SHORT).show();
            return;
        }

        commentData.clear();

        int total = 7 + (int)(Math.random() * 4); // 7–10 comments
        ArrayList<String> namesToUse = new ArrayList<>();

        // Randomly pick friends (with repeats)
        for (int i = 0; i < total; i++) {
            int idx = (int)(Math.random() * friends.length);
            namesToUse.add(friends[idx][0]);
        }

        // Fill temporary loading comments (for UI)
        for (String fname : namesToUse) {
            int avatar = 0;
            for (String[] f : friends) {
                if (f[0].equalsIgnoreCase(fname)) {
                    avatar = getResources().getIdentifier(f[1], "drawable", getPackageName());
                    break;
                }
            }
            if (avatar == 0) avatar = R.drawable.avatar;
            String timestamp = java.text.DateFormat.getDateTimeInstance().format(new java.util.Date());

            commentData.add(new CommentItem(
                    avatar,
                    fname,
                    "Loading...",
                    timestamp
            ));
        }

        commentAdapter.notifyDataSetChanged();

        callGemini(namesToUse, selectedTags);
    }

    // Call gemini method to create comments
    void callGemini(ArrayList<String> names, String tags) {
        Log.e("CALL_GEMINI", "API request starting!");

        // Build list of friend names for prompt
        StringBuilder sb = new StringBuilder();
        for (String n : names) sb.append(n).append(", ");

        String prompt =
                "Generate " + names.size() + " social media comments. "
                        + "Each comment must follow these strict rules:\n\n"

                        + "1. FORMAT: Return ONLY the comments, one per line, with NO numbering.\n"
                        + "2. ORDER: The comments must appear in EXACTLY this order: " + sb.toString() + "\n"
                        + "3. LENGTH: Each comment must be between 8–20 words.\n"
                        + "4. VOICE MATCHING: EACH comment MUST strongly match the personality traits:\n"
                        + "   - Mickey Mouse: playful, cheerful, energetic\n"
                        + "   - Elsa: calm, magical, gentle\n"
                        + "   - Buzz Lightyear: heroic, brave, dramatic\n"
                        + "   - Stitch: chaotic, silly, mischievous\n"
                        + "   - WALL-E: quiet, emotional, simple, sweet\n"
                        + "5. RELEVANCE: Each comment must refer to the image tags: " + tags + "\n"
                        + "6. NO LISTS, NO QUOTES, NO LABELS. **Only raw comment lines.**\n\n"

                        + "Now generate the " + names.size() + " comments.";

        String json = "{\"contents\":[{\"parts\":[{\"text\":\"" + prompt + "\"}]}]}";
        RequestBody body = RequestBody.create(json, MediaType.get("application/json"));

        Request r = new Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=" + API_KEY)
                .post(body)
                .build();

        client.newCall(r).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) return;

                try {
                    String res = response.body().string();
                    JSONObject obj = new JSONObject(res);
                    JSONArray parts = obj.getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts");

                    String fullText = parts.getJSONObject(0).getString("text");

                    Log.e("RAW_GEMINI", "RESPONSE = \n" + fullText);

                    // Split the newline-separated comments
                    // Remove numbering or quotes
                    fullText = fullText.replaceAll("^\\s*\\[", "");
                    fullText = fullText.replaceAll("]$", "");
                    fullText = fullText.replace("\"", "");
                    fullText = fullText.replace("*", "");
                    fullText = fullText.replace("-", "");

                    String[] lines = fullText.split("\n");

                    runOnUiThread(() -> {
                        for (int i = 0; i < Math.min(lines.length, commentData.size()); i++) {
                            commentData.get(i).comment = lines[i].trim();
                        }
                        commentAdapter.notifyDataSetChanged();
                    });

                } catch (Exception e) {
                    Log.e("GeminiParse", e.toString());
                }
            }

            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("GeminiFail", e.toString());
            }
        });
    }
    // Hard cut off at 20 words for comments
    private String trimTo20Words(String text) {
        String[] words = text.split("\\s+");
        if (words.length <= 20) return text;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) sb.append(words[i]).append(" ");
        return sb.toString().trim();
    }

    public void back(View v) {
        // Closes the current activity and returns to MainActivity
        finish();
    }
}

