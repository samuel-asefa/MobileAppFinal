package com.example.studently.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class DrawingCanvasView extends View {

    public static class Stroke {
        public Path path;
        public int color;
        public float strokeWidth;

        public Stroke(Path path, int color, float strokeWidth) {
            this.path = path;
            this.color = color;
            this.strokeWidth = strokeWidth;
        }
    }

    public List<Stroke> getStrokes() {
        return new ArrayList<>(strokes);
    }

    public void setStrokes(List<Stroke> newStrokes) {
        this.strokes.clear();
        if (newStrokes != null) {
            this.strokes.addAll(newStrokes);
        }
        this.undoneStrokes.clear();
        invalidate();
    }

    public enum DrawMode {
        FREEHAND,
        LINE,
        ARROW,
        RECTANGLE,
        CIRCLE
    }

    private DrawMode currentMode = DrawMode.FREEHAND;
    private float startX, startY;

    private Bitmap bgBitmap;
    private final List<Stroke> strokes = new ArrayList<>();
    private final List<Stroke> undoneStrokes = new ArrayList<>();

    private Path currentPath;
    private int currentColor = Color.RED;
    private float currentStrokeWidth = 10f;
    private boolean isEraser = false;

    private final Paint drawPaint = new Paint();
    private final Matrix drawMatrix = new Matrix();
    private final Matrix inverseMatrix = new Matrix();

    public DrawingCanvasView(Context context) {
        super(context);
        init();
    }

    public DrawingCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public DrawingCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        drawPaint.setAntiAlias(true);
        drawPaint.setStyle(Paint.Style.STROKE);
        drawPaint.setStrokeJoin(Paint.Join.ROUND);
        drawPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setBackgroundImage(Bitmap bitmap) {
        this.bgBitmap = bitmap;
        strokes.clear();
        undoneStrokes.clear();
        requestLayout();
        invalidate();
    }

    public void setStrokeColor(int color) {
        isEraser = false;
        this.currentColor = color;
    }

    public void setStrokeWidth(float width) {
        this.currentStrokeWidth = width;
    }

    public void setEraser(boolean eraser) {
        this.isEraser = eraser;
    }

    public void undo() {
        if (!strokes.isEmpty()) {
            Stroke removed = strokes.remove(strokes.size() - 1);
            undoneStrokes.add(removed);
            invalidate();
        }
    }

    public void redo() {
        if (!undoneStrokes.isEmpty()) {
            Stroke restored = undoneStrokes.remove(undoneStrokes.size() - 1);
            strokes.add(restored);
            invalidate();
        }
    }

    public void clear() {
        strokes.clear();
        undoneStrokes.clear();
        invalidate();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        configureScaleMatrix();
    }

    private void configureScaleMatrix() {
        if (bgBitmap == null || getWidth() == 0 || getHeight() == 0) return;

        float viewWidth = getWidth();
        float viewHeight = getHeight();
        float imgWidth = bgBitmap.getWidth();
        float imgHeight = bgBitmap.getHeight();

        RectF srcRect = new RectF(0, 0, imgWidth, imgHeight);
        RectF dstRect = new RectF(0, 0, viewWidth, viewHeight);

        drawMatrix.setRectToRect(srcRect, dstRect, Matrix.ScaleToFit.CENTER);
        drawMatrix.invert(inverseMatrix);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        if (bgBitmap != null) {
            // Draw scaled background image
            canvas.drawBitmap(bgBitmap, drawMatrix, null);
        }

        // Draw completed strokes
        for (Stroke stroke : strokes) {
            drawPaint.setColor(stroke.color);
            drawPaint.setStrokeWidth(stroke.strokeWidth);
            
            // Temporary matrix translation to draw the path in screen coordinates
            int saveCount = canvas.save();
            canvas.concat(drawMatrix);
            canvas.drawPath(stroke.path, drawPaint);
            canvas.restoreToCount(saveCount);
        }

        // Draw current path in progress
        if (currentPath != null) {
            drawPaint.setColor(isEraser ? Color.TRANSPARENT : currentColor);
            // Eraser indicator/drawing style
            if (isEraser) {
                drawPaint.setColor(Color.WHITE); // Represent eraser on screen dynamically
            }
            drawPaint.setStrokeWidth(currentStrokeWidth);

            int saveCount = canvas.save();
            canvas.concat(drawMatrix);
            canvas.drawPath(currentPath, drawPaint);
            canvas.restoreToCount(saveCount);
        }
    }

    public void setDrawMode(DrawMode mode) {
        this.currentMode = mode;
        if (mode == DrawMode.FREEHAND) {
            isEraser = false;
        }
    }

    public DrawMode getDrawMode() {
        return currentMode;
    }

    private void updateShapePath(Path path, float x1, float y1, float x2, float y2) {
        switch (currentMode) {
            case LINE:
                path.moveTo(x1, y1);
                path.lineTo(x2, y2);
                break;
            case ARROW:
                path.moveTo(x1, y1);
                path.lineTo(x2, y2);
                
                // Draw arrowhead at (x2, y2)
                float dx = x2 - x1;
                float dy = y2 - y1;
                float angle = (float) Math.atan2(dy, dx);
                float arrowLength = 30f;
                float arrowAngle = (float) Math.toRadians(30);
                
                float ax1 = x2 - arrowLength * (float) Math.cos(angle - arrowAngle);
                float ay1 = y2 - arrowLength * (float) Math.sin(angle - arrowAngle);
                float ax2 = x2 - arrowLength * (float) Math.cos(angle + arrowAngle);
                float ay2 = y2 - arrowLength * (float) Math.sin(angle + arrowAngle);
                
                path.moveTo(x2, y2);
                path.lineTo(ax1, ay1);
                path.moveTo(x2, y2);
                path.lineTo(ax2, ay2);
                break;
            case RECTANGLE:
                float left = Math.min(x1, x2);
                float right = Math.max(x1, x2);
                float top = Math.min(y1, y2);
                float bottom = Math.max(y1, y2);
                path.addRect(left, top, right, bottom, Path.Direction.CW);
                break;
            case CIRCLE:
                float r = (float) Math.hypot(x2 - x1, y2 - y1);
                path.addCircle(x1, y1, r, Path.Direction.CW);
                break;
            default:
                break;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bgBitmap == null) return false;

        // Transform touch events to image coordinates
        float[] points = new float[]{event.getX(), event.getY()};
        inverseMatrix.mapPoints(points);
        float imgX = points[0];
        float imgY = points[1];

        // Bounds check inside the background bitmap boundary
        if (imgX < 0 || imgX > bgBitmap.getWidth() || imgY < 0 || imgY > bgBitmap.getHeight()) {
            // Let user drag out of bounds but start inside
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                return false;
            }
        }

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                startX = imgX;
                startY = imgY;
                currentPath = new Path();
                if (currentMode == DrawMode.FREEHAND) {
                    currentPath.moveTo(imgX, imgY);
                }
                undoneStrokes.clear();
                break;
            case MotionEvent.ACTION_MOVE:
                if (currentPath != null) {
                    if (currentMode == DrawMode.FREEHAND) {
                        currentPath.lineTo(imgX, imgY);
                    } else {
                        currentPath.reset();
                        updateShapePath(currentPath, startX, startY, imgX, imgY);
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
                if (currentPath != null) {
                    if (currentMode == DrawMode.FREEHAND) {
                        currentPath.lineTo(imgX, imgY);
                    } else {
                        currentPath.reset();
                        updateShapePath(currentPath, startX, startY, imgX, imgY);
                    }
                    int strokeColor = isEraser ? Color.WHITE : currentColor; // Simple erase with white
                    strokes.add(new Stroke(currentPath, strokeColor, currentStrokeWidth));
                    currentPath = null;
                }
                break;
            default:
                return false;
        }

        invalidate();
        return true;
    }

    /**
     * Renders the background bitmap combined with all path strokes at full resolution.
     */
    public Bitmap getAnnotatedBitmap() {
        if (bgBitmap == null) return null;

        // Create a mutable copy of the original background image
        Bitmap resultBitmap = bgBitmap.copy(Bitmap.Config.ARGB_8888, true);
        Canvas canvas = new Canvas(resultBitmap);

        Paint savePaint = new Paint();
        savePaint.setAntiAlias(true);
        savePaint.setStyle(Paint.Style.STROKE);
        savePaint.setStrokeJoin(Paint.Join.ROUND);
        savePaint.setStrokeCap(Paint.Cap.ROUND);

        for (Stroke stroke : strokes) {
            savePaint.setColor(stroke.color);
            savePaint.setStrokeWidth(stroke.strokeWidth);
            canvas.drawPath(stroke.path, savePaint);
        }

        return resultBitmap;
    }
}
