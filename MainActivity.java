package com.example.studently;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.studently.data.RepositoryProvider;
import com.example.studently.ui.DashboardFragment;
import com.example.studently.ui.LoginFragment;

public class MainActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_CODE = 101;
    private PermissionCallback permissionCallback;

    public interface PermissionCallback {
        void onGranted();
        void onDenied();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.example.studently.utils.ThemeHelper.applyTheme(this);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(0, 0, 0, 0); // Keep main view unpadded
            findViewById(R.id.container).setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize default view
        if (savedInstanceState == null) {
            if (RepositoryProvider.getRepository().getCurrentUser() != null) {
                navigateTo(new DashboardFragment(), false);
            } else {
                navigateTo(new LoginFragment(), false);
            }
        }
    }

    public void navigateTo(Fragment fragment, boolean addToBackstack) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        
        // Custom fade animations for premium feel
        transaction.setCustomAnimations(
            android.R.anim.fade_in,
            android.R.anim.fade_out,
            android.R.anim.slide_in_left,
            android.R.anim.slide_out_right
        );
        
        transaction.replace(R.id.container, fragment);
        if (addToBackstack) {
            transaction.addToBackStack(fragment.getClass().getSimpleName());
        }
        transaction.commit();
    }

    public void checkCameraPermission(PermissionCallback callback) {
        this.permissionCallback = callback;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            if (permissionCallback != null) {
                permissionCallback.onGranted();
            }
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (permissionCallback != null) {
                    permissionCallback.onGranted();
                }
            } else {
                Toast.makeText(this, "Camera permission is required to scan homework problems", Toast.LENGTH_SHORT).show();
                if (permissionCallback != null) {
                    permissionCallback.onDenied();
                }
            }
        }
    }
}