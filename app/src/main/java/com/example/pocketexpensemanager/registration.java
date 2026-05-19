package com.example.pocketexpensemanager;

import static android.util.Patterns.EMAIL_ADDRESS;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import android.text.TextUtils;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.*;

import java.util.Locale;

public class registration extends AppCompatActivity {
    private EditText mEmail;
    private EditText mPass;
    private Button btnReg;
    private TextView mSignIn;
    private ImageButton btnShowpass;
    private FirebaseAuth mAuth;
    private ProgressBar progress_reg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        mAuth = FirebaseAuth.getInstance();
        register();
    }

    private void register() {
        mEmail = findViewById(R.id.Email_reg);
        mPass = findViewById(R.id.Password_reg);
        btnReg = findViewById(R.id.btn_reg);
        mSignIn = findViewById(R.id.signIn_reg);
        btnShowpass = findViewById(R.id.btnTogglePassword);
        progress_reg = findViewById(R.id.progress_reg);

        mPass.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                tryRegister();
                return true;
            }
            return false;
        });

        btnReg.setOnClickListener(v -> tryRegister());

        mSignIn.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), LoginActivity.class))
        );

        btnShowpass.setOnClickListener(v -> togglePasswordVisibility());
    }

    private void tryRegister() {
        String email = mEmail.getText().toString().trim().toLowerCase(Locale.US);
        String pass  = mPass.getText().toString().trim();

        if (TextUtils.isEmpty(email) || !EMAIL_ADDRESS.matcher(email).matches()) {
            mEmail.setError("Enter a valid email");
            mEmail.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(pass) || pass.length() < 6) {
            mPass.setError("Password must be at least 6 characters");
            mPass.requestFocus();
            return;
        }

        setLoading(true);

        mAuth.createUserWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);

                    if (task.isSuccessful()) {
                        sendVerificationIfPossible();
                        mAuth.signOut();

                        Toast.makeText(registration.this, "Registration complete. Please verify your email, then log in.", Toast.LENGTH_LONG).show();

                        Intent i = new Intent(getApplicationContext(), LoginActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(i);
                        finish();
                    } else {
                        handleAuthError(task.getException());
                    }
                });
    }

    private void setLoading(boolean loading) {
        progress_reg.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnReg.setEnabled(!loading);
        mEmail.setEnabled(!loading);
        mPass.setEnabled(!loading);
    }

    private void handleAuthError(Exception e) {
        String msg = "Registration failed";
        if (e instanceof FirebaseAuthUserCollisionException) {
            msg = "Email already registered";
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            msg = "Invalid email format";
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            msg = "Weak password";
        } else if (e instanceof FirebaseNetworkException) {
            msg = "Network error. Please try again";
        } else if (e != null && e.getMessage() != null) {
            msg = "Registration failed: " + e.getMessage();
        }
        Toast.makeText(registration.this, msg, Toast.LENGTH_SHORT).show();
    }

    private void sendVerificationIfPossible() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            user.sendEmailVerification();
        }
    }

    private void togglePasswordVisibility() {
        int curType = mPass.getInputType();
        boolean visible = (curType & EditorInfo.TYPE_MASK_VARIATION) == android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;

        if (visible) {
            mPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            btnShowpass.setImageResource(R.drawable.eye);
        } else {
            mPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            btnShowpass.setImageResource(R.drawable.eye_off);
        }
        mPass.setSelection(mPass.getText().length());
    }
}
