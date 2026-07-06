package com.example.studently.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.studently.MainActivity;
import com.example.studently.R;
import com.example.studently.data.Repository;
import com.example.studently.data.RepositoryProvider;
import com.example.studently.model.Models.HomeworkQuestion;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ScanTabFragment extends Fragment {

    private View layoutCamera, layoutForm, layoutSubmitting;
    private PreviewView cameraPreview;
    private ImageView imgCapturedPreview;
    private AutoCompleteTextView subjectDropdown;
    private EditText editTitle, editDesc;
    private Button btnCancel, btnSubmit;

    private ExecutorService cameraExecutor;
    private ImageCapture imageCapture;
    private File capturedFile;
    private Repository repository;
    private ActivityResultLauncher<String> galleryLauncher;

    private static final String[] SUBJECTS = {
        "Physics", "Math", "Computer Science", "Chemistry", "Literature", "Biology", "History"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_scan_tab, container, false);
        repository = RepositoryProvider.getRepository();
        cameraExecutor = Executors.newSingleThreadExecutor();
        initViews(view);
        setupGalleryLauncher();
        checkPermissionsAndStartCamera();
        return view;
    }

    private void initViews(View view) {
        layoutCamera = view.findViewById(R.id.layout_camera);
        layoutForm = view.findViewById(R.id.layout_form);
        layoutSubmitting = view.findViewById(R.id.layout_scan_submitting);
        cameraPreview = view.findViewById(R.id.camera_preview);
        imgCapturedPreview = view.findViewById(R.id.img_captured_preview);
        subjectDropdown = view.findViewById(R.id.spinner_subject);
        editTitle = view.findViewById(R.id.input_scan_title);
        editDesc = view.findViewById(R.id.input_scan_desc);
        btnCancel = view.findViewById(R.id.btn_scan_cancel);
        btnSubmit = view.findViewById(R.id.btn_scan_submit);

        // Setup Material ExposedDropdownMenu adapter
        ArrayAdapter<String> subjectAdapter = new ArrayAdapter<>(
            requireContext(),
            R.layout.item_dropdown,
            SUBJECTS
        );
        subjectDropdown.setAdapter(subjectAdapter);
        subjectDropdown.setText(SUBJECTS[0], false); // pre-select "Physics"

        view.findViewById(R.id.btn_capture).setOnClickListener(v -> takePhoto());
        view.findViewById(R.id.btn_gallery).setOnClickListener(v -> galleryLauncher.launch("image/*"));
        btnCancel.setOnClickListener(v -> resetToCamera());
        btnSubmit.setOnClickListener(v -> submitQuestion());
    }

    private void setupGalleryLauncher() {
        galleryLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                try {
                    InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
                    Bitmap bitmap = BitmapFactory.decodeStream(inputStream);

                    capturedFile = new File(requireContext().getCacheDir(), "gallery_upload_" + System.currentTimeMillis() + ".jpg");
                    FileOutputStream out = new FileOutputStream(capturedFile);
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    out.close();

                    showFormWithImage(bitmap);
                } catch (Exception e) {
                    Toast.makeText(getContext(), "Failed to read gallery image", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void checkPermissionsAndStartCamera() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).checkCameraPermission(new MainActivity.PermissionCallback() {
                @Override
                public void onGranted() {
                    startCamera();
                }

                @Override
                public void onDenied() {
                    Toast.makeText(getContext(), "Camera denied. Please choose an image from gallery.", Toast.LENGTH_LONG).show();
                    galleryLauncher.launch("image/*");
                }
            });
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext());
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(getContext(), "Error setting up camera: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder().build();
        CameraSelector cameraSelector = new CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
            .build();

        imageCapture = new ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build();

        preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

        try {
            cameraProvider.unbindAll();
            cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Binding failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        capturedFile = new File(requireContext().getCacheDir(), "scan_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions outputOptions = new ImageCapture.OutputFileOptions.Builder(capturedFile).build();

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(requireContext()), new ImageCapture.OnImageSavedCallback() {
            @Override
            public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {
                Bitmap bitmap = BitmapFactory.decodeFile(capturedFile.getAbsolutePath());
                showFormWithImage(bitmap);
            }

            @Override
            public void onError(@NonNull ImageCaptureException exception) {
                Toast.makeText(getContext(), "Capture failed: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFormWithImage(Bitmap bitmap) {
        layoutCamera.setVisibility(View.GONE);
        layoutForm.setVisibility(View.VISIBLE);
        imgCapturedPreview.setImageBitmap(bitmap);
    }

    private void resetToCamera() {
        layoutForm.setVisibility(View.GONE);
        layoutCamera.setVisibility(View.VISIBLE);
        editTitle.setText("");
        editDesc.setText("");
        subjectDropdown.setText(SUBJECTS[0], false);
        if (capturedFile != null && capturedFile.exists()) {
            capturedFile.delete();
        }
    }

    private void submitQuestion() {
        String title = editTitle.getText() != null ? editTitle.getText().toString().trim() : "";
        String desc = editDesc.getText() != null ? editDesc.getText().toString().trim() : "";
        String subject = subjectDropdown.getText() != null && !subjectDropdown.getText().toString().trim().isEmpty()
            ? subjectDropdown.getText().toString().trim()
            : "Physics";

        if (title.isEmpty() || desc.isEmpty() || capturedFile == null) {
            Toast.makeText(getContext(), "Please fill in all details", Toast.LENGTH_SHORT).show();
            return;
        }

        layoutSubmitting.setVisibility(View.VISIBLE);

        repository.addQuestion(title, desc, subject, capturedFile.getAbsolutePath(), new Repository.Callback<HomeworkQuestion>() {
            @Override
            public void onSuccess(HomeworkQuestion result) {
                if (!isAdded()) return;
                layoutSubmitting.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Question posted successfully!", Toast.LENGTH_SHORT).show();

                if (getParentFragment() instanceof DashboardFragment) {
                    ((DashboardFragment) getParentFragment()).selectTab(R.id.nav_help);
                }
            }

            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                layoutSubmitting.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Post failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        cameraExecutor.shutdown();
    }
}
