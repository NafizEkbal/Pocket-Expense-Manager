package com.example.pocketexpensemanager;

import static android.util.Patterns.EMAIL_ADDRESS;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;

public class forgetPass extends AppCompatActivity {

    private EditText mEmail;
    private Button btn_rst, btn_bck;
    private ProgressBar rst_progress;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forget_pass);

        mEmail = findViewById(R.id.rst_email);
        btn_rst = findViewById(R.id.btn_rst);
        btn_bck = findViewById(R.id.btn_bck);
        rst_progress = findViewById(R.id.rst_progress);

        mAuth = FirebaseAuth.getInstance();

        btn_rst.setOnClickListener(v -> {
            String email = mEmail.getText().toString().trim();
            if (TextUtils.isEmpty(email) || !EMAIL_ADDRESS.matcher(email).matches()) {
                mEmail.setError("Enter a valid email");
                mEmail.requestFocus();
                return;
            }
            sendReset(email);
        });

        btn_bck.setOnClickListener(v -> finish());
    }

    private void setLoading(boolean loading) {
        rst_progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btn_rst.setEnabled(!loading);
        btn_bck.setEnabled(!loading);
        mEmail.setEnabled(!loading);
    }

    private void sendReset(String email) {
        setLoading(true);
        mAuth.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    setLoading(false);
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Password reset link sent. Check your inbox/spam.", Toast.LENGTH_LONG).show();
                        Intent i = new Intent(getApplicationContext(), LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    } else {
                        Exception e = task.getException();
                        String msg = "Failed to send reset email";
                        if (e instanceof FirebaseAuthInvalidUserException) {
                            msg = "No account found with this email.";
                        } else if (e instanceof FirebaseNetworkException) {
                            msg = "Network error. Please try again.";
                        } else if (e != null && e.getMessage() != null) {
                            msg = e.getMessage();
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
