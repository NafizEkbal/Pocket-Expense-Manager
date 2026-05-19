package com.example.pocketexpensemanager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;

import com.example.pocketexpensemanager.Model.Data;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class Home extends AppCompatActivity {

    BottomNavigationView bottomNavigationView;
    private FirebaseAuth mAuth;
    FloatingActionButton fab;
    DrawerLayout drawerLayout;
    Toolbar toolbar;
    NavigationView navigationView;
    private DatabaseReference mIncomeDatabase;
    private DatabaseReference mExpenseDatabase;

    private SimpleDateFormat UI_FMT;
    private SimpleDateFormat YM_FMT;
    private SimpleDateFormat FD_FMT;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                Toast.makeText(this,
                        isGranted ? "Notification permission granted" : "Notification permission denied",
                        Toast.LENGTH_SHORT).show();
            });

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED) {
                // already granted
            } else if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // optional: show rationale UI
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        UI_FMT = new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH);
        YM_FMT = new SimpleDateFormat("yyyy-MM", Locale.US);
        FD_FMT = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        askNotificationPermission();

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser muser = mAuth.getCurrentUser();
        if (muser == null) {
            startActivity(new Intent(this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        String uid = muser.getUid();

        mIncomeDatabase = FirebaseDatabase.getInstance("https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference().child("IncomeData").child(uid);
        mExpenseDatabase = FirebaseDatabase.getInstance("https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference().child("ExpenseData").child(uid);

        bottomNavigationView = findViewById(R.id.bottomNavigationBar);
        fab = findViewById(R.id.fab);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.naView);
        toolbar = findViewById(R.id.my_toolbar);

        setSupportActionBar(toolbar);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.open_nav, R.string.close_nav);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        if (savedInstanceState == null) {
            setFragment(new DashboardFragment());
            navigationView.setCheckedItem(R.id.dashboard);
            bottomNavigationView.setSelectedItemId(R.id.dashboard);
        }

        bottomNavigationView.setBackground(null);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.dashboard) {
                setFragment(new DashboardFragment());
                navigationView.setCheckedItem(R.id.dashboard);
            } else if (id == R.id.income) {
                setFragment(new IncomeFragment());
            } else if (id == R.id.expense) {
                setFragment(new ExpenseFragment());
            } else if (id == R.id.summary) {
                setFragment(new SummaryFragment());
                navigationView.setCheckedItem(R.id.summary);
            }
            return true;
        });

        fab.setOnClickListener(v -> {
            final Dialog dialog = new Dialog(Home.this);
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            dialog.setContentView(R.layout.bottomsheet);
            dialog.setCancelable(false);

            TextView income_btn = dialog.findViewById(R.id.add_income);
            TextView expense_btn = dialog.findViewById(R.id.add_expense);
            TextView cancel = dialog.findViewById(R.id.cancel);

            income_btn.setOnClickListener(v1 -> {
                dialog.dismiss();
                incomeDataInsert();
            });

            expense_btn.setOnClickListener(v12 -> {
                dialog.dismiss();
                expenseDataInsert();
            });

            cancel.setOnClickListener(v13 -> dialog.dismiss());
            dialog.show();

            Window window = dialog.getWindow();
            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.setGravity(Gravity.BOTTOM);
                window.setWindowAnimations(R.style.DialogAnimation);
            }
        });

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.dashboard) {
                setFragment(new DashboardFragment());
                bottomNavigationView.setSelectedItemId(R.id.dashboard);
            } else if (id == R.id.settings) {
                setFragment(new SettingsFragment());
            } else if (id == R.id.pieChart) {
                setFragment(new PieChartFragment());
            } else if (id == R.id.Barchart) {
                setFragment(new BarChartFragment());
            }else if (id == R.id.share) {
                Toast.makeText(this, "Coming Soon", Toast.LENGTH_SHORT).show();
            } else if (id == R.id.about) {
                setFragment(new AboutUsFragment());
            } else if (id == R.id.logout) {
                mAuth.signOut();
                Intent intent = new Intent(getApplicationContext(), LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void setFragment(Fragment fragment) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction ft = fm.beginTransaction();
        ft.replace(R.id.main_frame, fragment);
        ft.commit();
    }

    private Data buildData(int amount, String type, String note, String key) {
        Date now = new Date();
        Data d = new Data();
        d.setAmount(amount);
        d.setType(type);
        d.setNote(note);
        d.setId(key);

        d.setDate(UI_FMT.format(now));
        d.setYearMonth(YM_FMT.format(now));
        d.setFullDate(FD_FMT.format(now));
        d.setTimestamp(now.getTime());

        return d;
    }

    public void incomeDataInsert() {
        AlertDialog.Builder mydialog = new AlertDialog.Builder(Home.this);
        LayoutInflater inflater = LayoutInflater.from(Home.this);
        View myviewm = inflater.inflate(R.layout.custom_dialog_insert_data, null);
        mydialog.setView(myviewm);
        AlertDialog dialog = mydialog.create();
        dialog.setCancelable(false);

        EditText edtAmount = myviewm.findViewById(R.id.edt_amount);
        Spinner spinnerType = myviewm.findViewById(R.id.spinner_type);
        EditText edtNote = myviewm.findViewById(R.id.edt_note);

        ArrayAdapter<CharSequence> incomeAdapter = ArrayAdapter.createFromResource(
                this, R.array.income_types, android.R.layout.simple_spinner_item);
        incomeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(incomeAdapter);

        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(getResources().getColor(R.color.black));
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        Button btnSave = myviewm.findViewById(R.id.btn_save);
        Button btnCancel = myviewm.findViewById(R.id.btn_cancel);

        btnSave.setOnClickListener(v -> {
            String amountStr = edtAmount.getText().toString();
            String type = spinnerType.getSelectedItem().toString();
            String note = edtNote.getText().toString();

            int intAmount;
            try {
                intAmount = Integer.parseInt(amountStr);
            } catch (NumberFormatException e) {
                edtAmount.setError("Invalid amount");
                return;
            }

            String key = mIncomeDatabase.push().getKey();
            if (key == null) {
                Toast.makeText(Home.this, "Error: try again", Toast.LENGTH_SHORT).show();
                return;
            }

            Data data = buildData(intAmount, type, note, key);

            mIncomeDatabase.child(key).setValue(data)
                    .addOnCompleteListener(t -> {
                        if (t.isSuccessful()) {
                            Toast.makeText(Home.this, "Data added", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(Home.this, "Failed: " +
                                            (t.getException() != null ? t.getException().getMessage() : ""),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    public void expenseDataInsert() {
        AlertDialog.Builder mydialog = new AlertDialog.Builder(Home.this);
        LayoutInflater inflater = LayoutInflater.from(Home.this);
        View myview = inflater.inflate(R.layout.custom_dialog_insert_data, null);
        mydialog.setView(myview);
        AlertDialog dialog = mydialog.create();
        dialog.setCancelable(false);

        EditText edtAmount = myview.findViewById(R.id.edt_amount);
        Spinner spinnerType = myview.findViewById(R.id.spinner_type);
        EditText edtNote = myview.findViewById(R.id.edt_note);

        ArrayAdapter<CharSequence> expenseAdapter = ArrayAdapter.createFromResource(
                this, R.array.expense_types, android.R.layout.simple_spinner_item);
        expenseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(expenseAdapter);

        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(getResources().getColor(R.color.black));
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });

        Button btnSave = myview.findViewById(R.id.btn_save);
        Button btnCancel = myview.findViewById(R.id.btn_cancel);

        btnSave.setOnClickListener(v -> {
            String amountStr = edtAmount.getText().toString().trim();
            String type = spinnerType.getSelectedItem().toString();
            String note = edtNote.getText().toString().trim();

            int intAmount;
            try {
                intAmount = Integer.parseInt(amountStr);
            } catch (NumberFormatException e) {
                edtAmount.setError("Invalid amount");
                return;
            }

            String key = mExpenseDatabase.push().getKey();
            if (key == null) {
                Toast.makeText(Home.this, "Error: try again", Toast.LENGTH_SHORT).show();
                return;
            }

            Data data = buildData(intAmount, type, note, key);

            mExpenseDatabase.child(key).setValue(data)
                    .addOnCompleteListener(t -> {
                        if (t.isSuccessful()) {
                            Toast.makeText(Home.this, "Data added", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                        } else {
                            Toast.makeText(Home.this, "Failed: " +
                                            (t.getException() != null ? t.getException().getMessage() : "" ),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            AlertDialog.Builder alertDialog = new AlertDialog.Builder(Home.this);
            alertDialog.setTitle("Exit App");
            alertDialog.setIcon(R.drawable.baseline_exit_to_app_24);
            alertDialog.setMessage("Are you sure you want to close  Pocket Expense Manager?");
            alertDialog.setPositiveButton("Yes", (dialog, which) -> finishAffinity());
            alertDialog.setNegativeButton("No", (dialog, which) -> dialog.dismiss());
            alertDialog.show();
        }
    }
}
