package com.example.vgposrpt;

import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;

public class SnackbarHelper {
    public enum Type {
        ERROR(R.drawable.ic_error, Color.parseColor("#B00020")),
        WARNING(R.drawable.ic_warning, Color.parseColor("#FFA000")),
        INFO(R.drawable.ic_info, Color.parseColor("#06402B"));

        final int iconRes;
        final int bgColor;

        Type(int iconRes, int bgColor) {
            this.iconRes = iconRes;
            this.bgColor = bgColor;
        }
    }
    public static void show(
            View rootView,
            String message,
            Type type,
            @Nullable String actionText,
            @Nullable View.OnClickListener actionListener,
            @Nullable Snackbar.Callback callback
            ) {
        int duration = (type == Type.INFO) ? Snackbar.LENGTH_SHORT: (actionText!=null) ? Snackbar.LENGTH_INDEFINITE : Snackbar.LENGTH_LONG;
        Snackbar snackbar = Snackbar.make(rootView, message, duration);

        // Set background color
        View snackbarView = snackbar.getView();
        snackbarView.setBackgroundColor(Color.WHITE);
        snackbarView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
        // Attach icon to the internal TextView
        TextView textView = snackbarView.findViewById(com.google.android.material.R.id.snackbar_text);
        textView.setCompoundDrawablesWithIntrinsicBounds(type.iconRes, 0, 0, 0);
        textView.setCompoundDrawablePadding(16);
        textView.setTextColor(type.bgColor);
        textView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;

        // Configure the action button if provided
        if (actionText != null && actionListener != null) {
            snackbar.setAction(actionText, actionListener);
            snackbar.setActionTextColor(type.bgColor); // Makes action button clearly visible
        }
        if(callback!=null){
            snackbar.setCallback(callback);
        }
        snackbar.show();
    }
}
