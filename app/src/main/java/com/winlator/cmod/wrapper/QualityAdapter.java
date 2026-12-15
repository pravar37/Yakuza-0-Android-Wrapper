package com.winlator.cmod.wrapper;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.winlator.cmod.R;

public class QualityAdapter extends ArrayAdapter<QualityProfile> {
    private final LayoutInflater inflater;

    public QualityAdapter(Context context) {
        super(context, R.layout.item_preset, QualityProfile.values());
        inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return item(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        return item(position, convertView, parent);
    }

    private View item(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(R.layout.item_preset, parent, false);
        TextView label = view.findViewById(R.id.presetLabel);
        label.setText(getItem(position).label);
        return view;
    }
}
