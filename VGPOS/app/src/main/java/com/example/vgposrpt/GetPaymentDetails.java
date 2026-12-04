package com.example.vgposrpt;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.text.NumberFormat;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDialogFragment;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.radiobutton.MaterialRadioButton;

import java.util.Locale;

public class GetPaymentDetails extends DialogFragment {
    private EditText payingAmt;
    private TextView memView;
    private MaterialRadioButton cashRadioBtn;
    private MaterialRadioButton upiRadioBtn;
    private MaterialRadioButton cardRadioBtn;
    public String memberName;
    public Integer memID;
    public Double outStanding;
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.layout_get_payment,null);
        TextView titleview = new TextView(getActivity());
        titleview.setText("PAYMENT DETAILS");
        titleview.setBackgroundColor(Color.BLUE);
        titleview.setPadding(10, 10, 10, 10);
        titleview.setGravity(Gravity.CENTER);
        titleview.setTextColor(Color.WHITE);
        titleview.setTypeface(titleview.getTypeface(), Typeface.BOLD);
        titleview.setTextSize(20);
        builder.setView(view)
                .setCustomTitle(titleview)
                .setNegativeButton("Cancel", (dialog, which) -> {

                })
                .setPositiveButton("Pay", (dialog, which) -> {
                    String amt = payingAmt.getText().toString();
                    Double amtToPay = convertToDouble(amt);
                    if(amtToPay>0){
                        if(amtToPay<=outStanding){
                            String paymentMode = cashRadioBtn.isChecked() ? "CASH": cardRadioBtn.isChecked()?"CARD": "UPI";
                            CollectionFragment dn = (CollectionFragment)getParentFragment();
                            dn.getPaymentInfo(memID,paymentMode,amtToPay);
                        }
                        else{
                            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                            formatter.setMaximumFractionDigits(2);
                            String symbol = formatter.getCurrency().getSymbol();
                            String sot = formatter.format(outStanding).replace(symbol,symbol+" ");
                            showCustomDialog(SnackbarHelper.Type.WARNING,"Amount should be less than or equal to "+sot);
                        }
                    }
                    else {
                        showCustomDialog(SnackbarHelper.Type.WARNING,"Please enter valid amount to pay");
                    }
                });
        memView = view.findViewById(R.id.memidandno);
        payingAmt = view.findViewById(R.id.paymentAmt);
        payingAmt.setFilters(new InputFilter[]{new DecimalDigitsInputFilter(10, 2)});
        cashRadioBtn = view.findViewById(R.id.cashRadioBtn);
        upiRadioBtn = view.findViewById(R.id.upiRadioBtn);
        cardRadioBtn = view.findViewById(R.id.cardRadioBtn);
        cashRadioBtn.setChecked(true);
        cashRadioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardRadioBtn.setChecked(!cashRadioBtn.isChecked());
                upiRadioBtn.setChecked(!cashRadioBtn.isChecked());
            }
        });
        upiRadioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardRadioBtn.setChecked(!upiRadioBtn.isChecked());
                cashRadioBtn.setChecked(!upiRadioBtn.isChecked());
            }
        });
        cardRadioBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cashRadioBtn.setChecked(!cardRadioBtn.isChecked());
                upiRadioBtn.setChecked(!cardRadioBtn.isChecked());
            }
        });
        memView.setText(memberName);
        payingAmt.requestFocus();
        Dialog dialog = builder.create();
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        Window window = dialog.getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        return dialog;
    }

    private static Double convertToDouble(String textValue) {
        double doubleValue;
        try {
            doubleValue = Double.parseDouble(textValue);
        } catch (Exception e) {
            doubleValue = 0.0;
        }
        return doubleValue;
    }
    public void showCustomDialog(SnackbarHelper.Type snackType,String Message) {
        SnackbarHelper.show(
                getView(),
                Message,
                snackType,
                "OK",
                v -> {
                    // Put your retry logic here
                },null
        );
    }
}
