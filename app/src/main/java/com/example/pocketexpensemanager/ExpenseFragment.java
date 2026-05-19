package com.example.pocketexpensemanager;

import android.app.AlertDialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.example.pocketexpensemanager.Model.Data;
import com.firebase.ui.database.FirebaseRecyclerAdapter;
import com.firebase.ui.database.FirebaseRecyclerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;

public class ExpenseFragment extends Fragment {

    private FirebaseAuth mAuth;
    private DatabaseReference mExpenseDatabase;
    private RecyclerView recyclerView;
    private FirebaseRecyclerAdapter<Data, MyExViewHolder> adapter;
    private TextView ExpenseTotalSum;
    private EditText edtAmount;
    private Spinner spinnerType;
    private EditText edtNote;
    private Button btnUpdate;
    private Button btnDelete;
    private String type;
    private String note;
    private long amount;
    private String post_key;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View myview = inflater.inflate(R.layout.fragment_expense, container, false);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser mUser = mAuth.getCurrentUser();
        if (mUser == null) {
            requireActivity().finish();
            return myview;
        }
        String uid = mUser.getUid();


        mExpenseDatabase = FirebaseDatabase.getInstance("https://pocket-expense-manager-9b5a9-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference().child("ExpenseData").child(uid);

        ExpenseTotalSum = myview.findViewById(R.id.expense_text_result);

        recyclerView = myview.findViewById(R.id.recycler_id_expense);

        LinearLayoutManager layoutManager = new LinearLayoutManager(getActivity());
        layoutManager.setReverseLayout(true);
        layoutManager.setStackFromEnd(true);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(layoutManager);

        mExpenseDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long totalValue = 0L;
                for (DataSnapshot mysnapshot : snapshot.getChildren()) {
                    Data data = mysnapshot.getValue(Data.class);
                    if (data == null) continue;
                    totalValue += data.getAmount();
                }

                NumberFormat currencyFormat = NumberFormat.getCurrencyInstance();
                String formatted = currencyFormat.format(totalValue);
                ExpenseTotalSum.setText(formatted);

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        return myview;
    }

    @Override
    public void onStart() {
        super.onStart();

        FirebaseRecyclerOptions<Data> options = new FirebaseRecyclerOptions.Builder<Data>()
                .setQuery(mExpenseDatabase, Data.class)
                .build();

        adapter = new FirebaseRecyclerAdapter<Data, MyExViewHolder>(options) {

            @NonNull
            @Override
            public MyExViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.expense_recycler_data, parent, false);
                return new MyExViewHolder(view);
            }

            @Override
            protected void onBindViewHolder(@NonNull MyExViewHolder holder, int position, @NonNull Data model) {
                holder.setAmount(model.getAmount());
                holder.setType(model.getType());
                holder.setNote(model.getNote());
                holder.setDate(model.getDate());

                holder.mView.setOnClickListener(v -> {
                    int pos = holder.getAdapterPosition();
                    if (pos == RecyclerView.NO_POSITION) return;

                    String key = getRef(pos).getKey();
                    if (key == null) return;

                    post_key = key;
                    type  = model.getType();
                    note  = model.getNote();
                    amount = model.getAmount();

                    updateDataItem();
                });
            }

        };

        recyclerView.setAdapter(adapter);
        adapter.startListening();
    }

    @Override
    public void onStop() {
        super.onStop();
        if (adapter != null) {
            adapter.stopListening();
        }
    }

    private void updateDataItem() {
        AlertDialog.Builder mydialog = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = LayoutInflater.from(getActivity());
        View myview = inflater.inflate(R.layout.update_data_item, null);
        mydialog.setView(myview);

        edtAmount = myview.findViewById(R.id.edt_amount);
        spinnerType = myview.findViewById(R.id.spinner_type);
        edtNote = myview.findViewById(R.id.edt_note);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                getActivity(),
                R.array.expense_types,
                android.R.layout.simple_spinner_item
        );

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(adapter);

        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(getResources().getColor(R.color.black));
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });


        spinnerType.setSelection(adapter.getPosition(type));

        edtNote.setText(note);
        edtNote.setSelection(note.length());

        edtAmount.setText(String.valueOf(amount));
        edtAmount.setSelection(String.valueOf(amount).length());

        btnUpdate = myview.findViewById(R.id.btn_update);
        btnDelete = myview.findViewById(R.id.btn_delete);

        AlertDialog dialog = mydialog.create();

        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String mdamount = edtAmount.getText().toString().trim();
                type = spinnerType.getSelectedItem().toString().trim();
                note = edtNote.getText().toString().trim();

                long myAmount;
                try {
                    myAmount = Long.parseLong(mdamount);
                } catch (NumberFormatException e) {
                    edtAmount.setError("Invalid amount");
                    return;
                }

                mExpenseDatabase.child(post_key).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        if (!dataSnapshot.exists()) {
                            Toast.makeText(getContext(), "Data not found", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        Data existingData = dataSnapshot.getValue(Data.class);
                        if (existingData == null || existingData.getDate()==null) {
                            Toast.makeText(getContext(), "Data read error", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        String mDate = existingData.getDate();

                        Data data = new Data(myAmount, type, note, post_key, mDate);
                        mExpenseDatabase.child(post_key).setValue(data)
                                .addOnCompleteListener(t -> {
                                    if (t.isSuccessful()) {
                                        Toast.makeText(getContext(), "Data Updated", Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    } else {
                                        Toast.makeText(getContext(), "Update failed", Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(getContext(), "Error fetching data", Toast.LENGTH_SHORT).show();
                    }
                });

            }
        });

        btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mExpenseDatabase.child(post_key).removeValue().addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(getContext(), "Data Deleted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Failed to delete data", Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                });
            }
        });

        dialog.show();
    }
}

class MyExViewHolder extends RecyclerView.ViewHolder {

    View mView;

    public MyExViewHolder(@NonNull View itemView) {
        super(itemView);
        mView = itemView;
    }

    void setType(String type) {
        TextView mType = mView.findViewById(R.id.type_txt_expense);
        mType.setText(type);
    }

    void setNote(String note) {
        TextView mNote = mView.findViewById(R.id.note_txt_expense);
        mNote.setText(note);
    }

    void setDate(String date) {
        TextView mDate = mView.findViewById(R.id.date_txt_expense);
        mDate.setText(date);
    }

    void setAmount(long amount) {
        TextView mAmount = mView.findViewById(R.id.amount_txt_expense);
        NumberFormat cf = NumberFormat.getCurrencyInstance();
        cf.setMaximumFractionDigits(0);
        cf.setMinimumFractionDigits(0);
        mAmount.setText(cf.format(amount));
    }
}
