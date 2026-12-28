package com.aura.galeria.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.PointF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

public class ZoomableImageView extends AppCompatImageView {

    private final Matrix matrix = new Matrix();
    private final float[] values = new float[9];

    private float minScale = 1f;
    private float maxScale = 5f;
    private float currentScale = 1f;

    private float origWidth = 0f;
    private float origHeight = 0f;
    private int viewWidth = 0;
    private int viewHeight = 0;

    private final PointF last = new PointF();
    private boolean dragging = false;

    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;
    private OnClickListener singleTapListener;

    public ZoomableImageView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ZoomableImageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ZoomableImageView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        setClickable(true);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(@NonNull ScaleGestureDetector detector) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            }

            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                float prevScale = currentScale;
                currentScale *= factor;
                if (currentScale > maxScale) {
                    currentScale = maxScale;
                    factor = maxScale / prevScale;
                } else if (currentScale < minScale) {
                    currentScale = minScale;
                    factor = minScale / prevScale;
                }
                matrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                fixTranslation();
                setImageMatrix(matrix);
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(@NonNull MotionEvent e) {
                if (singleTapListener != null) {
                    singleTapListener.onClick(ZoomableImageView.this);
                }
                return true;
            }

            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (currentScale > 1.05f) {
                    fitToView();
                } else {
                    float target = 2.5f;
                    float factor = target / currentScale;
                    currentScale = target;
                    matrix.postScale(factor, factor, e.getX(), e.getY());
                    fixTranslation();
                    setImageMatrix(matrix);
                }
                return true;
            }
        });
    }

    public void setOnSingleTapListener(OnClickListener listener) {
        this.singleTapListener = listener;
    }

    @Override
    public void setImageBitmap(Bitmap bm) {
        super.setImageBitmap(bm);
        fitToView();
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        fitToView();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewWidth = w;
        viewHeight = h;
        fitToView();
    }

    public void resetZoom() {
        fitToView();
    }

    private void fitToView() {
        Drawable d = getDrawable();
        if (d == null || viewWidth == 0 || viewHeight == 0) return;

        int bmWidth = d.getIntrinsicWidth();
        int bmHeight = d.getIntrinsicHeight();
        if (bmWidth <= 0 || bmHeight <= 0) return;

        float scaleX = (float) viewWidth / bmWidth;
        float scaleY = (float) viewHeight / bmHeight;
        float scale = Math.min(scaleX, scaleY);

        matrix.reset();
        matrix.setScale(scale, scale);

        origWidth = scale * bmWidth;
        origHeight = scale * bmHeight;

        float redundantX = (viewWidth - origWidth) / 2f;
        float redundantY = (viewHeight - origHeight) / 2f;
        matrix.postTranslate(redundantX, redundantY);

        currentScale = 1f;
        setImageMatrix(matrix);
    }

    private void fixTranslation() {
        matrix.getValues(values);
        float transX = values[Matrix.MTRANS_X];
        float transY = values[Matrix.MTRANS_Y];
        float contentW = origWidth * currentScale;
        float contentH = origHeight * currentScale;

        float fixX = getFixTrans(transX, viewWidth, contentW);
        float fixY = getFixTrans(transY, viewHeight, contentH);
        if (fixX != 0 || fixY != 0) {
            matrix.postTranslate(fixX, fixY);
        }
    }

    private float getFixTrans(float trans, float viewSize, float contentSize) {
        float minTrans;
        float maxTrans;
        if (contentSize <= viewSize) {
            float center = (viewSize - contentSize) / 2f;
            return center - trans;
        } else {
            minTrans = viewSize - contentSize;
            maxTrans = 0f;
            if (trans < minTrans) return minTrans - trans;
            if (trans > maxTrans) return maxTrans - trans;
            return 0f;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);

        PointF curr = new PointF(event.getX(), event.getY());
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                last.set(curr);
                dragging = true;
                if (getParent() != null) {
                    getParent().requestDisallowInterceptTouchEvent(currentScale > 1.02f);
                }
                break;

            case MotionEvent.ACTION_MOVE:
                if (dragging && currentScale > 1.02f && !scaleDetector.isInProgress()) {
                    float dx = curr.x - last.x;
                    float dy = curr.y - last.y;
                    matrix.getValues(values);
                    float transX = values[Matrix.MTRANS_X];
                    float contentW = origWidth * currentScale;

                    boolean atLeftEdge = transX >= -1f && dx > 0;
                    boolean atRightEdge = (transX + contentW) <= viewWidth + 1f && dx < 0;
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(!(atLeftEdge || atRightEdge));
                    }

                    matrix.postTranslate(dx, dy);
                    fixTranslation();
                    setImageMatrix(matrix);
                    last.set(curr);
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                if (getParent() != null && currentScale <= 1.02f) {
                    getParent().requestDisallowInterceptTouchEvent(false);
                }
                break;
        }
        return true;
    }
}
