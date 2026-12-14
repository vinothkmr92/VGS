package com.example.vgposrpt;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class ReceiptPdfGenerator {
    public File generateThermalPdf(Context context,BillDetails bD) {
        // 1. Set Width (226 pts = 80mm, 164 pts = 58mm)
        int pageWidth = 226;
        int margin = 10;
        int lineHeight = 14;

        // 2. Calculate Dynamic Height based on content
        int headerHeight = 80;
        int itemsHeight = bD.billProducts.size() * (lineHeight * 2); // 2 lines per item (Name + Qty/Price)
        int footerHeight = 100;
        int totalPageHeight = headerHeight + itemsHeight + footerHeight;

        // 3. Initialize PdfDocument
        PdfDocument pdfDocument = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, totalPageHeight, 1).create();
        PdfDocument.Page page = pdfDocument.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        // 4. Configure Paints (Monospace works best for receipt alignment)
        Paint paint = new Paint();
        paint.setColor(Color.BLACK);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));

        int y = 20; // Starting Y coordinate

        // --- HEADER ---
        paint.setTextSize(12f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(CommonUtil.ReceiptHeader, pageWidth / 2f, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(CommonUtil.ReceiptAddress, pageWidth / 2f, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(CommonUtil.ReceiptAddress_2, pageWidth / 2f, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Bill No: " + bD.BillNo, margin, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.NORMAL));
        SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy hh:mm aaa", Locale.getDefault());
        String dateStr = format.format(bD.billDate);
        canvas.drawText("Bill Date: "+ dateStr,margin,y,paint);
        y+=lineHeight;
        if(!bD.MemberName.isEmpty()){
            paint.setTextSize(8f);
            paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.NORMAL));
            canvas.drawText("Member Name: "+ bD.MemberName,margin,y,paint);
            y+=lineHeight;
        }
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawLine(margin, y, pageWidth - margin, y, paint);
        y += lineHeight;
        /*
        paint.setTextSize(10f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD));
        canvas.drawText("ITEM NAME       QTY    MRP     PRICE    AMOUNT",margin,y,paint);
        y+=lineHeight;

        // Divider Line
        canvas.drawLine(margin, y, pageWidth - margin, y, paint);
        y += lineHeight;*/

        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        // --- ITEMS ---
        for (Product item : bD.billProducts) {
            // Item Name (Left Aligned)
            paint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(item.getProductName(), margin, y, paint);
            y += lineHeight - 2;

            // Qty x Price (Left) & Total (Right)
            String qtyPrice = item.getQty() + " x " + String.format("%.2f", item.getPrice());
            String itemTotal = String.format("%.2f", item.getQty() * item.getPrice());

            canvas.drawText(qtyPrice, margin + 5, y, paint);

            paint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(itemTotal, pageWidth - margin, y, paint);
            y += lineHeight + 2;
        }
        Double billAmount = bD.billProducts.stream().mapToDouble(c->c.getAmount()).sum();
        Double paidAmt = bD.CashAmt+bD.CardAmt+bD.UpiAmt;
        Double pendingonBill = billAmount-paidAmt;
        Double balance = bD.OutStandingAmt-pendingonBill;
        Double grandTotal = bD.OutStandingAmt;
        // Divider Line
        canvas.drawLine(margin, y, pageWidth - margin, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Bill Amount", margin, y, paint);

        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.format("%.2f", billAmount), pageWidth - margin, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Balance Amount", margin, y, paint);

        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.format("%.2f", balance), pageWidth - margin, y, paint);
        y += lineHeight;

        // --- FOOTER / TOTAL ---
        paint.setTextSize(10f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("Total Outstanding", margin, y, paint);

        paint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(String.format("%.2f", grandTotal), pageWidth - margin, y, paint);
        y += lineHeight;

        paint.setTextSize(8f);
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(CommonUtil.ReceiptFooter, pageWidth / 2f, y, paint);

        // 5. Finish Page and Save
        pdfDocument.finishPage(page);

        // Saves to App-specific external directory (No storage permissions required on Android 10+)
        File directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        File file = new File(directory, "Receipt_" + bD.BillNo + ".pdf");

        try {
            pdfDocument.writeTo(new FileOutputStream(file));
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        } finally {
            pdfDocument.close();
        }
        return file;
    }
}
