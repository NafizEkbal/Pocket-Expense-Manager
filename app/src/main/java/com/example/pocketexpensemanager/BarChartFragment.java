package com.example.pocketexpensemanager;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.pocketexpensemanager.Model.Data;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.highlight.Highlight;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BarChartFragment extends Fragment implements OnChartValueSelectedListener {

    private BarChart barChart;
    private Button incomeBtn, expenseBtn;
    private Spinner spMonth;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private DatabaseReference mIncomeDatabase, mExpenseDatabase;

    private static final String DATABASE_URL =
            "https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private final ArrayList<String> xLabels = new ArrayList<>();
    private final ArrayList<MonthItem> monthItems = new ArrayList<>();
    private ArrayAdapter<String> monthAdapter;

    private String currentType = "Income";
    private long[] currentDayTotals;

    static class MonthItem {
        final int year;
        final int month;
        final String label;
        MonthItem(int y, int m, String label) { this.year = y; this.month = m; this.label = label; }
        @Override public String toString() { return label; }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_chart, container, false);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser mUser = mAuth.getCurrentUser();
        if (mUser == null) {
            showToast("Please login first");
            return v;
        }
        String uid = mUser.getUid();

        mIncomeDatabase = FirebaseDatabase.getInstance(DATABASE_URL)
                .getReference().child("IncomeData").child(uid);
        mExpenseDatabase = FirebaseDatabase.getInstance(DATABASE_URL)
                .getReference().child("ExpenseData").child(uid);

        barChart   = v.findViewById(R.id.barChart);
        spMonth    = v.findViewById(R.id.spMonth);
        incomeBtn  = v.findViewById(R.id.income_btn);
        expenseBtn = v.findViewById(R.id.expense_btn);
        progressBar= v.findViewById(R.id.progressBar);

        setupChart();
        setupMonthSpinner();
        setupButtons();
        setupMonthSelectionListener();


        loadSelectedMonthAndType();

        return v;
    }

    private void setupChart() {
        if (barChart == null) return;
        barChart.getDescription().setEnabled(false);
        barChart.setFitBars(true);
        barChart.setExtraOffsets(8f, 8f, 8f, 16f);
        barChart.getLegend().setEnabled(false);
        barChart.setOnChartValueSelectedListener(this);
        barChart.setNoDataText("Loading chart data...");
        barChart.setNoDataTextColor(Color.GRAY);
    }

    private void setupMonthSpinner() {
        monthItems.clear();
        ArrayList<String> labels = new ArrayList<>();
        Calendar c = Calendar.getInstance();

        // current + previous 11 months
        for (int i = 0; i < 12; i++) {
            int y = c.get(Calendar.YEAR);
            int m = c.get(Calendar.MONTH); // 0-based
            String label = new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(c.getTime());
            monthItems.add(new MonthItem(y, m, label));
            labels.add(label);
            c.add(Calendar.MONTH, -1);
        }

        monthAdapter = new ArrayAdapter<String>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, labels) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                ((TextView) view).setTextColor(getResources().getColor(R.color.black));
                return view;
            }
            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                ((TextView) view).setTextColor(Color.WHITE);
                return view;
            }
        };
        spMonth.setAdapter(monthAdapter);
        spMonth.setSelection(0);
    }

    private void setupButtons() {
        incomeBtn.setOnClickListener(v -> {
            if ("Income".equals(currentType)) return;
            currentType = "Income";
            setActiveButton(incomeBtn, expenseBtn);
            loadSelectedMonthAndType();
        });

        expenseBtn.setOnClickListener(v -> {
            if ("Expense".equals(currentType)) return;
            currentType = "Expense";
            setActiveButton(expenseBtn, incomeBtn);
            loadSelectedMonthAndType();
        });

        setActiveButton(incomeBtn, expenseBtn);
    }

    private void setActiveButton(Button active, Button inactive) {
        active.setAlpha(1.0f);
        inactive.setAlpha(0.4f);
        active.setEnabled(true);
        inactive.setEnabled(true);
    }

    private void setupMonthSelectionListener() {
        spMonth.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadSelectedMonthAndType();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void loadSelectedMonthAndType() {
        int pos = spMonth.getSelectedItemPosition();
        if (pos < 0 || pos >= monthItems.size()) return;

        MonthItem m = monthItems.get(pos);
        DatabaseReference ref = "Income".equals(currentType) ? mIncomeDatabase : mExpenseDatabase;

        // yyyy-MM for DB query
        String ym = String.format(Locale.US, "%04d-%02d", m.year, m.month + 1);
        loadChartDataForMonth(ref, currentType, m.year, m.month, ym);
    }

    private void loadChartDataForMonth(DatabaseReference ref, String type, int year, int month, String yearMonthKey) {
        showLoading(true);


        ref.orderByChild("yearMonth").equalTo(yearMonthKey)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                        showLoading(false);
                        processChartData(snapshot, type, year, month);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {
                        showLoading(false);
                        showToast("Failed to load " + type.toLowerCase() + " data");
                        clearChart("Error loading data");
                    }
                });
    }

    private void processChartData(DataSnapshot snapshot, String type, int year, int month) {
        try {
            Calendar monthStart = Calendar.getInstance();
            monthStart.clear();
            monthStart.set(Calendar.YEAR, year);
            monthStart.set(Calendar.MONTH, month);
            monthStart.set(Calendar.DAY_OF_MONTH, 1);

            int lastDay = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH);
            currentDayTotals = new long[lastDay + 1];
            for (int d = 1; d <= lastDay; d++) currentDayTotals[d] = 0L;

            boolean hasData = false;
            Calendar cal = Calendar.getInstance();

            for (DataSnapshot child : snapshot.getChildren()) {
                Data data = child.getValue(Data.class);
                if (data == null) continue;

                long ts = data.getTimestamp();
                if (ts <= 0) {

                    String fd = data.getFullDate();
                    if (fd != null && fd.length() == 10) {
                        try {

                            int yy = Integer.parseInt(fd.substring(0, 4));
                            int mm = Integer.parseInt(fd.substring(5, 7)) - 1; // 0-based
                            int dd = Integer.parseInt(fd.substring(8,10));
                            if (yy == year && mm == month && dd >= 1 && dd <= lastDay) {
                                currentDayTotals[dd] += data.getAmount();
                                hasData = true;
                            }
                        } catch (Exception ignored) {}
                    }
                } else {
                    cal.setTimeInMillis(ts);
                    int yy = cal.get(Calendar.YEAR);
                    int mm = cal.get(Calendar.MONTH);
                    if (yy == year && mm == month) {
                        int dd = cal.get(Calendar.DAY_OF_MONTH);
                        if (dd >= 1 && dd <= lastDay) {
                            currentDayTotals[dd] += data.getAmount();
                            hasData = true;
                        }
                    }
                }
            }

            if (!hasData) {
                String monthName = new SimpleDateFormat("MMM yyyy", Locale.getDefault())
                        .format(monthStart.getTime());
                clearChart("No " + type.toLowerCase() + " data for " + monthName);
                return;
            }

            buildChart(type, monthStart, lastDay);

        } catch (Exception e) {
            e.printStackTrace();
            clearChart("Error processing data");
        }
    }

    private void buildChart(String type, Calendar monthStart, int lastDay) {
        List<BarEntry> entries = new ArrayList<>();
        xLabels.clear();

        for (int d = 1; d <= lastDay; d++) {
            entries.add(new BarEntry(d - 1, (float) currentDayTotals[d]));
            xLabels.add(String.valueOf(d));
        }

        String monthName = new SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(monthStart.getTime());
        BarDataSet dataSet = new BarDataSet(entries, type + " — " + monthName);

        int colorRes = "Income".equals(type) ? R.color.income_color : R.color.expense_color;
        dataSet.setColor(getResources().getColor(colorRes));
        dataSet.setDrawValues(false);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        barChart.setData(barData);

        configureChartAxes(lastDay);
        configureChartInteraction();

        barChart.animateY(400);
        barChart.invalidate();
    }

    private void configureChartAxes(int lastDay) {
        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xLabels));
        xAxis.setAxisMinimum(-0.5f);
        xAxis.setAxisMaximum(lastDay - 0.5f);
        xAxis.setLabelCount(Math.min(lastDay, 10), false);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setGranularityEnabled(true);
        xAxis.setTextSize(10f);
        xAxis.setLabelRotationAngle(0f);
        xAxis.setDrawGridLines(false);
        xAxis.setAxisLineColor(Color.DKGRAY);
        xAxis.setTextColor(Color.DKGRAY);

        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisLeft().setTextColor(Color.DKGRAY);
        barChart.getAxisLeft().setAxisLineColor(Color.DKGRAY);
        barChart.getAxisLeft().setDrawGridLines(true);
        barChart.getAxisLeft().setGridColor(Color.LTGRAY);
        barChart.getAxisLeft().setTextSize(10f);

        barChart.getAxisRight().setEnabled(false);
    }

    private void configureChartInteraction() {
        barChart.getLegend().setEnabled(false);
        barChart.setFitBars(false);
        barChart.setDragEnabled(true);
        barChart.setScaleXEnabled(true);
        barChart.setScaleYEnabled(false);
        barChart.setPinchZoom(false);
        barChart.setVisibleXRangeMaximum(12f);
        barChart.moveViewToX(0f);
    }

    private void clearChart(String message) {
        barChart.clear();
        barChart.setNoDataText(message);
        barChart.invalidate();
    }

    private void showLoading(boolean show) {
        if (progressBar != null) progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (barChart != null) barChart.setVisibility(show ? View.GONE : View.VISIBLE);
    }

    private void showToast(String message) {
        if (getActivity() != null) Toast.makeText(getActivity(), message, Toast.LENGTH_SHORT).show();
    }

    private String formatCurrency(long amount) {
        NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
        currencyFormat.setMaximumFractionDigits(0);
        currencyFormat.setMinimumFractionDigits(0);
        return currencyFormat.format(amount);
    }

    @Override
    public void onValueSelected(Entry e, Highlight h) {
        int xIndex = (int) e.getX();
        if (xIndex >= 0 && xIndex < xLabels.size() && currentDayTotals != null) {
            String day = xLabels.get(xIndex);
            long amount = currentDayTotals[xIndex + 1];
            String message = "Day " + day + ": " + formatCurrency(amount);
            showToast(message);
        }
    }

    @Override
    public void onNothingSelected() { }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (barChart != null) barChart.clear();
        monthItems.clear();
        xLabels.clear();
        currentDayTotals = null;
    }

    public long[] getCurrentDayTotals() { return currentDayTotals; }
    public String getCurrentType() { return currentType; }
    public MonthItem getCurrentMonth() {
        int pos = spMonth.getSelectedItemPosition();
        if (pos >= 0 && pos < monthItems.size()) return monthItems.get(pos);
        return null;
    }
}
