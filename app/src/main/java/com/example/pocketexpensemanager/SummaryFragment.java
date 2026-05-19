package com.example.pocketexpensemanager;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.pocketexpensemanager.Model.Data;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SummaryFragment extends Fragment {

    private TextView tvAllIncome, tvAllExpense, tvAllBalance, tvJoiningDate;
    private Spinner spMonth;
    private TextView tvMonthIncome, tvMonthExpense, tvMonthBalance, tvProfitLabel;
    private TextView tvPeakIncome, tvPeakExpense, tvAvgIncome, tvAvgExpense;
    private TextView tvSavingsRate, tvMoMIncome, tvMoMExpense, tvMoMBalance;
    private ProgressBar progress;
    private TextView ExpectedExpense;

    private DatabaseReference incomeRef, expenseRef;

    private String[] monthLabels;
    private String[] monthKeys;

    private final NumberFormat CF = NumberFormat.getCurrencyInstance();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_summary, container, false);

        CF.setMaximumFractionDigits(0);
        CF.setMinimumFractionDigits(0);

        tvAllIncome   = v.findViewById(R.id.tvAllIncome);
        tvAllExpense  = v.findViewById(R.id.tvAllExpense);
        tvAllBalance  = v.findViewById(R.id.tvAllBalance);
        tvJoiningDate = v.findViewById(R.id.tvJoiningDate);

        spMonth       = v.findViewById(R.id.spMonth);
        tvMonthIncome = v.findViewById(R.id.tvMonthIncome);
        tvMonthExpense= v.findViewById(R.id.tvMonthExpense);
        tvMonthBalance= v.findViewById(R.id.tvMonthBalance);
        tvProfitLabel = v.findViewById(R.id.tvProfitLabel);

        tvPeakIncome  = v.findViewById(R.id.tvPeakIncome);
        tvPeakExpense = v.findViewById(R.id.tvPeakExpense);
        tvAvgIncome   = v.findViewById(R.id.tvAvgIncome);
        tvAvgExpense  = v.findViewById(R.id.tvAvgExpense);

        tvSavingsRate = v.findViewById(R.id.tvSavingsRate);
        tvMoMIncome   = v.findViewById(R.id.tvMoMIncome);
        tvMoMExpense  = v.findViewById(R.id.tvMoMExpense);
        tvMoMBalance  = v.findViewById(R.id.tvMoMBalance);

        progress      = v.findViewById(R.id.progress);
        ExpectedExpense = v.findViewById(R.id.expectedExpense);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return v;
        String uid = user.getUid();

        FirebaseDatabase db = FirebaseDatabase.getInstance(
                "https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/");
        incomeRef  = db.getReference().child("IncomeData").child(uid);
        expenseRef = db.getReference().child("ExpenseData").child(uid);

        buildMonthArrays();
        setupMonthSpinner();

        loadAllTimeTotals();
        loadJoiningDate();

        spMonth.setSelection(0);

        return v;
    }

    private void buildMonthArrays() {
        monthLabels = new String[12];
        monthKeys   = new String[12];

        Calendar c = Calendar.getInstance();
        SimpleDateFormat lblFmt = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);

        for (int i = 0; i < 12; i++) {
            int y = c.get(Calendar.YEAR);
            int m = c.get(Calendar.MONTH) + 1;
            monthLabels[i] = lblFmt.format(c.getTime());
            monthKeys[i]   = String.format(Locale.US, "%04d-%02d", y, m);
            c.add(Calendar.MONTH, -1);
        }
    }

    private void setupMonthSpinner() {
        ArrayAdapter<String> adp = new ArrayAdapter<String>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                monthLabels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(Color.BLACK);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(Color.WHITE);
                return view;
            }
        };
        adp.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMonth.setAdapter(adp);
        spMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String ym = monthKeys[position];
                loadMonthSummary(ym, position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void loadAllTimeTotals() {
        showLoading(true);

        incomeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot incomeSnap) {
                long tempAllIncome = 0L;
                for (DataSnapshot s : incomeSnap.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null) tempAllIncome += d.getAmount();
                }
                final long finalAllIncome = tempAllIncome;

                expenseRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot expenseSnap) {
                        long allExpense = 0L;
                        for (DataSnapshot s : expenseSnap.getChildren()) {
                            Data d = s.getValue(Data.class);
                            if (d != null) allExpense += d.getAmount();
                        }

                        long allBalance = finalAllIncome - allExpense;
                        tvAllIncome.setText(CF.format(finalAllIncome));
                        tvAllExpense.setText(CF.format(allExpense));
                        tvAllBalance.setText(CF.format(allBalance));
                        showLoading(false);
                    }

                    @Override public void onCancelled(@NonNull DatabaseError error) { showLoading(false); }
                });
            }

            @Override public void onCancelled(@NonNull DatabaseError error) { showLoading(false); }
        });
    }

    private void loadJoiningDate() {
        SimpleDateFormat ui = new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH);

        Query qInc = incomeRef.orderByChild("timestamp").limitToFirst(1);
        Query qExp = expenseRef.orderByChild("timestamp").limitToFirst(1);

        final long[] earliest = {Long.MAX_VALUE};
        final int[] pending = {2};

        ValueEventListener l = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                for (DataSnapshot s : snapshot.getChildren()) {
                    Data d = s.getValue(Data.class);
                    if (d != null && d.getTimestamp() > 0) {
                        earliest[0] = Math.min(earliest[0], d.getTimestamp());
                    }
                }
                if (--pending[0] == 0) {
                    if (earliest[0] == Long.MAX_VALUE) {
                        tvJoiningDate.setText("Since —");
                    } else {
                        tvJoiningDate.setText("Since " + ui.format(earliest[0]));
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                if (--pending[0] == 0) tvJoiningDate.setText("Since —");
            }
        };

        qInc.addListenerForSingleValueEvent(l);
        qExp.addListenerForSingleValueEvent(l);
    }

    private void loadMonthSummary(String ymKey, int position) {
        showLoading(true);

        Query incCurr = incomeRef.orderByChild("yearMonth").equalTo(ymKey);
        Query expCurr = expenseRef.orderByChild("yearMonth").equalTo(ymKey);

        String ymPrev = (position == monthKeys.length - 1) ? null : monthKeys[position + 1];
        Query incPrev = (ymPrev == null) ? null : incomeRef.orderByChild("yearMonth").equalTo(ymPrev);
        Query expPrev = (ymPrev == null) ? null : expenseRef.orderByChild("yearMonth").equalTo(ymPrev);

        final MonthAgg curr = new MonthAgg();
        final MonthAgg prev = new MonthAgg();
        final int totalReads = (ymPrev == null) ? 2 : 4;
        final int[] pending = {totalReads};

        ValueEventListener incCurrL = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                aggregateMonth(snapshot, curr, true, ymKey);
                if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey); }
        };
        ValueEventListener expCurrL = new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                aggregateMonth(snapshot, curr, false, ymKey);
                if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey); }
        };

        incCurr.addListenerForSingleValueEvent(incCurrL);
        expCurr.addListenerForSingleValueEvent(expCurrL);

        if (ymPrev != null) {
            ValueEventListener incPrevL = new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                    aggregateMonth(snapshot, prev, true, ymPrev);
                    if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey);
                }
                @Override public void onCancelled(@NonNull DatabaseError error) { if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey); }
            };
            ValueEventListener expPrevL = new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                    aggregateMonth(snapshot, prev, false, ymPrev);
                    if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey);
                }
                @Override public void onCancelled(@NonNull DatabaseError error) { if (--pending[0] == 0) applyMonthUI(curr, prev, ymKey); }
            };
            if (incPrev != null) incPrev.addListenerForSingleValueEvent(incPrevL);
            if (expPrev != null) expPrev.addListenerForSingleValueEvent(expPrevL);
        }
    }

    private void aggregateMonth(@NonNull DataSnapshot snap, @NonNull MonthAgg agg, boolean isIncome, String ymKey) {
        Map<Integer, Long> daySum = isIncome ? agg.incomePerDay : agg.expensePerDay;
        Calendar cal = Calendar.getInstance();
        long sum = 0L;

        for (DataSnapshot s : snap.getChildren()) {
            Data d = s.getValue(Data.class);
            if (d == null) continue;

            long amt = d.getAmount();
            long ts = d.getTimestamp();

            if (ts > 0) {
                cal.setTimeInMillis(ts);
                int day = cal.get(Calendar.DAY_OF_MONTH);
                daySum.put(day, daySum.getOrDefault(day, 0L) + amt);
            }
            sum += amt;
        }

        String[] parts = ymKey.split("-");
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]) - 1;

        Calendar today = Calendar.getInstance();

        Calendar monthCal = Calendar.getInstance();
        monthCal.set(year, month, 1);
        int totalDaysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH);

        int daysToUse;
        if (year == today.get(Calendar.YEAR) && month == today.get(Calendar.MONTH)) {
            daysToUse = today.get(Calendar.DAY_OF_MONTH);
        } else {
            daysToUse = totalDaysInMonth;
        }

        agg.daysUsed = daysToUse;
        agg.daysInMonth = totalDaysInMonth;

        if (isIncome) {
            agg.income = sum;
            agg.avgIncome = (daysToUse == 0) ? 0 : (sum / daysToUse);
        } else {
            agg.expense = sum;
            agg.avgExpense = (daysToUse == 0) ? 0 : (sum / daysToUse);
        }
    }

    private void applyMonthUI(@NonNull MonthAgg curr, @NonNull MonthAgg prev, String ymKey) {
        showLoading(false);

        long monthIncome  = curr.income;
        long monthExpense = curr.expense;
        long monthBalance = monthIncome - monthExpense;

        tvMonthIncome.setText(CF.format(monthIncome));
        tvMonthExpense.setText(CF.format(monthExpense));
        tvMonthBalance.setText(CF.format(monthBalance));

        Calendar today = Calendar.getInstance();
        String currentYM = String.format(Locale.US, "%04d-%02d",
                today.get(Calendar.YEAR), today.get(Calendar.MONTH) + 1);
        boolean isCurrentMonth = ymKey.equals(currentYM);

        String statusText;
        if (monthIncome > 0) {
            float rate = (monthBalance * 100f) / (float) monthIncome;

            if (monthBalance > 0) {
                if (rate >= 20f) {
                    statusText = isCurrentMonth ?
                            "🌟 Amazing! Keep saving, you're on track for this month!" :
                            "🌟 Excellent! You saved. Great financial discipline!";
                } else if (rate >= 10f) {
                    statusText = isCurrentMonth ?
                            "👍 Good progress! You're saving so far this month!" :
                            "👍 Good job! You saved. Keep it up!";
                } else {
                    statusText = isCurrentMonth ?
                            "💪 You're saving so far. Try to save more before month ends!" :
                            "💪 You saved. Aim higher next month!";
                }
            } else if (monthBalance == 0) {
                statusText = isCurrentMonth ?
                        "⚖️ You're breaking even so far this month. Try to save a little more!" :
                        "⚖️ Perfect balance! You managed your budget well this month!";
            } else {
                statusText = isCurrentMonth ?
                        "🎯 You're overspending so far. Control expenses for remaining days!" :
                        "🎯 You overspent. Focus on reducing expenses next month!";
            }

            tvSavingsRate.setText(String.format(Locale.US, "%.1f%%", rate));
        } else {
            statusText = isCurrentMonth ?
                    "📈 Start earning and tracking to see your progress this month!" :
                    "📈 No income recorded for this month.";
            tvSavingsRate.setText("—");
        }

        tvProfitLabel.setText(statusText);

        DayPeak pInc = peakOf(curr.incomePerDay);
        DayPeak pExp = peakOf(curr.expensePerDay);
        tvPeakIncome.setText(peakText(pInc, "📈 Highest income"));
        tvPeakExpense.setText(peakText(pExp, "📉 Highest expense"));

        tvAvgIncome.setText(CF.format(curr.avgIncome));
        tvAvgExpense.setText(CF.format(curr.avgExpense));

        float momInc = pctChange(monthIncome, prev.income);
        float momExp = pctChange(monthExpense, prev.expense);
        float momBal = pctChange(monthBalance, (prev.income - prev.expense));
        tvMoMIncome.setText(percentText(momInc));
        tvMoMExpense.setText(percentText(momExp));
        tvMoMBalance.setText(percentText(momBal));

        long expectedExpense = isCurrentMonth
                ? (curr.avgExpense * curr.daysInMonth)
                : curr.expense;

        ExpectedExpense.setText(CF.format(expectedExpense));
    }


    private static class MonthAgg {
        long income = 0, expense = 0;
        long avgIncome = 0, avgExpense = 0;
        int daysUsed = 0;
        int daysInMonth = 0;
        final Map<Integer, Long> incomePerDay = new HashMap<>();
        final Map<Integer, Long> expensePerDay = new HashMap<>();
    }

    private static class DayPeak {
        final int day; final long amount;
        DayPeak(int d, long a) { day = d; amount = a; }
    }

    private @Nullable DayPeak peakOf(Map<Integer, Long> perDay) {
        int bestDay = -1; long best = 0;
        for (Map.Entry<Integer, Long> e : perDay.entrySet()) {
            if (e.getValue() > best) {
                best = e.getValue();
                bestDay = e.getKey();
            }
        }
        return (bestDay == -1) ? null : new DayPeak(bestDay, best);
    }

    private String peakText(@Nullable DayPeak peak, String label) {
        if (peak == null) return label + ": —";
        return label + ": Day " + peak.day + " — " + CF.format(peak.amount);
    }

    private float pctChange(long curr, long prev) {
        if (prev == 0) return (curr == 0) ? 0f : 100f;
        return ((curr - prev) * 100f) / (float) prev;
    }

    private String percentText(float v) {
        String sign = (v > 0.001f) ? "↑" : (v < -0.001f) ? "↓" : "→";
        return String.format(Locale.US, "%s %.1f%%", sign, Math.abs(v));
    }

    private void showLoading(boolean show) {
        if (progress != null) progress.setVisibility(show ? View.VISIBLE : View.GONE);
    }
}
