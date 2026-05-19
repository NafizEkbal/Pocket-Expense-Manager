package com.example.pocketexpensemanager;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.util.Log;

import com.example.pocketexpensemanager.Model.Data;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DashboardFragment extends Fragment {

    private TextView totalIncome;
    private TextView totalExpense;
    private TextView totalBalance;

    private long currentMonthIncomeValue = 0;
    private long currentMonthExpenseValue = 0;

    private long allTimeIncomeValue = 0;
    private long allTimeExpenseValue = 0;

    private FirebaseAuth mAuth;
    private DatabaseReference mIncomeDatabase;
    private DatabaseReference mExpenseDatabase;

    private ValueEventListener monthlyIncomeListener;
    private ValueEventListener monthlyExpenseListener;
    private ValueEventListener allTimeIncomeListener;
    private ValueEventListener allTimeExpenseListener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View myview = inflater.inflate(R.layout.fragment_dashboard, container, false);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser muser = mAuth.getCurrentUser();
        if (muser == null) {
            return myview;
        }
        String uid = muser.getUid();

        mIncomeDatabase = FirebaseDatabase
                .getInstance("https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference().child("IncomeData").child(uid);
        mExpenseDatabase = FirebaseDatabase
                .getInstance("https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference().child("ExpenseData").child(uid);

        View incomeCard = myview.findViewById(R.id.incomeCard);
        View expenseCard = myview.findViewById(R.id.expenseCard);

        incomeCard.setOnClickListener(v -> setFragment(new IncomeFragment()));
        expenseCard.setOnClickListener(v -> setFragment(new ExpenseFragment()));

        totalIncome  = myview.findViewById(R.id.total_income_result);
        totalExpense = myview.findViewById(R.id.total_expense_result);
        totalBalance = myview.findViewById(R.id.total_balance_result);

        final String ymNow = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());

        monthlyIncomeListener = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                long sum = 0;
                for (DataSnapshot s : snapshot.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null) sum += d.getAmount();
                }
                currentMonthIncomeValue = sum;
                updateUI();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.w("DashboardFragment", "monthlyIncome:onCancelled", error.toException());
            }
        };
        mIncomeDatabase.orderByChild("yearMonth").equalTo(ymNow)
                .addValueEventListener(monthlyIncomeListener);

        monthlyExpenseListener = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                long sum = 0;
                for (DataSnapshot s : snapshot.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null) sum += d.getAmount();
                }
                currentMonthExpenseValue = sum;
                updateUI();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.w("DashboardFragment", "monthlyExpense:onCancelled", error.toException());
            }
        };
        mExpenseDatabase.orderByChild("yearMonth").equalTo(ymNow)
                .addValueEventListener(monthlyExpenseListener);

        allTimeIncomeListener = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                long sum = 0;
                for (DataSnapshot s : snapshot.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null) sum += d.getAmount();
                }
                allTimeIncomeValue = sum;
                updateUI();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.w("DashboardFragment", "allTimeIncome:onCancelled", error.toException());
            }
        };
        mIncomeDatabase.addValueEventListener(allTimeIncomeListener);

        allTimeExpenseListener = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                long sum = 0;
                for (DataSnapshot s : snapshot.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null) sum += d.getAmount();
                }
                allTimeExpenseValue = sum;
                updateUI();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.w("DashboardFragment", "allTimeExpense:onCancelled", error.toException());
            }
        };
        mExpenseDatabase.addValueEventListener(allTimeExpenseListener);

        return myview;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        if (mIncomeDatabase != null) {
            if (monthlyIncomeListener != null)
                mIncomeDatabase.removeEventListener(monthlyIncomeListener);
            if (allTimeIncomeListener != null)
                mIncomeDatabase.removeEventListener(allTimeIncomeListener);
        }
        if (mExpenseDatabase != null) {
            if (monthlyExpenseListener != null)
                mExpenseDatabase.removeEventListener(monthlyExpenseListener);
            if (allTimeExpenseListener != null)
                mExpenseDatabase.removeEventListener(allTimeExpenseListener);
        }
    }

    private void updateUI() {
        if (getActivity() == null || totalIncome == null) return;

        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
        currencyFormat.setMaximumFractionDigits(0);
        currencyFormat.setMinimumFractionDigits(0);

        totalIncome.setText(currencyFormat.format(currentMonthIncomeValue));
        totalExpense.setText(currencyFormat.format(currentMonthExpenseValue));

        long allTimeBalance = allTimeIncomeValue - allTimeExpenseValue;
        totalBalance.setText(currencyFormat.format(allTimeBalance));
    }

    private void setFragment(Fragment fragment) {
        if (getActivity() == null) return;
        FragmentTransaction ft = getActivity().getSupportFragmentManager().beginTransaction();
        ft.replace(R.id.main_frame, fragment);
        ft.commit();
    }
}
