package com.example.finalProject;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.a3.R;

import java.util.ArrayList;

public class ImageListAdapter extends ArrayAdapter<ImageItem> {

    private int selectedPosition = -1;
    public ImageListAdapter(Context context, int resource, ArrayList<ImageItem> objects) {
        super(context, resource, objects);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.list_check, parent, false);
        }

        ImageItem item = getItem(position);

        CheckBox check = convertView.findViewById(R.id.row_check);
        ImageView img = convertView.findViewById(R.id.imageView);
        TextView tags = convertView.findViewById(R.id.tags);
        TextView date = convertView.findViewById(R.id.datetime);

        // Populate row
        img.setImageBitmap(item.image);
        tags.setText("Tags: " + item.tags);
        date.setText(item.dateTime);

        // Ensure only one checkbox is selected
        check.setChecked(position == selectedPosition);

        // Avoid checkbox stealing focus/click
        check.setFocusable(false);
        check.setClickable(false);

//        // Clicking the entire row selects it
//        convertView.setOnClickListener(v -> {
//            selectedPosition = position;
//            notifyDataSetChanged();   // Refresh checkboxes
//        });

        return convertView;
//        if (convertView == null) {
//            convertView = LayoutInflater.from(getContext())
//                    .inflate(R.layout.list_item, parent, false);
//        }
//
//        ImageItem currentItem = getItem(position);
//
//        ImageView imageView = convertView.findViewById(R.id.photo);
//        TextView tagsView = convertView.findViewById(R.id.tags);
//        TextView dateView = convertView.findViewById(R.id.datetime);
//
//        imageView.setImageBitmap(currentItem.image);
//        tagsView.setText("Tags: " + currentItem.tags);
//        dateView.setText(currentItem.dateTime);
//
//        return convertView;
    }

    public void setSelectedPosition(int pos) {
        this.selectedPosition = pos;
    }
}
