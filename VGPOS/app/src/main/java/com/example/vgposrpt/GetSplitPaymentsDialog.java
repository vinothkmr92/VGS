package com.example.vgposrpt;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.text.NumberFormat;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.Locale;

public class GetSplitPaymentsDialog extends DialogFragment {
    EditText cashAmt;
    EditText cardAmt;
    EditText upiAmt;
    TextView billAmt;
    Button btnPay;
    MaterialButton btnCredit;
    public double BillAmount;
    Switch splitPayments;
    Switch printYerorNo;
    LinearLayout layoutA;
    LinearLayout layoutB;
    ImageButton btnCash;
    ImageButton btnCard;
    ImageButton btnUpi;
    Integer memID;
    //private PaymentDialogListener listener;
    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View view = inflater.inflate(R.layout.getsplitpayments,null);
        TextView titleview = new TextView(getActivity());
        titleview.setText("PAYMENT DETAILS");
        titleview.setBackgroundColor(ResourcesCompat.getColor(getResources(), R.color.SeaGreen, null));
        titleview.setPadding(10, 10, 10, 10);
        titleview.setGravity(Gravity.CENTER);
        titleview.setTextColor(Color.WHITE);
        titleview.setTypeface(titleview.getTypeface(), Typeface.BOLD);
        titleview.setTextSize(35);
        builder.setView(view)
                .setCustomTitle(titleview);
        cashAmt = view.findViewById(R.id.splitpaymentCashAmt);
        cardAmt = view.findViewById(R.id.splitpaymentCardAmt);
        upiAmt = view.findViewById(R.id.splitpaymentUPIAmt);
        cashAmt.setFilters(new InputFilter[]{new DecimalDigitsInputFilter(10, 2)});
        cardAmt.setFilters(new InputFilter[]{new DecimalDigitsInputFilter(10, 2)});
        upiAmt.setFilters(new InputFilter[]{new DecimalDigitsInputFilter(10, 2)});
        billAmt = view.findViewById(R.id.splitpaymentbillamt);
        btnPay = view.findViewById(R.id.splitpaymentPayBtn);
        splitPayments = view.findViewById(R.id.switchSplitPayments);
        printYerorNo = view.findViewById(R.id.printorno);
        btnCredit = view.findViewById(R.id.btnCredit);
        btnCredit.setVisibility(memID>0 ? View.VISIBLE:View.GONE);
        boolean print = !CommonUtil.PrintOption.equalsIgnoreCase("NONE");
        printYerorNo.setChecked(print);
        printYerorNo.setEnabled(!CommonUtil.PrintOption.equalsIgnoreCase("NONE"));
        layoutA = view.findViewById(R.id.layoutA);
        layoutB = view.findViewById(R.id.layoutB);
        layoutB.setVisibility(View.GONE);
        splitPayments.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton compoundButton, boolean b) {
                layoutA.setVisibility(b?View.GONE:View.VISIBLE);
                layoutB.setVisibility(b?View.VISIBLE:View.GONE);
            }
        });
        btnCash = view.findViewById(R.id.btnCash);
        btnCard = view.findViewById(R.id.btnCard);
        btnUpi = view.findViewById(R.id.btnUpi);
        btnCash.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                CommonUtil.print = printYerorNo.isChecked();
                if(CommonUtil.isMobileDevice){
                    QuickSaleFragment dn = (QuickSaleFragment)getParentFragment();
                    dn.getPaymentMode("CASH");
                }
                else {
                    SaleFragment dn = (SaleFragment)getParentFragment();
                    dn.getPaymentMode("CASH");
                }
                //listener.getPaymentMode("CASH");
            }
        });
        btnCredit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dismiss();
                CommonUtil.print = printYerorNo.isChecked();
                if(CommonUtil.isMobileDevice){
                    QuickSaleFragment dn = (QuickSaleFragment)getParentFragment();
                    dn.getPaymentMode("CREDIT");
                }
                else {
                    SaleFragment dn = (SaleFragment)getParentFragment();
                    dn.getPaymentMode("CREDIT");
                }
            }
        });
        btnCard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                CommonUtil.print = printYerorNo.isChecked();
                if(CommonUtil.isMobileDevice){
                    QuickSaleFragment dn = (QuickSaleFragment)getParentFragment();
                    dn.getPaymentMode("CARD");
                }
                else {
                    SaleFragment dn = (SaleFragment)getParentFragment();
                    dn.getPaymentMode("CARD");
                }
                //listener.getPaymentMode("CARD");
            }
        });
        btnUpi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
                CommonUtil.print = printYerorNo.isChecked();
                if(CommonUtil.isMobileDevice){
                    QuickSaleFragment dn = (QuickSaleFragment)getParentFragment();
                    dn.getPaymentMode("UPI");
                }
                else {
                    SaleFragment dn = (SaleFragment)getParentFragment();
                    dn.getPaymentMode("UPI");
                }
                //listener.getPaymentMode("UPI");
            }
        });
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        billAmt.setText(formatter.format(BillAmount).replace(symbol,symbol+" "));
        btnPay.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View v) {
                CommonUtil.print = printYerorNo.isChecked();
                String casAmtStr = cashAmt.getText().toString();
                String cardAmtStr = cardAmt.getText().toString();
                String upiAmtStr = upiAmt.getText().toString();
                Double cashAmtI =casAmtStr.isEmpty() ? 0d: Double.valueOf(casAmtStr);
                Double cardAmtI =cardAmtStr.isEmpty()?0d: Double.valueOf(cardAmtStr);
                Double upiAmtI =upiAmtStr.isEmpty()?0d: Double.valueOf(upiAmtStr);
                Double totalReceived = cashAmtI+cardAmtI+upiAmtI;
                if(totalReceived.equals(BillAmount)){
                    dismiss();
                    if(CommonUtil.isMobileDevice){
                        QuickSaleFragment dn = (QuickSaleFragment)getParentFragment();
                        dn.getSplitPayments(cashAmtI,cardAmtI,upiAmtI);
                    }
                    else {
                        SaleFragment dn = (SaleFragment)getParentFragment();
                        dn.getSplitPayments(cashAmtI,cardAmtI,upiAmtI);
                    }
                }
                else {
                    showCustomDialog("Warning","Amounts Received Should be Equal to Bill Amount.");
                }
                //listener.getPaymentMode("CASH");
            }
        });
        Dialog dialog = builder.create();
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        return dialog;
    }
    public void showCustomDialog(String title,String Message) {
        new MaterialAlertDialogBuilder(getContext())
                .setTitle(title)
                .setMessage(Message)
                .setCancelable(false)
                .setPositiveButton("Ok", (dialog, which) -> {
                    // Positive action
                })
                .show();
    }
}

