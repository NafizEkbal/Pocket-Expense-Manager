package com.example.pocketexpensemanager;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashScreen extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final long SPLASH_DELAY_MS = 1200;

    private final Runnable navigate = new Runnable() {
        @Override public void run() {
            FirebaseAuth auth = FirebaseAuth.getInstance();
            FirebaseUser user = auth.getCurrentUser();

            if (user == null) {
                startActivity(new Intent(SplashScreen.this, LoginActivity.class));
                finish();
                return;
            }

            user.reload().addOnCompleteListener(task -> {
                if(task.isSuccessful()){
                    FirebaseUser updatedUser = auth.getCurrentUser();
                    if (updatedUser.isEmailVerified()) {
                        startActivity(new Intent(SplashScreen.this, Home.class));
                    } else {
                        auth.signOut();
                        startActivity(new Intent(SplashScreen.this, LoginActivity.class));
                    }
                }
                else{
                    auth.signOut();
                    startActivity(new Intent(SplashScreen.this, LoginActivity.class));
                }
                finish();
            });
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash_screen);
        handler.postDelayed(navigate, SPLASH_DELAY_MS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(navigate);
        super.onDestroy();
    }
}
