package com.example.finalProject;

import android.graphics.Bitmap;

public class ImageItem {
    Bitmap image;
    String tags;
    String dateTime;

    public ImageItem(Bitmap image, String tags, String dateTime) {
        this.image = image;
        this.tags = tags;
        this.dateTime = dateTime;
    }

}
