package com.scholiq.activity.staff.salary;


import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Environment;

import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;

public class PdfUtils {

    public static void generatePdfFromRecyclerView(RecyclerView recyclerView, Context context) {
        try {
            File pdfFile = new File(Environment.getExternalStorageDirectory(), "salary_list.pdf");
/*            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, new FileOutputStream(pdfFile));
            document.open();

            Bitmap bitmap = getBitmapFromView(recyclerView);
            // Convert bitmap to PDF logic using iText or any PDF library
            // ...

            document.close();*/
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Bitmap getBitmapFromView(RecyclerView view) {
        Bitmap bitmap = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        view.draw(canvas);
        return bitmap;
    }

    public static void saveBitmapAsImage(Bitmap bitmap, File file) {
        try {
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            out.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
