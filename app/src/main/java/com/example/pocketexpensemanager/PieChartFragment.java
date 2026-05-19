package com.example.pocketexpensemanager;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.pocketexpensemanager.Model.Data;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.*;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PieChartFragment extends Fragment {

    private PieChart pieChart;
    private Button income, expense;
    private Spinner monthSpinner;

    private String currentDataType = "Income";
    private String selectedPeriod = "Overall";

    private FirebaseAuth mAuth;
    private DatabaseReference mIncomeDatabase;
    private DatabaseReference mExpenseDatabase;

    private static final String DATABASE_URL =
            "https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/";

    private String[] PERIOD_OPTIONS;

    // Color palette
    private static final int[] RANK_PALETTE = new int[] {
            Color.parseColor("#EF5350"),
            Color.parseColor("#42A5F5"),
            Color.parseColor("#66BB6A"),
            Color.parseColor("#FFA726"),
            Color.parseColor("#AB47BC")
    };
    private static final int OTHER_COLOR = Color.parseColor("#9E9E9E");

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_piechart, container, false);

        initializePeriodOptions();

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser mUser = mAuth.getCurrentUser();
        if (mUser == null) {
            Toast.makeText(getActivity(), "User not authenticated", Toast.LENGTH_SHORT).show();
            return view;
        }
        String uid = mUser.getUid();

        mIncomeDatabase = FirebaseDatabase.getInstance(DATABASE_URL)
                .getReference().child("IncomeData").child(uid);
        mExpenseDatabase = FirebaseDatabase.getInstance(DATABASE_URL)
                .getReference().child("ExpenseData").child(uid);

        initializeViews(view);
        setupMonthSpinner();
        setupPieChart();
        setupButtons();

        if (savedInstanceState == null) {
            loadPieChartData(getCurrentDatabase(), currentDataType);
        }

        return view;
    }

    private void initializePeriodOptions() {
        List<String> options = new ArrayList<>();
        options.add("Overall");

        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat monthYearFormat = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);
        for (int i = 0; i < 12; i++) {
            options.add(monthYearFormat.format(calendar.getTime()));
            calendar.add(Calendar.MONTH, -1);
        }
        PERIOD_OPTIONS = options.toArray(new String[0]);
    }

    private void initializeViews(View view) {
        pieChart = view.findViewById(R.id.pieChart);
        income = view.findViewById(R.id.income_chart);
        expense = view.findViewById(R.id.expense_chart);
        monthSpinner = view.findViewById(R.id.month_spinner);
    }

    private void setupMonthSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                PERIOD_OPTIONS
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                ((TextView) v).setTextColor(Color.BLACK);
                return v;
            }
            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                ((TextView) v).setTextColor(Color.WHITE);
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(adapter);

        monthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) ((TextView) view).setTextColor(Color.BLACK);
                selectedPeriod = PERIOD_OPTIONS[position];
                loadPieChartData(getCurrentDatabase(), currentDataType);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void setupPieChart() {
        Legend legend = pieChart.getLegend();
        legend.setEnabled(false);

        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setTransparentCircleColor(Color.WHITE);
        pieChart.setTransparentCircleAlpha(110);
        pieChart.setHoleRadius(45f);
        pieChart.setTransparentCircleRadius(48f);
        pieChart.setDrawCenterText(true);
        pieChart.setRotationAngle(0);
        pieChart.setRotationEnabled(true);
        pieChart.setHighlightPerTapEnabled(true);
        pieChart.setDrawEntryLabels(false);
        pieChart.setUsePercentValues(true);
        pieChart.setExtraOffsets(8f, 8f, 8f, 8f);
    }

    private void setupButtons() {
        income.setOnClickListener(v -> {
            if ("Income".equals(currentDataType)) return;
            currentDataType = "Income";
            setActiveButton(income, expense);
            loadPieChartData(getCurrentDatabase(), currentDataType);
        });

        expense.setOnClickListener(v -> {
            if ("Expense".equals(currentDataType)) return;
            currentDataType = "Expense";
            setActiveButton(expense, income);
            loadPieChartData(getCurrentDatabase(), currentDataType);
        });

        setActiveButton(income, expense);
    }

    private void setActiveButton(Button active, Button inactive) {
        active.setAlpha(1.0f);
        inactive.setAlpha(0.3f);
    }

    private DatabaseReference getCurrentDatabase() {
        return "Income".equals(currentDataType) ? mIncomeDatabase : mExpenseDatabase;
    }

    private @Nullable String toYearMonthKey(String monthLabel) {
        try {
            SimpleDateFormat in = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH);
            Date d = in.parse(monthLabel);
            if (d == null) return null;
            return new SimpleDateFormat("yyyy-MM", Locale.US).format(d);
        } catch (Exception e) {
            Log.e("PieChartFragment", "toYearMonthKey parse error: " + monthLabel, e);
            return null;
        }
    }

    private void setCenterText(long totalAmount, String type) {
        NumberFormat cf = NumberFormat.getCurrencyInstance();
        cf.setMaximumFractionDigits(0);
        cf.setMinimumFractionDigits(0);

        String periodText = "Overall".equals(selectedPeriod) ? "Total" : selectedPeriod;
        String centerText = type + "\n" + periodText + "\n" + cf.format(totalAmount);
        pieChart.setCenterText(centerText);
        pieChart.setCenterTextTypeface(Typeface.DEFAULT_BOLD);
        pieChart.setCenterTextSize(16f);
        pieChart.setCenterTextColor(Color.BLACK);
    }

    private int colorForRank(int rankIndex) {
        if (rankIndex < RANK_PALETTE.length) return RANK_PALETTE[rankIndex];
        return RANK_PALETTE[RANK_PALETTE.length - 1];
    }

    private void loadPieChartData(DatabaseReference ref, String type) {
        pieChart.setCenterText("Loading " + type + "…");
        pieChart.invalidate();

        View root = getView();
        if (root != null) {
            LinearLayout legend = root.findViewById(R.id.legendContainer);
            if (legend != null) legend.removeAllViews();
        }

        if ("Overall".equals(selectedPeriod)) {
            ref.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (!type.equals(currentDataType)) return;
                    buildAndRenderFromSnapshot(snapshot, type);
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {
                    toastFail(type);
                }
            });
        } else {
            String ymKey = toYearMonthKey(selectedPeriod);
            if (ymKey == null) { toastFail(type); return; }

            ref.orderByChild("yearMonth").equalTo(ymKey)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if (!type.equals(currentDataType)) return;
                            buildAndRenderFromSnapshot(snapshot, type);
                        }
                        @Override public void onCancelled(@NonNull DatabaseError error) {
                            toastFail(type);
                        }
                    });
        }
    }

    private void buildAndRenderFromSnapshot(DataSnapshot snapshot, String type) {
        Map<String, Long> grouped = new HashMap<>();
        long total = 0L;

        for (DataSnapshot s : snapshot.getChildren()) {
            Data d = s.getValue(Data.class);
            if (d == null) continue;
            long amount = d.getAmount();
            String category = d.getType();
            total += amount;
            grouped.put(category, grouped.getOrDefault(category, 0L) + amount);
        }

        List<Map.Entry<String, Long>> sorted = new ArrayList<>(grouped.entrySet());
        Collections.sort(sorted, (a, b) -> b.getValue().compareTo(a.getValue()));

        List<PieEntry> entries = new ArrayList<>();
        long others = 0L;
        for (int i = 0; i < sorted.size(); i++) {
            Map.Entry<String, Long> e = sorted.get(i);
            if (i < 5) {
                entries.add(new PieEntry(e.getValue().floatValue(), e.getKey()));
            } else {
                others += e.getValue();
            }
        }
        if (others > 0) entries.add(new PieEntry((float) others, "Other"));

        updatePieChart(entries, total, type);
    }

    private void toastFail(String type) {
        if (getActivity() != null) {
            Toast.makeText(getActivity(),
                    "Failed to load " + type.toLowerCase(Locale.US) + " data.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void updatePieChart(List<PieEntry> entries, long totalAmount, String type) {
        View root = getView();
        if (root != null) {
            LinearLayout legend = root.findViewById(R.id.legendContainer);
            if (legend != null) legend.removeAllViews();
        }

        if (entries == null || entries.isEmpty()) {
            showEmptyState(type);
            return;
        }

        List<Integer> colors = new ArrayList<>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            String label = entries.get(i).getLabel();
            colors.add("Other".equalsIgnoreCase(label) ? OTHER_COLOR : colorForRank(i));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTypeface(Typeface.DEFAULT_BOLD);

        pieChart.setUsePercentValues(true);
        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(pieChart));
        pieChart.setData(data);

        setCenterText(totalAmount, type);
        pieChart.invalidate();

        buildLegend(entries, totalAmount, colors);
    }

    private void showEmptyState(String type) {
        pieChart.clear();
        String periodText = "Overall".equals(selectedPeriod) ? "" : " for " + selectedPeriod;
        pieChart.setCenterText("No " + type.toLowerCase(Locale.US) + "\ndata" + periodText);

        View root = getView();
        if (root != null) {
            LinearLayout legend = root.findViewById(R.id.legendContainer);
            if (legend != null) {
                legend.removeAllViews();
                TextView emptyText = new TextView(requireContext());
                emptyText.setText("Add some " + type.toLowerCase(Locale.US) + " entries to see the breakdown");
                emptyText.setTextSize(16f);
                emptyText.setTextColor(Color.GRAY);
                emptyText.setPadding(16, 32, 16, 32);
                emptyText.setGravity(android.view.Gravity.CENTER);
                legend.addView(emptyText);
            }
        }
        pieChart.invalidate();
    }

    private void buildLegend(List<PieEntry> entries, long total, List<Integer> colors) {
        View root = getView();
        if (root == null) return;
        LinearLayout legend = root.findViewById(R.id.legendContainer);
        if (legend == null) return;
        legend.removeAllViews();

        NumberFormat cf = NumberFormat.getCurrencyInstance();
        cf.setMaximumFractionDigits(0);
        cf.setMinimumFractionDigits(0);

        for (int i = 0; i < entries.size(); i++) {
            PieEntry e = entries.get(i);
            float v = e.getValue();
            String label = e.getLabel();
            float percent = (total == 0) ? 0f : (v * 100f / (float) total);

            TextView tv = new TextView(requireContext());
            tv.setText(label + " — " + cf.format((long) v) + " (" + String.format(Locale.US, "%.1f%%", percent) + ")");
            tv.setTextSize(14f);
            tv.setPadding(8, 8, 8, 8);
            tv.setTextColor(Color.DKGRAY);

            int color = colors.get(i);
            Drawable dot = new ColorDrawable(color);
            int size = (int) (12 * getResources().getDisplayMetrics().density);
            dot.setBounds(0, 0, size, size);
            tv.setCompoundDrawables(dot, null, null, null);
            tv.setCompoundDrawablePadding((int) (8 * getResources().getDisplayMetrics().density));

            legend.addView(tv);
        }
    }
}
