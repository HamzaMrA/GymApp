package com.hamza.gymapp.ui;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.hamza.gymapp.R;

/**
 * Metin paylaşımı: ACTION_SEND ile örtük Intent; hedef uygulama sistemin seçim penceresinden
 * seçilir.
 */
public final class ShareUtils {

    private ShareUtils() {
    }

    public static void shareText(Context context, String subject, String text) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.putExtra(Intent.EXTRA_TEXT, text);
        try {
            context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser_title)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.share_no_app, Toast.LENGTH_SHORT).show();
        }
    }
}
