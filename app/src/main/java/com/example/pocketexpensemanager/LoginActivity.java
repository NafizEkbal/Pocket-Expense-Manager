package com.example.pocketexpensemanager;

import static android.util.Patterns.EMAIL_ADDRESS;

import androidx.appcompat.app.AppCompatActivity;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import android.view.View;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.*;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {

    private EditText mEmail, mPass;
    private Button btnLogin;
    private TextView mforgetPass, msignup;
    private ImageButton btnShowpass;
    private ProgressBar progress_login;

    private FirebaseAuth mAuth;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        login();

        FirebaseUser existing = mAuth.getCurrentUser();
        if (existing != null) {
            if (existing.isEmailVerified()) {
                goHomeAndFinish();
            } else {
                mAuth.signOut();
            }
        }
    }

    private void login() {
        mEmail       = findViewById(R.id.Email_login);
        mPass        = findViewById(R.id.Password_login);
        btnLogin     = findViewById(R.id.btn_login);
        mforgetPass  = findViewById(R.id.forget_Password);
        msignup      = findViewById(R.id.signup_reg);
        btnShowpass  = findViewById(R.id.btnTogglePassword);
        progress_login = findViewById(R.id.progress_login);

        mPass.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                tryLogin();
                return true;
            }
            return false;
        });

        btnLogin.setOnClickListener(v -> tryLogin());



        mforgetPass.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), forgetPass.class))
        );

        msignup.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), registration.class))
        );

        btnShowpass.setOnClickListener(v -> togglePasswordVisibility());
    }

    private void tryLogin() {
        String email = mEmail.getText().toString().trim().toLowerCase(Locale.US);
        String pass  = mPass.getText().toString().trim();

        if (email.isEmpty() || !EMAIL_ADDRESS.matcher(email).matches()) {
            mEmail.setError("Enter a valid email");
            mEmail.requestFocus();
            return;
        }
        if (pass.isEmpty()) {
            mPass.setError("Password is required");
            mPass.requestFocus();
            return;
        }

        setLoading(true);

        mAuth.signInWithEmailAndPassword(email, pass)
                .addOnCompleteListener(this, task -> {
                    setLoading(false);

                    if (!task.isSuccessful()) {
                        handleAuthError(task.getException());
                        return;
                    }

                    FirebaseUser user = mAuth.getCurrentUser();
                    if (user == null) {
                        Toast.makeText(this, "Login failed. Try again.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!user.isEmailVerified()) {
                        Toast.makeText(this, "Please verify your email before logging in.", Toast.LENGTH_LONG).show();
                        mAuth.signOut();
                        return;
                    }

                    Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show();
                    goHomeAndFinish();
                });
    }

    private void goHomeAndFinish() {
        Intent i = new Intent(getApplicationContext(), Home.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private void setLoading(boolean loading) {
        progress_login.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        mEmail.setEnabled(!loading);
        mPass.setEnabled(!loading);
    }

    private void handleAuthError(Exception e) {
        String msg = "Login failed";
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            msg = "Invalid email or password";
        } else if (e instanceof FirebaseAuthInvalidUserException) {
            msg = "Account not found";
        } else if (e instanceof FirebaseNetworkException) {
            msg = "Network error. Please try again";
        } else if (e != null && e.getMessage() != null) {
            msg = "Login failed: " + e.getMessage();
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void togglePasswordVisibility() {
        int curType = mPass.getInputType();
        boolean visible = (curType & InputType.TYPE_MASK_VARIATION)
                == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD;

        if (visible) {
            mPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            btnShowpass.setImageResource(R.drawable.eye);
        } else {
            mPass.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            btnShowpass.setImageResource(R.drawable.eye_off);
        }
        mPass.setSelection(mPass.getText().length());
    }

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(LoginActivity.this)
                .setTitle("Exit App")
                .setMessage("Do you want to exit app?")
                .setPositiveButton("Yes", (DialogInterface dialog, int which) -> finishAffinity())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .show();
    }


}
