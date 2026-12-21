package com.hameduddin.asmaulhusna;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/** Draws a name as a picture and opens the phone's share sheet (WhatsApp, status, etc.). */
public final class ShareImage {
    private ShareImage() {}

    private static final int W = 1080, H = 1350;

    public static void share(Activity a, int idx, Ui ui) {
        try {
            Bitmap bmp = render(idx, new Prefs(a).theme(), ui.arabicFace(), new Prefs(a).translitOn());
            File dir = new File(a.getCacheDir(), ShareProvider.DIR);
            if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("no cache dir");
            String fileName = "name_" + idx + ".png";
            File f = new File(dir, fileName);
            try (FileOutputStream out = new FileOutputStream(f)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            bmp.recycle();
            Uri uri = ShareProvider.uriFor(a, fileName);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, (new Prefs(a).translitOn() ? Names.translit(idx) : Names.arabic(idx)) + ": " + Names.meaning(idx))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri(Names.translit(idx), uri));
            a.startActivity(Intent.createChooser(send, L.t("Share") + " " + Names.title(idx)));
        } catch (Exception e) {
            Toast.makeText(a, L.t("Could not create the image."), Toast.LENGTH_SHORT).show();
        }
    }

    static Bitmap render(int idx, Theme t, Typeface arabicFace) { return render(idx, t, arabicFace, true); }

    static Bitmap render(int idx, Theme t, Typeface arabicFace, boolean translit) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(t.bg);

        Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
        frame.setStyle(Paint.Style.STROKE);
        frame.setStrokeWidth(6);
        frame.setColor(t.accent);
        c.drawRoundRect(new RectF(48, 48, W - 48, H - 48), 48, 48, frame);

        int width = W - 200;
        float y = 170;
        y = draw(c, L.t(Names.position(idx)), 40, t.accent, Typeface.DEFAULT_BOLD, width, y) + 70;
        y = draw(c, Names.arabic(idx), Names.arabic(idx).length() > 14 ? 120 : 170, t.primary,
                arabicFace != null ? arabicFace : Typeface.DEFAULT, width, y) + 60;
        if (!L.ar && translit) {
            y = draw(c, Names.translit(idx), 72, t.text, Typeface.DEFAULT_BOLD, width, y) + 24;
            draw(c, Names.meaning(idx), 52, t.sub, Typeface.DEFAULT, width, y);
        } else if (!L.ar) { // the meaning is the main line
            draw(c, Names.meaning(idx), 60, t.text, Typeface.DEFAULT_BOLD, width, y);
        }

        draw(c, L.t("Asma ul Husna"), 34, t.accent, Typeface.DEFAULT_BOLD, width, H - 160);
        return bmp;
    }

    /** Draws centred, wrapped text with its top at y. Returns the y below it. */
    private static float draw(Canvas c, String text, float size, int color, Typeface face, int width, float y) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(face);
        StaticLayout l = StaticLayout.Builder.obtain(text, 0, text.length(), p, width)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0, 1.1f)
                .build();
        c.save();
        c.translate((W - width) / 2f, y);
        l.draw(c);
        c.restore();
        return y + l.getHeight();
    }
}
