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

public class CommentListAdapter extends ArrayAdapter<CommentItem> {

    public CommentListAdapter(Context ctx, int resource, ArrayList<CommentItem> items) {
        super(ctx, resource, items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.list_comments, parent, false);
        }

        CommentItem item = getItem(position);

        ImageView img = convertView.findViewById(R.id.comment_image);
        TextView name = convertView.findViewById(R.id.username);
        TextView text = convertView.findViewById(R.id.commentText);
        TextView date = convertView.findViewById(R.id.datetime);

        img.setImageResource(item.avatar);
        name.setText(item.name);
        text.setText(item.comment);
        date.setText(item.date);

        return convertView;
    }
}
