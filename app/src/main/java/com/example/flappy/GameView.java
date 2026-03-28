package com.example.flappy;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private Thread gameThread;
    private SurfaceHolder holder;
    private boolean isPlaying = false;
    private boolean isGameOver = false;
    private boolean gameStarted = false;

    private int screenWidth, screenHeight;
    private Bitmap backgroundBitmap;

    // === ĐÃ THÊM 2 BIẾN LOAD ẢNH ỐNG NƯỚC MỚI ===
    private Bitmap pipeTopBitmap, pipeBottomBitmap;

    private AvatarBird avatarBird;

    private List<Pipe> pipes;
    private int pipeSpeed = 12; // Tốc độ ống
    private int pipeGap = 430; // Khoảng cách khe hở (dễ vừa phải)
    private long lastPipeTime = 0;
    private Random random;

    private int score = 0;
    private Paint scorePaint;
    private Paint textPaint;

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public GameView(Context context) {
        super(context);
        init(context);
    }

    private void init(Context context) {
        holder = getHolder();
        holder.addCallback(this);

        // 1. Load hình nền và ỐNG NƯỚC XỊN
        backgroundBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.background_city);

        // Load ảnh ống top và bottom bạn vừa thêm vào drawable
        pipeTopBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.pipe_top);
        pipeBottomBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.pipe_bottom);

        if (pipeTopBitmap == null || pipeBottomBitmap == null) {
            // Nếu chưa thêm ảnh, tạo bitmap màu để không bị crash
            pipeTopBitmap = Bitmap.createBitmap(160, 1000, Bitmap.Config.ARGB_8888);
            new Canvas(pipeTopBitmap).drawColor(Color.GREEN);
            pipeBottomBitmap = pipeTopBitmap.copy(Bitmap.Config.ARGB_8888, false);
        }

        pipes = new ArrayList<>();
        random = new Random();

        scorePaint = new Paint();
        scorePaint.setColor(Color.WHITE);
        scorePaint.setTextSize(160);
        scorePaint.setTextAlign(Paint.Align.CENTER);
        scorePaint.setFakeBoldText(true);
        scorePaint.setShadowLayer(15f, 5f, 5f, Color.BLACK); // Bóng đậm cho số đẹp

        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(110);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setFakeBoldText(true);
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        if (canvas != null) {
            // === A. Vẽ hình nền FULL MÀN HÌNH (Đã sửa để không bị khoảng đen) ===
            // Dùng full Rect màn hình cho cả src và dst để kéo giãn nó full
            canvas.drawBitmap(backgroundBitmap, null, new Rect(0, 0, screenWidth, screenHeight), null);

            // === B. Vẽ các ống nước XỊN dùng ảnh pipe_top, pipe_bottom ===
            for (Pipe pipe : pipes) {
                // 1. Vẽ Ống Trên (vẽ ảnh pipeTopBitmap vào cái Rect Top)
                // Ảnh pipe_top gốc rất cao, nó sẽ tự co giãn/cắt vừa cái Rect
                canvas.drawBitmap(pipeTopBitmap, null, pipe.getTopRect(), null);

                // 2. Vẽ Ống Dưới (vẽ ảnh pipeBottomBitmap vào cái Rect Bottom)
                canvas.drawBitmap(pipeBottomBitmap, null, pipe.getBottomRect(), null);
            }

            // C. Vẽ nhân vật MÈO ĐÃ BO TRÒN
            if (avatarBird != null) {
                avatarBird.draw(canvas);
            }

            // D. Vẽ điểm
            canvas.drawText(String.valueOf(score), screenWidth / 2f, 220, scorePaint);

            // E. Vẽ chữ trạng thái
            if (!gameStarted) {
                canvas.drawText("Tap to Start", screenWidth / 2f, screenHeight / 2f, textPaint);
            } else if (isGameOver) {
                canvas.drawText("Game Over!", screenWidth / 2f, screenHeight / 2f, textPaint);
            }
        }
    }

    private void update() {
        if (!gameStarted || isGameOver) return;

        avatarBird.update();

        // Kiểm tra rơi xuống đất hoặc bay lên trời
        if (avatarBird.y + 110 > screenHeight || avatarBird.y < 0) {
            gameOver();
        }

        // Khoảng cách chiều ngang giữa các ống (Tính bằng pixel)
        // Bạn có thể tăng số 600 này lên (ví dụ 800) nếu thấy vẫn còn sát nhau
        if (pipes.isEmpty()) {
            generateNewPipe();
        } else {
            // Lấy cái ống cuối cùng vừa xuất hiện
            Pipe lastPipe = pipes.get(pipes.size() - 1);

            // Khoảng trống THỰC TẾ rỗng ruột giữa 2 ống (tính bằng pixel)
            // Bạn có thể tăng số 500 này lên 600 hoặc 700 nếu muốn khoảng cách xa hơn nữa
            int clearSpace = 500;

            // Công thức mới: Màn hình trừ đi (Mép phải của ống)
            if (screenWidth - (lastPipe.getX() + lastPipe.getWidth()) >= clearSpace) {
                generateNewPipe();
            }
        }

        List<Pipe> pipesToRemove = new ArrayList<>();
        int pipeWidth = pipeTopBitmap.getWidth();
        for (Pipe pipe : pipes) {
            pipe.update();

            // Va chạm ống (Dùng Rect nhỏ hơn con chim một chút để đỡ bị chạm oan)
            Rect birdRect = new Rect(avatarBird.x + 20, avatarBird.y + 20, avatarBird.x + 100, avatarBird.y + 100);
            if (Rect.intersects(birdRect, pipe.getTopRect()) || Rect.intersects(birdRect, pipe.getBottomRect())) {
                gameOver();
            }

            // Tính điểm
            if (!pipe.isPassed() && avatarBird.x > pipe.getX() + pipe.getWidth()) {
                score++;
                pipe.setPassed(true);
            }

            // Xóa ống cũ
            if (pipe.getX() + pipe.getWidth() < 0) {
                pipesToRemove.add(pipe);
            }
        }
        pipes.removeAll(pipesToRemove);
    }

    private void generateNewPipe() {
        int pWidth = pipeTopBitmap.getWidth(); // Dùng bề ngang thật của ảnh
        int minHeight = 200;
        int maxRandom = screenHeight - pipeGap - minHeight * 2;
        if (maxRandom <= 0) maxRandom = 10;

        int bottomPipeStartY = random.nextInt(maxRandom) + minHeight + pipeGap;
        int topPipeHeight = bottomPipeStartY - pipeGap;

        Pipe pipe = new Pipe(screenWidth, topPipeHeight, bottomPipeStartY, pWidth, screenHeight);
        pipes.add(pipe);
    }

    private void gameOver() {
        isGameOver = true;
    }

    private void restartGame() {
        score = 0;
        isGameOver = false;
        gameStarted = false;
        pipes.clear();
        avatarBird = new AvatarBird(getContext(), screenWidth, screenHeight);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (!gameStarted) {
                gameStarted = true;
                avatarBird.jump();
            } else if (isGameOver) {
                restartGame();
            } else {
                avatarBird.jump();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void run() {
        final int targetFPS = 60;
        final long timePerFrame = 1000000000 / targetFPS;
        long lastFrameTime = System.nanoTime();

        while (isPlaying) {
            long currentTime = System.nanoTime();
            long elapsedTime = currentTime - lastFrameTime;

            if (elapsedTime >= timePerFrame) {
                update();
                Canvas canvas = holder.lockCanvas();
                if (canvas != null) {
                    draw(canvas);
                    holder.unlockCanvasAndPost(canvas);
                }
                lastFrameTime = currentTime;
            } else {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @Override
    public void surfaceCreated(@NonNull SurfaceHolder holder) {
        screenWidth = getWidth();
        screenHeight = getHeight();
        avatarBird = new AvatarBird(getContext(), screenWidth, screenHeight);
        isPlaying = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    @Override
    public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int width, int height) {}

    @Override
    public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
        isPlaying = false;
        try {
            gameThread.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }

    private class Pipe {
        private int x;
        private int topPipeHeight;
        private int bottomPipeStartY;
        private int width;
        private int screenH;
        private boolean passed = false;

        public Pipe(int x, int topPipeHeight, int bottomPipeStartY, int width, int screenH) {
            this.x = x;
            this.topPipeHeight = topPipeHeight;
            this.bottomPipeStartY = bottomPipeStartY;
            this.width = width;
            this.screenH = screenH;
        }

        public void update() {
            x -= pipeSpeed;
        }

        public Rect getTopRect() {
            return new Rect(x, 0, x + width, topPipeHeight);
        }

        public Rect getBottomRect() {
            return new Rect(x, bottomPipeStartY, x + width, screenH);
        }

        public int getX() { return x; }
        public int getWidth() { return width; }
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
    }
}