package com.example.finalProject;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.a3.R;

import java.util.ArrayList;

public class SimpleImageListAdapter extends ArrayAdapter<ImageItem> {

    public SimpleImageListAdapter(Context context, int resource, ArrayList<ImageItem> objects) {
        super(context, resource, objects);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.list_item, parent, false);
        }

        ImageItem item = getItem(position);

        ImageView imageView = convertView.findViewById(R.id.photo);
        TextView tagsView = convertView.findViewById(R.id.tags);
        TextView dateView = convertView.findViewById(R.id.datetime);

        imageView.setImageBitmap(item.image);
        tagsView.setText("Tags: " + item.tags);
        dateView.setText(item.dateTime);

        return convertView;
    }
}
