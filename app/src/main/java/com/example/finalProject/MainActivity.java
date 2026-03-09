package com.example.finalProject;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.example.a3.R;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button photoButton = findViewById(R.id.photoButton);
        Button sketchButton = findViewById(R.id.sketchButton);
        Button commentButton = findViewById(R.id.commentButton);

        photoButton.setOnClickListener(v -> startActivity(new Intent(this, PhotoActivity.class)));

        sketchButton.setOnClickListener(v -> startActivity(new Intent(this, SketchActivity.class)));

        commentButton.setOnClickListener(v -> startActivity(new Intent(this, CommentActivity.class)));
    }
}