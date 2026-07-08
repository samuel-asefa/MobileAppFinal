package com.example.studently.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.ResponseAnswer;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class AnnotationFragment extends Fragment {

    private static final String ARG_Q_ID = "q_id";
    private static final String ARG_IMG_URL = "img_url";
    private static final String ARG_SUBJECT = "subject";

    private String questionId;
    private String imageUrl;
    private String subject;

    private DrawingCanvasView drawingCanvas;
    private SeekBar brushSlider;
    private EditText editExplanation;
    private View btnSubmit, btnCancel;
    private ImageButton btnUndo, btnClear;
    private ImageButton btnPrevPage, btnNextPage, btnAddPage;
    private TextView textPageIndicator;

    // Multi-page annotation support
    private final List<List<DrawingCanvasView.Stroke>> annotationPages = new ArrayList<>();
    private int currentPageIndex = 0;
    private Bitmap backgroundBitmap;

    private Repository repository;

    public static AnnotationFragment newInstance(String questionId, String imageUrl, String subject) {
        AnnotationFragment fragment = new AnnotationFragment();
        Bundle args = new Bundle();
        args.putString(ARG_Q_ID, questionId);
        args.putString(ARG_IMG_URL, imageUrl);
        args.putString(ARG_SUBJECT, subject);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            questionId = getArguments().getString(ARG_Q_ID);
            imageUrl = getArguments().getString(ARG_IMG_URL);
            subject = getArguments().getString(ARG_SUBJECT);
        }
        repository = RepositoryProvider.getRepository();
        // Initialize first page
        annotationPages.add(new ArrayList<>());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_annotation, container, false);
        initViews(view);
        loadBackgroundImage();
        return view;
    }

    private void initViews(View view) {
        drawingCanvas = view.findViewById(R.id.drawing_canvas);
        brushSlider = view.findViewById(R.id.brush_size_slider);
        editExplanation = view.findViewById(R.id.input_annotate_msg);
        btnSubmit = view.findViewById(R.id.btn_draw_submit);
        btnCancel = view.findViewById(R.id.btn_draw_cancel);
        btnUndo = view.findViewById(R.id.btn_draw_undo);
        btnClear = view.findViewById(R.id.btn_draw_clear);
        btnPrevPage = view.findViewById(R.id.btn_prev_page);
        btnNextPage = view.findViewById(R.id.btn_next_page);
        btnAddPage = view.findViewById(R.id.btn_add_page);
        textPageIndicator = view.findViewById(R.id.text_page_indicator);

        view.findViewById(R.id.btn_draw_back).setOnClickListener(v -> getParentFragmentManager().popBackStack());
        btnCancel.setOnClickListener(v -> getParentFragmentManager().popBackStack());
        btnUndo.setOnClickListener(v -> drawingCanvas.undo());
        btnClear.setOnClickListener(v -> drawingCanvas.clear());

        // Multi-page navigation
        btnPrevPage.setOnClickListener(v -> navigateToPage(currentPageIndex - 1));
        btnNextPage.setOnClickListener(v -> navigateToPage(currentPageIndex + 1));
        btnAddPage.setOnClickListener(v -> addNewPage());

        updatePageIndicator();

        // Tool Mode selection triggers
        ImageButton btnPen = view.findViewById(R.id.btn_tool_pen);
        ImageButton btnLine = view.findViewById(R.id.btn_tool_line);
        ImageButton btnArrow = view.findViewById(R.id.btn_tool_arrow);
        ImageButton btnRect = view.findViewById(R.id.btn_tool_rect);
        ImageButton btnCircle = view.findViewById(R.id.btn_tool_circle);

        btnPen.setOnClickListener(v -> selectToolMode(DrawingCanvasView.DrawMode.FREEHAND, btnPen, view));
        btnLine.setOnClickListener(v -> selectToolMode(DrawingCanvasView.DrawMode.LINE, btnLine, view));
        btnArrow.setOnClickListener(v -> selectToolMode(DrawingCanvasView.DrawMode.ARROW, btnArrow, view));
        btnRect.setOnClickListener(v -> selectToolMode(DrawingCanvasView.DrawMode.RECTANGLE, btnRect, view));
        btnCircle.setOnClickListener(v -> selectToolMode(DrawingCanvasView.DrawMode.CIRCLE, btnCircle, view));

        // Color triggers (original colors)
        view.findViewById(R.id.color_red).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#EF4444"));
            highlightColorSelection(view.findViewById(R.id.color_red), view);
        });
        view.findViewById(R.id.color_orange).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#F97316"));
            highlightColorSelection(view.findViewById(R.id.color_orange), view);
        });
        view.findViewById(R.id.color_yellow).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#F59E0B"));
            highlightColorSelection(view.findViewById(R.id.color_yellow), view);
        });
        view.findViewById(R.id.color_green).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#10B981"));
            highlightColorSelection(view.findViewById(R.id.color_green), view);
        });
        view.findViewById(R.id.color_teal).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#0EA5E9"));
            highlightColorSelection(view.findViewById(R.id.color_teal), view);
        });
        view.findViewById(R.id.color_blue).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#2563EB"));
            highlightColorSelection(view.findViewById(R.id.color_blue), view);
        });
        view.findViewById(R.id.color_purple).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#8B5CF6"));
            highlightColorSelection(view.findViewById(R.id.color_purple), view);
        });
        view.findViewById(R.id.color_pink).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#EC4899"));
            highlightColorSelection(view.findViewById(R.id.color_pink), view);
        });
        view.findViewById(R.id.color_white).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.WHITE);
            highlightColorSelection(view.findViewById(R.id.color_white), view);
        });
        // New color triggers
        view.findViewById(R.id.color_lime).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#84CC16"));
            highlightColorSelection(view.findViewById(R.id.color_lime), view);
        });
        view.findViewById(R.id.color_cyan).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#06B6D4"));
            highlightColorSelection(view.findViewById(R.id.color_cyan), view);
        });
        view.findViewById(R.id.color_indigo).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#4F46E5"));
            highlightColorSelection(view.findViewById(R.id.color_indigo), view);
        });
        view.findViewById(R.id.color_magenta).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#D946EF"));
            highlightColorSelection(view.findViewById(R.id.color_magenta), view);
        });
        view.findViewById(R.id.color_gray).setOnClickListener(v -> {
            drawingCanvas.setStrokeColor(Color.parseColor("#94A3B8"));
            highlightColorSelection(view.findViewById(R.id.color_gray), view);
        });
        view.findViewById(R.id.color_eraser).setOnClickListener(v -> {
            drawingCanvas.setEraser(true);
            highlightColorSelection(view.findViewById(R.id.color_eraser), view);
        });

        brushSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                // Brush range from 5f to 55f
                drawingCanvas.setStrokeWidth(progress + 5f);
            }
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnSubmit.setOnClickListener(v -> saveAndPublish());
    }

    // --- Multi-page logic ---

    private void saveCurrentPageStrokes() {
        List<DrawingCanvasView.Stroke> currentStrokes = drawingCanvas.getStrokes();
        if (currentPageIndex < annotationPages.size()) {
            annotationPages.set(currentPageIndex, new ArrayList<>(currentStrokes));
        }
    }

    private void loadPageStrokes(int pageIndex) {
        if (pageIndex >= 0 && pageIndex < annotationPages.size()) {
            drawingCanvas.setStrokes(annotationPages.get(pageIndex));
        }
    }

    private void navigateToPage(int targetIndex) {
        if (targetIndex < 0 || targetIndex >= annotationPages.size()) return;
        saveCurrentPageStrokes();
        currentPageIndex = targetIndex;
        loadPageStrokes(currentPageIndex);
        updatePageIndicator();
    }

    private void addNewPage() {
        saveCurrentPageStrokes();
        annotationPages.add(new ArrayList<>());
        currentPageIndex = annotationPages.size() - 1;
        drawingCanvas.setStrokes(new ArrayList<>());
        updatePageIndicator();
        Toast.makeText(getContext(), "Page " + annotationPages.size() + " added!", Toast.LENGTH_SHORT).show();
    }

    private void updatePageIndicator() {
        if (textPageIndicator != null) {
            textPageIndicator.setText("Page " + (currentPageIndex + 1) + " of " + annotationPages.size());
        }
        if (btnPrevPage != null) btnPrevPage.setAlpha(currentPageIndex > 0 ? 1.0f : 0.35f);
        if (btnNextPage != null) btnNextPage.setAlpha(currentPageIndex < annotationPages.size() - 1 ? 1.0f : 0.35f);
    }

    private void selectToolMode(DrawingCanvasView.DrawMode mode, ImageButton selectedBtn, View view) {
        drawingCanvas.setDrawMode(mode);

        int inactiveColor = Color.WHITE;
        int activeColor = getContext() != null ? com.google.android.material.color.MaterialColors.getColor(getContext(), androidx.appcompat.R.attr.colorPrimary, Color.CYAN) : Color.CYAN;

        ImageButton btnPen = view.findViewById(R.id.btn_tool_pen);
        ImageButton btnLine = view.findViewById(R.id.btn_tool_line);
        ImageButton btnArrow = view.findViewById(R.id.btn_tool_arrow);
        ImageButton btnRect = view.findViewById(R.id.btn_tool_rect);
        ImageButton btnCircle = view.findViewById(R.id.btn_tool_circle);

        if (btnPen != null) btnPen.setColorFilter(inactiveColor);
        if (btnLine != null) btnLine.setColorFilter(inactiveColor);
        if (btnArrow != null) btnArrow.setColorFilter(inactiveColor);
        if (btnRect != null) btnRect.setColorFilter(inactiveColor);
        if (btnCircle != null) btnCircle.setColorFilter(inactiveColor);

        if (selectedBtn != null) {
            selectedBtn.setColorFilter(activeColor);
        }
    }

    private void highlightColorSelection(View selectedColorView, View view) {
        int[] colorIds = {
            R.id.color_red, R.id.color_orange, R.id.color_yellow, R.id.color_lime,
            R.id.color_green, R.id.color_teal, R.id.color_cyan, R.id.color_blue,
            R.id.color_indigo, R.id.color_purple, R.id.color_magenta, R.id.color_pink,
            R.id.color_white, R.id.color_gray, R.id.color_eraser
        };

        float defaultScale = 1.0f;
        float selectedScale = 1.25f;

        for (int id : colorIds) {
            View v = view.findViewById(id);
            if (v != null) {
                v.setScaleX(defaultScale);
                v.setScaleY(defaultScale);
            }
        }

        if (selectedColorView != null) {
            selectedColorView.setScaleX(selectedScale);
            selectedColorView.setScaleY(selectedScale);
        }
    }

    private void loadBackgroundImage() {
        if (imageUrl == null || imageUrl.isEmpty()) {
            setupMockBackground();
            return;
        }

        if (imageUrl.startsWith("/")) {
            File file = new File(imageUrl);
            if (file.exists()) {
                Glide.with(this).asBitmap().load(file).into(new CustomTarget<Bitmap>() {
                    @Override
                    public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                        backgroundBitmap = resource;
                        drawingCanvas.setBackgroundImage(resource);
                    }
                    @Override
                    public void onLoadCleared(@Nullable Drawable placeholder) {}
                });
                return;
            }
        }

        if (imageUrl.startsWith("mock_")) {
            setupMockBackground();
        } else {
            Glide.with(this).asBitmap().load(imageUrl).into(new CustomTarget<Bitmap>() {
                @Override
                public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                    backgroundBitmap = resource;
                    drawingCanvas.setBackgroundImage(resource);
                }
                @Override
                public void onLoadCleared(@Nullable Drawable placeholder) {}
                @Override
                public void onLoadFailed(@Nullable Drawable errorDrawable) {
                    setupMockBackground();
                }
            });
        }
    }

    private void setupMockBackground() {
        Bitmap mockBg = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(mockBg);
        canvas.drawColor(Color.parseColor("#1E293B"));

        Paint p = new Paint();
        p.setColor(Color.WHITE);
        p.setTextSize(36f);
        p.setAntiAlias(true);
        canvas.drawText("STUDENTLY: " + subject + " Assignment", 80f, 250f, p);

        p.setColor(Color.GRAY);
        p.setTextSize(24f);
        canvas.drawText("Sketch diagram details or calculations on this canvas.", 80f, 320f, p);

        backgroundBitmap = mockBg;
        drawingCanvas.setBackgroundImage(mockBg);
    }

    private void saveAndPublish() {
        String msg = editExplanation.getText() != null ? editExplanation.getText().toString().trim() : "";
        if (msg.isEmpty()) {
            Toast.makeText(getContext(), "Please provide an explanation", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save strokes for current page before rendering
        saveCurrentPageStrokes();

        if (backgroundBitmap == null) {
            Toast.makeText(getContext(), "Canvas is not ready yet", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            StringBuilder pathsBuilder = new StringBuilder();

            for (int i = 0; i < annotationPages.size(); i++) {
                List<DrawingCanvasView.Stroke> pageStrokes = annotationPages.get(i);

                // Render this page into a bitmap
                Bitmap pageBitmap = backgroundBitmap.copy(Bitmap.Config.ARGB_8888, true);
                Canvas pageCanvas = new Canvas(pageBitmap);

                Paint savePaint = new Paint();
                savePaint.setAntiAlias(true);
                savePaint.setStyle(Paint.Style.STROKE);
                savePaint.setStrokeJoin(Paint.Join.ROUND);
                savePaint.setStrokeCap(Paint.Cap.ROUND);

                for (DrawingCanvasView.Stroke stroke : pageStrokes) {
                    savePaint.setColor(stroke.color);
                    savePaint.setStrokeWidth(stroke.strokeWidth);
                    pageCanvas.drawPath(stroke.path, savePaint);
                }

                File out = new File(requireContext().getCacheDir(), "annotated_p" + i + "_" + System.currentTimeMillis() + ".jpg");
                FileOutputStream fos = new FileOutputStream(out);
                pageBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                fos.flush();
                fos.close();

                if (i > 0) pathsBuilder.append(",");
                pathsBuilder.append(out.getAbsolutePath());
            }

            String combinedPaths = pathsBuilder.toString();
            btnSubmit.setEnabled(false);

            repository.addAnswer(questionId, msg, combinedPaths, new Repository.Callback<ResponseAnswer>() {
                @Override
                public void onSuccess(ResponseAnswer result) {
                    if (!isAdded()) return;
                    Toast.makeText(getContext(), "Solution published! (" + annotationPages.size() + " page(s))", Toast.LENGTH_SHORT).show();
                    getParentFragmentManager().popBackStack();
                }

                @Override
                public void onFailure(Exception e) {
                    if (!isAdded()) return;
                    btnSubmit.setEnabled(true);
                    Toast.makeText(getContext(), "Publishing failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (Exception e) {
            Toast.makeText(getContext(), "Error compiling canvas output", Toast.LENGTH_SHORT).show();
        }
    }
}
