package com.example.flappy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;

public class AvatarBird {
    private Bitmap avatarBitmap;
    public int x, y;
    public int velocity = 0;
    public int gravity = 3;
    private int size = 120; // Kích thước con chim

    public AvatarBird(Context context, int screenWidth, int screenHeight) {
        // Vị trí xuất phát
        this.x = 150;
        this.y = screenHeight / 2 - size / 2;

        // 1. Load ảnh mèo gốc
        Bitmap originalBitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.avatar);
        if (originalBitmap == null) {
            // Nếu không load được ảnh, tạo một cái hình tròn tạm thời để tránh crash
            avatarBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(avatarBitmap);
            Paint p = new Paint(); p.setColor(android.graphics.Color.RED);
            c.drawCircle(size/2, size/2, size/2, p);
            return;
        }

        // 2. Chỉnh kích thước
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, size, size, false);

        // 3. Gọi hàm bo tròn hoàn hảo (bán kính = size/2)
        this.avatarBitmap = getCircularBitmap(resizedBitmap);
    }

    public void draw(Canvas canvas) {
        if (avatarBitmap != null) {
            canvas.drawBitmap(avatarBitmap, x, y, null);
        }
    }

    public void update() {
        velocity += gravity;
        y += velocity;
    }

    public void jump() {
        velocity = -35;
    }

    // === HÀM CẮT ẢNH TRÒN HOÀN HẢO ===
    private Bitmap getCircularBitmap(Bitmap bitmap) {
        Bitmap output = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        final Paint paint = new Paint();
        final Rect rect = new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight());
        final RectF rectF = new RectF(rect);

        paint.setAntiAlias(true); // Làm mượt cạnh
        canvas.drawARGB(0, 0, 0, 0);

        // Vẽ một hình tròn làm "khuôn cắt"
        canvas.drawCircle(bitmap.getWidth() / 2, bitmap.getHeight() / 2, bitmap.getWidth() / 2, paint);

        // Áp dụng chế độ cắt
        paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        canvas.drawBitmap(bitmap, rect, rect, paint);

        // Thêm một cái viền trắng mỏng cho đẹp
        Paint borderPaint = new Paint();
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(android.graphics.Color.WHITE);
        borderPaint.setStrokeWidth(6);
        borderPaint.setAntiAlias(true);
        canvas.drawCircle(bitmap.getWidth() / 2, bitmap.getHeight() / 2, bitmap.getWidth() / 2 - 3, borderPaint);

        return output;
    }
}