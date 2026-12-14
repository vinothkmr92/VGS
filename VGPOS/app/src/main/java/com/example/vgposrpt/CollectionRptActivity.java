package com.example.vgposrpt;

import android.app.ProgressDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.text.NumberFormat;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class CollectionRptActivity extends AppCompatActivity {

    String selectedUsr;
    Integer selectedBranchCode;
    String fromDt;
    String toDt;
    TextView viewTotal;
    TextView viewUsr;
    LinearLayout viewRptLayout;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_collection_rpt);
        viewTotal = findViewById(R.id.collTotal);
        viewRptLayout = findViewById(R.id.viewcollRpt);
        viewUsr = findViewById(R.id.collusr);
        Intent ind = getIntent();
        if(ind!=null){
            selectedUsr = ind.getStringExtra("USER");
            selectedBranchCode = ind.getIntExtra("BRANCH",1);
            fromDt = ind.getStringExtra("FROM_DT");
            toDt = ind.getStringExtra("TO_DT");
            viewUsr.setText(selectedUsr);
            new GetPaymentReport().execute();
        }
        else {
            showCustomDialog(SnackbarHelper.Type.ERROR,"Unable to Get Intent. Please conact support team.",true);
        }
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
    public void showCustomDialog(SnackbarHelper.Type snackType,String Message,Boolean close) {
        SnackbarHelper.show(
                getWindow().getDecorView().getRootView(),
                Message,
                snackType,
                "OK",
                v -> {
                    // Put your retry logic here
                    finish();
                    System.exit(0);
                },null
        );
    }
    private void addHistoryCard(MemberPayment payment){
        View view = getLayoutInflater().inflate(R.layout.cart_paymentrpt,null);
        TextView paymentDate = view.findViewById(R.id.paidDate);
        TextView paymentMode = view.findViewById(R.id.paymentMode);
        TextView paidAmt = view.findViewById(R.id.paidAmt);
        TextView memName = view.findViewById(R.id.memName);
        memName.setText(payment.MemberName);
        SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy hh:mm aaa",Locale.getDefault());
        paymentDate.setText(format.format(payment.PaymentDate));
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        String moneyString = formatter.format(payment.AmountPaid).replace(symbol,symbol+" ");
        paidAmt.setText(moneyString);
        paymentMode.setText(payment.PaymentMode);
        int cashColor = ContextCompat.getColor(getApplicationContext(), R.color.DarkGreen);
        int cardColor = ContextCompat.getColor(getApplicationContext(), R.color.MediumVioletRed);
        int upiColor = ContextCompat.getColor(getApplicationContext(), R.color.DarkOrange);
        paymentMode.setTextColor(payment.PaymentMode.equals("CASH")?cashColor:payment.PaymentMode.equals("CARD")?cardColor:upiColor);
        viewRptLayout.addView(view);
    }
    public void LoadHistoryViews(ArrayList<MemberPayment> payments){
        try{
            viewRptLayout.removeAllViews();
            for (MemberPayment mp:
                    payments) {
                addHistoryCard(mp);
            }
        }
        catch (Exception ex){
            SnackbarHelper.show(
                    getWindow().getDecorView().getRootView(),
                    "Error:"+ex.getMessage(),
                    SnackbarHelper.Type.ERROR,
                    "Ok",
                    v -> {
                        // Put your retry logic here
                    },null
            );
        }
    }
    public class GetPaymentReport extends AsyncTask<String,String,String> {
        Boolean isSuccess = false;
        String error = "";
        private final ProgressDialog dialog = new ProgressDialog(CollectionRptActivity.this,R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
        ArrayList<MemberPayment> paymentsHist = new ArrayList<>();
        String frmDate = fromDt;
        String toDate = toDt ;
        int branchCode = selectedBranchCode;
        String user = selectedUsr;
        @Override
        protected void onPreExecute() {
            if(frmDate.contains("Sept")){
                frmDate = frmDate.replace("Sept","Sep");
            }
            if(toDate.contains("Sept")){
                toDate = toDate.replace("Sept","Sep");
            }
            connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
            con = connectionClass.CONN();
            dialog.setCanceledOnTouchOutside(false);
            dialog.setCancelable(false);
            dialog.setTitle("Loading");
            dialog.setMessage("Please Wait...");
            dialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(String error) {
            if(isSuccess){
                Double totalAmt = paymentsHist.stream().mapToDouble(c->c.AmountPaid).sum();
                NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                formatter.setMaximumFractionDigits(2);
                String symbol = formatter.getCurrency().getSymbol();
                viewTotal.setText(formatter.format(totalAmt).replace(symbol,symbol+" "));
                LoadHistoryViews(paymentsHist);
            }
            else {
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(!error.isEmpty()){
                    SnackbarHelper.show(
                            getWindow().getDecorView().getRootView(),
                            error,
                            SnackbarHelper.Type.ERROR,
                            "OK",
                            v -> {
                                // Put your retry logic here
                            },null
                    );
                }
            }
            if(dialog.isShowing()){
                dialog.hide();
            }
        }
        @Override
        protected String doInBackground(String... params) {
            try {
                if (con == null) {
                    error = "Database Connection Failed";
                } else {
                    ArrayList<MemberPayment> mpls = new ArrayList<>();
                    String query = String.format("SELECT M.FirstName,MP.*  FROM Members_PaymentDetails MP,Members M WHERE MP.Member_ID = M.MEMBER_ID AND CAST(MP.Payment_Date AS DATE) BETWEEN '%s' AND '%s' AND MP.BRANCH_CODE=%d ",fromDt,toDate,branchCode);
                    if(!selectedUsr.equals("ALL")){
                        query = query+" AND UPPER(MP.UPDATED_USER)='"+user.toUpperCase()+"' ";
                    }
                    query = query+" ORDER BY Payment_Date DESC ";
                    Statement stmt = con.createStatement();
                    ResultSet rs = stmt.executeQuery(query);
                    while (rs.next()){
                        MemberPayment mp = new MemberPayment();
                        mp.MemberID = rs.getInt("MEMBER_ID");
                        mp.AmountPaid = rs.getDouble("AMOUNT");
                        mp.PaymentMode = rs.getString("PAYMENT_MODE");
                        mp.BranchCode = rs.getInt("BRANCH_CODE");
                        mp.PaymentID = rs.getInt("PAYMENT_ID");
                        mp.BillDate = rs.getTimestamp("BILL_DATE");
                        mp.BillNo = rs.getInt("BILL_NO");
                        mp.CounterID = rs.getString("COUNTER_ID");
                        mp.PaymentDate = rs.getTimestamp("PAYMENT_DATE");
                        mp.ReceivedBy = rs.getString("RECEIVED_BY");
                        mp.MemberName = rs.getString("FIRSTNAME");
                        mpls.add(mp);
                    }
                    paymentsHist = mpls;
                    rs.close();
                    stmt.close();
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return error;
        }
    }
}