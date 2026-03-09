package com.example.finalProject;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

public class MyDrawingArea extends View {
    // Create single path to store entire sketch
    // Path created by each finger move and is rendered by onDraw()
    Path path = new Path();

    public MyDrawingArea(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public MyDrawingArea(Context context) {
        super(context);
    }

    public MyDrawingArea(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public MyDrawingArea(Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
    }

    Bitmap bmp;
    // Create new empty Bitmap that's teh same size of the view
//    public Bitmap getBitmap() {
//        bmp = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
//        // Create canvas so you can draw on bitmap
//        Canvas c = new Canvas(bmp);
//        // Temporary paint used for exporting
//        Paint p = new Paint();
//        p.setColor(Color.BLACK);
//        p.setStyle(Paint.Style.STROKE);
//        p.setAntiAlias(true);
//        p.setStrokeWidth(5);
//        // Copies path onto the bitmap canvas with the paint
//        c.drawPath(path, p);
//        return bmp;
//    }
    public Bitmap getBitmap() {
        // Create a bitmap with the same size as the view
        Bitmap bmp = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // Fill the background white for Vision clarity
        c.drawColor(Color.WHITE);

        // Use a thicker, solid black stroke to ensure Vision sees shapes clearly
        Paint p = new Paint();
        p.setColor(Color.BLACK);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(12f);
        p.setAntiAlias(true);

        // Draw your current red path in black for higher contrast before sending to Vision
        c.drawPath(path, p);

        return bmp;
    }


    // Called whenever view needs to render
    @Override
    protected void onDraw(Canvas canvas){
        super.onDraw(canvas);

        Paint p = new Paint();
        p.setColor(Color.RED);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(5f);

        // Draws current path to screen using red paint
        canvas.drawPath(path, p);
        // Request redraw immediately so the drawing is updated live
        invalidate();
    }

    // Gets touch coordinates relative to view and what action type it is (up/down/move)
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        int action = event.getAction();

        // When down action is detected create new subpath at that point
        if(action == MotionEvent.ACTION_DOWN) {
            path.moveTo(x,y);
        } else if(action == MotionEvent.ACTION_MOVE) {
            path.lineTo (x,y);
        }
        return true;
    }

    public void clearCanvas(){
        // Reset all segments in the path object
        path.reset();
        // Ask to redraw the view
        invalidate();
    }

}
