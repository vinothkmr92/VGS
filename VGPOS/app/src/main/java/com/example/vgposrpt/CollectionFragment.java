package com.example.vgposrpt;

import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.icu.text.NumberFormat;
import android.os.AsyncTask;
import android.os.Bundle;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;


public class CollectionFragment extends Fragment implements View.OnClickListener {


    TextView searchCustomer;
    TextView pendingAmtView;
    private Button btnPay;
    Dialog dialog;
    Double outAmount;
    LinearLayout histLayout;
    public static CollectionFragment collectionFragmentInstance;

    public static CollectionFragment getInstance(){
        return collectionFragmentInstance;
    }
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                         Bundle savedInstanceState) {
        Context cn = getContext();
        View view = inflater.inflate(R.layout.fragment_collection, container, false);
        try{
            searchCustomer = view.findViewById(R.id.collectionMember);
            pendingAmtView = view.findViewById(R.id.outAmt);
            btnPay = view.findViewById(R.id.btnPay);
            histLayout = view.findViewById(R.id.viewHist);
            collectionFragmentInstance = this;
            btnPay.setOnClickListener(this);
            searchCustomer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Initialize dialog
                    dialog=new Dialog(CollectionFragment.getInstance().getContext());

                    // set custom dialog
                    dialog.setContentView(R.layout.dialog_searchable_spinner);

                    // set custom height and width
                    dialog.getWindow().setLayout(ViewGroup.LayoutParams.FILL_PARENT,ViewGroup.LayoutParams.FILL_PARENT);

                    // set transparent background
                    dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

                    // show dialog
                    dialog.show();

                    // Initialize and assign variable
                    EditText editText=dialog.findViewById(R.id.edit_text);
                    ListView listView=dialog.findViewById(R.id.list_view);

                    // Initialize array adapter
                    ArrayAdapter<Customer> adapter=new ArrayAdapter<>(CollectionFragment.getInstance().getContext(), android.R.layout.simple_list_item_1,CommonUtil.customers);

                    // set adapter
                    listView.setAdapter(adapter);
                    editText.addTextChangedListener(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {
                            adapter.getFilter().filter(s);
                        }

                        @Override
                        public void afterTextChanged(Editable s) {

                        }
                    });

                    listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                        @Override
                        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                            // when item selected from list
                            // set selected item on textView
                            searchCustomer.setText(adapter.getItem(position).toString());
                            String member = searchCustomer.getText().toString();
                            if(!member.isEmpty()){
                                String[] mc = member.split("-");
                                int mid = GetMemberID(mc[0],mc[1]);
                                new GetOutStandingAmt().execute(mid);
                            }
                            // Dismiss dialog
                            dialog.dismiss();
                        }
                    });
                }
            });
            new LoadCustomers().execute();
        }
        catch (Exception e){
            SnackbarHelper.show(
                    getView(),
                    "Error:"+e.getMessage(),
                    SnackbarHelper.Type.ERROR,
                    "Ok",
                    v -> {
                        // Put your retry logic here
                    },
                    null
            );
        }
        return view;

    }

    private Integer GetMemberID(String memberName,String mobileNumber){
        Customer cn = CommonUtil.customers.stream().filter(c->c.MobileNumber.equals(mobileNumber) && c.MemberName.equals(memberName)).findFirst().orElse(null);
        Integer memid = cn!=null ? cn.MemberID:0;
        return memid;
    }

    public void getPaymentInfo(Integer memberID,String paymentMode,double amount){
        try{
            if(amount>0){
                MemberPayment mp = new MemberPayment();
                mp.MemberID = memberID;
                mp.PaymentMode = paymentMode;
                mp.AmountPaid = amount;
                mp.BranchCode = CommonUtil.defBranch;
                new MakePayment().execute(mp);
            }
            else{
                SnackbarHelper.show(
                        getView(),
                        "Please enter valid amount to Pay.",
                        SnackbarHelper.Type.WARNING,
                        "Ok",
                        v -> {
                            // Put your retry logic here
                        },null
                );
            }

        }
        catch (Exception e){
            SnackbarHelper.show(
                    getView(),
                    "Error:"+e.getMessage(),
                    SnackbarHelper.Type.ERROR,
                    "Ok",
                    v -> {
                        // Put your retry logic here
                    },null
            );
        }
    }
    @Override
    public void onClick(View view) {
         switch (view.getId()){

             case R.id.btnPay:
                 String member = searchCustomer.getText().toString();
                 int mid = 0;
                 if(!member.isEmpty()){
                     String[] mc = member.split("-");
                     mid = GetMemberID(mc[0],mc[1]);
                 }
                 if(mid==0){
                     SnackbarHelper.show(
                             getView(),
                             "No valid member selected. please select valid member.",
                             SnackbarHelper.Type.WARNING,
                             "Ok",
                             v -> {
                                 // Put your retry logic here
                             },null
                     );
                     return;
                 }
                 if(outAmount==0){
                     SnackbarHelper.show(
                             getView(),
                             "No Outstanding amount to Pay.",
                             SnackbarHelper.Type.WARNING,
                             "Ok",
                             v -> {
                                 // Put your retry logic here
                             },null
                     );
                     return;
                 }
                 try {
                     GetPaymentDetails getPayment = new GetPaymentDetails();
                     getPayment.memID = mid;
                     getPayment.outStanding = outAmount;
                     getPayment.show(getChildFragmentManager(),"Payment Details");
                 }catch (Exception ex){
                     SnackbarHelper.show(
                             getView(),
                             "Error:"+ex.getMessage(),
                             SnackbarHelper.Type.ERROR,
                             "Ok",
                             v -> {
                                 // Put your retry logic here
                             },null
                     );
                 }

         }
    }
    private void addHistoryCard(MemberPayment payment){
        View view = getLayoutInflater().inflate(R.layout.cart_payments,null);
        TextView paymentDate = view.findViewById(R.id.paidDate);
        TextView paymentMode = view.findViewById(R.id.paymentMode);
        TextView paidAmt = view.findViewById(R.id.paidAmt);
        SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy hh:mm aaa",Locale.getDefault());
        paymentDate.setText(format.format(payment.PaymentDate));
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        String moneyString = formatter.format(payment.AmountPaid).replace(symbol,symbol+" ");
        paidAmt.setText(moneyString);
        paymentMode.setText(payment.PaymentMode);
        int cashColor = ContextCompat.getColor(getContext(), R.color.DarkGreen);
        int cardColor = ContextCompat.getColor(getContext(), R.color.MediumVioletRed);
        int upiColor = ContextCompat.getColor(getContext(), R.color.DarkOrange);
        paymentMode.setTextColor(payment.PaymentMode.equals("CASH")?cashColor:payment.PaymentMode.equals("CARD")?cardColor:upiColor);
        histLayout.addView(view);
    }
    public void LoadHistoryViews(ArrayList<MemberPayment> payments){
        try{
            histLayout.removeAllViews();
            TextView textView = new TextView(getContext());
            textView.setText("PAYMENTS HISTORY");
            textView.setTextSize(25f);
            textView.setTextColor(Color.BLUE);
            textView.setTypeface(textView.getTypeface(), Typeface.BOLD);
            textView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 8, 0, 8); // left, top, right, bottom in pixels
            textView.setLayoutParams(params);
            histLayout.addView(textView);
            for (MemberPayment mp:
                 payments) {
                addHistoryCard(mp);
            }
        }
        catch (Exception ex){
            SnackbarHelper.show(
                    getView(),
                    "Error:"+ex.getMessage(),
                    SnackbarHelper.Type.ERROR,
                    "Ok",
                    v -> {
                        // Put your retry logic here
                    },null
            );
        }
    }

    public class GetOutStandingAmt extends AsyncTask<Integer,String,Double> {
        Boolean isSuccess = false;
        String error = "";
        private final ProgressDialog dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
        ArrayList<MemberPayment> paymentsHist = new ArrayList<>();
        @Override
        protected void onPreExecute() {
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
        protected void onPostExecute(Double outAmt) {
            if(isSuccess){
                NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                formatter.setMaximumFractionDigits(2);
                String symbol = formatter.getCurrency().getSymbol();
                pendingAmtView.setText(formatter.format(outAmt).replace(symbol,symbol+" "));
                outAmount = outAmt;
                btnPay.setVisibility(outAmt>0?View.VISIBLE:View.GONE);
                LoadHistoryViews(paymentsHist);
            }
            else {
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(!error.isEmpty()){
                    SnackbarHelper.show(
                            getView(),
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
        public ArrayList<MemberPayment> GetPayments(Integer memberID){
            ArrayList<MemberPayment> mpls = new ArrayList<>();
            try{
                String query = String.format("SELECT DATETRUNC(MINUTE, payment_date) AS PaymentDate,SUM(amount) AS TotalAmount,MAX(payment_mode) AS PaymentMode,MAX(RECEIVED_BY) AS RECEIVEDBY FROM  Members_PaymentDetails where member_id=%d GROUP BY DATETRUNC(MINUTE, payment_date) ORDER BY PaymentDate desc;",memberID);
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery(query);
                while (rs.next()){
                    MemberPayment mp = new MemberPayment();
                    mp.MemberID = memberID;
                    mp.AmountPaid = rs.getDouble("TotalAmount");
                    mp.PaymentMode = rs.getString("PaymentMode");
                    mp.PaymentDate = rs.getTimestamp("PaymentDate");
                    mp.ReceivedBy = rs.getString("RECEIVEDBY");
                    mpls.add(mp);
                }
                rs.close();
                stmt.close();
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return mpls;
        }
        @Override
        protected Double doInBackground(Integer... params) {
            Double outAmt = 0d;
            try {
                if (con == null) {
                    error = "Database Connection Failed";
                } else {
                    String query = String.format("SELECT PENDING_AMT FROM MEMBERS WHERE MEMBER_ID=%d",params[0]);
                    Statement stmt = con.createStatement();
                    ResultSet rs = stmt.executeQuery(query);
                    if(rs.next()){
                        outAmt = rs.getDouble("PENDING_AMT");
                    }
                    rs.close();
                    paymentsHist = GetPayments(params[0]);
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return outAmt;
        }
    }
    public class LoadCustomers extends AsyncTask<String,String,String>
    {
        String z = "";
        Boolean isSuccess = false;
        private final ProgressDialog _dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);

        @Override
        protected void onPreExecute() {
            _dialog.setCanceledOnTouchOutside(false);
            _dialog.setCancelable(false);
            _dialog.setMessage("Connecting to Server..");
            _dialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(String r) {
            if(_dialog.isShowing()){
                _dialog.hide();
            }
            searchCustomer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Initialize dialog
                    dialog=new Dialog(CollectionFragment.getInstance().getContext());

                    // set custom dialog
                    dialog.setContentView(R.layout.dialog_searchable_spinner);

                    // set custom height and width
                    dialog.getWindow().setLayout(ViewGroup.LayoutParams.FILL_PARENT,ViewGroup.LayoutParams.FILL_PARENT);

                    // set transparent background
                    dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

                    // show dialog
                    dialog.show();

                    // Initialize and assign variable
                    EditText editText=dialog.findViewById(R.id.edit_text);
                    ListView listView=dialog.findViewById(R.id.list_view);

                    // Initialize array adapter
                    ArrayAdapter<Customer> adapter=new ArrayAdapter<>(CollectionFragment.getInstance().getContext(), android.R.layout.simple_list_item_1,CommonUtil.customers);

                    // set adapter
                    listView.setAdapter(adapter);
                    editText.addTextChangedListener(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {
                            adapter.getFilter().filter(s);
                        }

                        @Override
                        public void afterTextChanged(Editable s) {

                        }
                    });

                    listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                        @Override
                        public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                            // when item selected from list
                            // set selected item on textView
                            searchCustomer.setText(adapter.getItem(position).toString());
                            String member = searchCustomer.getText().toString();
                            if(!member.isEmpty()){
                                String[] mc = member.split("-");
                                int mid = GetMemberID(mc[0],mc[1]);
                                new GetOutStandingAmt().execute(mid);
                            }
                            // Dismiss dialog
                            dialog.dismiss();
                        }
                    });
                }
            });
            //LoadHome();
        }

        @Override
        protected String doInBackground(String... params) {
            try {
                ConnectionClass connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
                Connection con = connectionClass.CONN();
                if (con == null) {
                    z = "Error in connection with SQL server";
                } else {
                    Statement stmt = con.createStatement();
                    String customerQuery = "SELECT FIRSTNAME,MOBILE_NUMBER,MEMBER_ID FROM MEMBERS";
                    ResultSet cq = stmt.executeQuery(customerQuery);
                    ArrayList<Customer> customers = new ArrayList<>();
                    while (cq.next()){
                        Customer customer = new Customer();
                        customer.MemberID = cq.getInt("MEMBER_ID");
                        customer.MemberName = cq.getString("FIRSTNAME");
                        customer.MobileNumber = cq.getString("MOBILE_NUMBER");
                        customers.add(customer);
                    }
                    CommonUtil.customers = customers;
                    cq.close();
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                z = "Exceptions";
            }
            return z;
        }
    }
    public class MakePayment extends AsyncTask<MemberPayment,String,String>
    {
        String z = "";
        Boolean isSuccess = false;
        private final ProgressDialog _dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
        Integer memID = 0;
        @Override
        protected void onPreExecute() {
            connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
            con = connectionClass.CONN();
            _dialog.setCanceledOnTouchOutside(false);
            _dialog.setCancelable(false);
            _dialog.setMessage("Connecting to Server..");
            _dialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(String r) {
            if(_dialog.isShowing()){
                _dialog.hide();
            }
            if(!r.isEmpty()){
                SnackbarHelper.show(
                        getView(),
                        r,
                        SnackbarHelper.Type.ERROR,
                        "OK",
                        v -> {
                            // Put your retry logic here
                        },null
                );
            }
            else{
                Snackbar.make(getView(),"Payment Details Updated Successfully",Snackbar.LENGTH_LONG).setAction("Ok", new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        //
                    }
                }).show();
                new GetOutStandingAmt().execute(memID);
            }
            //LoadHome();
        }

        private List<PendingSaleDetails> GetPendingSale(Integer memID,Integer branchCode){
            List<PendingSaleDetails> pendingSales = new ArrayList<>();
            try{
                Statement stmt = con.createStatement();
                String customerQuery = "SELECT BRANCH_CODE,BILL_NO,BILL_DATE,Counter_ID,(ROUND((BILL_AMMOUNT-(Bill_Ammount*(Discount/100))),0) - (CASH_RECEIVED+CARD_RECEIVED+POINTS_AMOUNT+SaleReturn_Amount+Coupon_Received)) AS PENDING_AMT FROM SALE  WHERE BILL_STATUS='CLOSE' AND MEMBER_ID="+memID+" AND (ROUND((BILL_AMMOUNT-(Bill_Ammount*(Discount/100))),0) - (CASH_RECEIVED+CARD_RECEIVED+POINTS_AMOUNT+SaleReturn_Amount+Coupon_Received)) > 0 AND BRANCH_CODE="+branchCode+"  ORDER BY BILL_DATE";
                ResultSet cq = stmt.executeQuery(customerQuery);
                while (cq.next()){
                    PendingSaleDetails psd = new PendingSaleDetails();
                    psd.BranchCode = cq.getInt(1);
                    psd.Bill_No = cq.getInt(2);
                    psd.Bill_Date = cq.getDate(3);
                    psd.Counter_ID = cq.getString(4);
                    psd.Pending_Amt = cq.getDouble(5);
                    pendingSales.add(psd);
                }
                cq.close();
                stmt.close();
            }
            catch (Exception ex){
                isSuccess = false;
                z = "Exceptions"+ex.getMessage();
            }
            return  pendingSales;
        }
        private Integer GetLastPaymentID(){
            Integer paymentID=0;
            try{
                Statement stmt = con.createStatement();
                String query = "SELECT MAX(PAYMENT_ID) FROM Members_PaymentDetails";
                ResultSet rs = stmt.executeQuery(query);
                while (rs.next()){
                    paymentID = rs.getInt(1);
                }
                rs.close();
                stmt.close();
            }
            catch (Exception ex){
                isSuccess = false;
                z = "Exceptions"+ex.getMessage();
            }
            paymentID+=1;
            return paymentID;
        }
        private void UpdateSalePayment(int BillNo, Date billDate,String counterID,double cashAmt,double cardAmt,double upiAmt,int memID,int branchCode){
            try{
                Statement stm = con.createStatement();
                SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");
                String formattedDate = formatter.format(billDate);
                String query = "UPDATE SALE SET COUPON_RECEIVED=COUPON_RECEIVED+"+upiAmt+",BILL_STATUS='CLOSE',CASH_RECEIVED=CASH_RECEIVED+"+cashAmt+",CARD_RECEIVED=CARD_RECEIVED+"+cardAmt+" WHERE BRANCH_CODE="+branchCode+" AND BILL_NO="+BillNo+" AND CAST(BILL_DATE AS DATE)='"+formattedDate+"' AND COUNTER_ID='"+counterID+"' AND MEMBER_ID="+memID;
                stm.execute(query);
                stm.close();
            }
            catch (Exception ex){
                isSuccess = false;
                z = "Exceptions"+ex.getMessage();
            }
        }
        private boolean UpdateMemberPayment(MemberPayment mp){
            boolean updated = false;
            try{
                Statement stmt = con.createStatement();
                SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                String billDate = formatter.format(mp.BillDate);
                String paymentDate = formatter.format(mp.PaymentDate);
                String query = "INSERT INTO MEMBERS_PAYMENTDETAILS (PAYMENT_ID,BILL_NO,BILL_DATE,COUNTER_ID,MEMBER_ID,PAYMENT_DATE,AMOUNT,PAYMENT_MODE,RECEIVED_BY,UPDATED_USER,BRANCH_CODE) VALUES ("+mp.PaymentID+","+mp.BillNo+",'"+billDate+"','"+mp.CounterID+"',"+mp.MemberID+",'"+paymentDate+"',"+mp.AmountPaid+",'"+mp.PaymentMode+"','"+mp.ReceivedBy+"','"+mp.ReceivedBy+"',"+mp.BranchCode+")";
                stmt.execute(query);
                updated = stmt.getUpdateCount()>0;
                stmt.close();
                if(updated){
                    double cashAmt = 0;
                    double cardAmt = 0;
                    double upiAmt = 0;
                    switch (mp.PaymentMode){
                        case "CASH":
                            cashAmt = mp.AmountPaid;
                            break;
                        case "CARD":
                            cardAmt = mp.AmountPaid;
                            break;
                        case "UPI":
                            upiAmt = mp.AmountPaid;
                            break;
                    }
                    UpdateSalePayment(mp.BillNo,mp.BillDate,mp.CounterID,cashAmt,cardAmt,upiAmt,mp.MemberID,mp.BranchCode);
                }
            }
            catch (Exception ex){
                isSuccess = false;
                z = "Exceptions"+ex.getMessage();
            }
            return updated;
        }

        @Override
        protected String doInBackground(MemberPayment... params) {
            try {

                if (con == null) {
                    z = "Error in connection with SQL server";
                } else {
                    MemberPayment mp = params[0];
                    memID = mp.MemberID;
                    List<PendingSaleDetails> psdList = GetPendingSale(mp.MemberID,mp.BranchCode);
                    double currentExcesAmt = mp.AmountPaid;
                    Date paymentDt = new Date();
                    for(int i=0;i<psdList.size();i++){
                        PendingSaleDetails psd = psdList.get(i);
                        if(currentExcesAmt>0){
                            double amtPaying = currentExcesAmt>psd.Pending_Amt ? psd.Pending_Amt:currentExcesAmt;
                            currentExcesAmt-=amtPaying;
                            MemberPayment m = new MemberPayment();
                            m.MemberID = mp.MemberID;
                            m.PaymentMode = mp.PaymentMode;
                            m.PaymentID = GetLastPaymentID();
                            m.BranchCode = psd.BranchCode;
                            m.ReceivedBy = CommonUtil.loggedinUser;
                            m.AmountPaid = amtPaying;
                            m.CounterID = psd.Counter_ID;
                            m.BillNo = psd.Bill_No;
                            m.BillDate = psd.Bill_Date;
                            m.PaymentDate = paymentDt;
                            isSuccess = UpdateMemberPayment(m);
                            Statement stm = con.createStatement();
                            stm.execute("UPDATE Members SET PENDING_AMT = P.BAL FROM (SELECT MEMBER_ID,ROUND(SUM(BILL_AMMOUNT-(BILL_AMMOUNT*(DISCOUNT/100))) -(SUM(CASH_RECEIVED)+SUM(CARD_RECEIVED)+SUM(COUPON_RECEIVED)+SUM(POINTS_AMOUNT)+SUM(SaleReturn_Amount)),2) BAL FROM SALE WHERE BILL_STATUS='CLOSE'  GROUP BY Member_ID) as P where p.Member_ID = Members.Member_ID");
                            stm.close();
                            if(!isSuccess){
                                z = "Some issue in updating payment details. please contact software support.";
                                break;
                            }
                        }
                        else {
                            break;
                        }
                    }
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                z = "Exceptions"+ex.getMessage();
            }
            return z;
        }
    }
}