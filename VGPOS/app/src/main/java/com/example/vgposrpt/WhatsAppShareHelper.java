package com.example.vgposrpt;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;

public class WhatsAppShareHelper {

    public static void sharePdfToWhatsApp(Context context, File pdfFile, String phoneNumberWithCountryCode) {
        if (pdfFile == null || !pdfFile.exists()) {
            Toast.makeText(context, "Receipt PDF not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // 1. Convert File to Content URI via FileProvider
        Uri pdfUri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".provider",
                pdfFile
        );

        // 2. Build Share Intent
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Thank you for your purchase! Here is your receipt.");
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        // Optional: Pre-fill customer's WhatsApp chat (e.g., "919876543210")
        if (phoneNumberWithCountryCode != null && !phoneNumberWithCountryCode.isEmpty()) {
            String cleanNumber = phoneNumberWithCountryCode.replaceAll("[^0-9]", "");
            shareIntent.putExtra("jid", cleanNumber + "@s.whatsapp.net");
        }

        // 3. Target WhatsApp directly (falls back to WhatsApp Business or Chooser)
        shareIntent.setPackage("com.whatsapp");

        try {
            context.startActivity(shareIntent);
        } catch (ActivityNotFoundException e) {
            // Try WhatsApp Business if standard WhatsApp isn't installed
            shareIntent.setPackage("com.whatsapp.w4b");
            try {
                context.startActivity(shareIntent);
            } catch (ActivityNotFoundException ex) {
                // Fallback to standard Android share sheet
                shareIntent.setPackage(null);
                context.startActivity(Intent.createChooser(shareIntent, "Share Receipt PDF"));
            }
        }
    }
}

