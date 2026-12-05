package com.example.vgposrpt;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.icu.text.NumberFormat;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;

import org.apache.commons.lang3.StringUtils;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class ViewBillsActivity extends AppCompatActivity implements View.OnClickListener {

    Dialog dialog;
    TextView searchCustomer;
    AutoCompleteTextView autoCompleteTextView;
    TextInputLayout txtBranch;
    TextInputLayout txtUser;
    AutoCompleteTextView autoCompleteUsers;
    TextView frmDateTextView;
    TextView toDateTextView;
    LinearLayout salesRptContainer;
    ScrollView salesrptScrollview;
    private Calendar calendar;
    private int year, month, day;
    DatePickerDialog datePickerDialog;
    DatePickerDialog todatePickerDialog;
    static ViewBillsActivity instance;
    public static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try{
            super.onCreate(savedInstanceState);
            EdgeToEdge.enable(this);
            setContentView(R.layout.activity_view_bills);
            frmDateTextView = findViewById(R.id.viewBillsFrmDate);
            toDateTextView = findViewById(R.id.viewBillsToDate);
            salesRptContainer = findViewById(R.id.viewBillsContainer);
            salesrptScrollview = findViewById(R.id.billsScrollView);
            searchCustomer = findViewById(R.id.viewBillMember);
            txtBranch = findViewById(R.id.br);
            txtUser = findViewById(R.id.viewBillUser);
            txtUser.setEnabled(CommonUtil.loggedinUserRoleID>1);
            txtBranch.setEnabled(CommonUtil.loggedinUserRoleID>1);
            frmDateTextView.setOnClickListener(this);
            toDateTextView.setOnClickListener(this);
            SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault());
            Date date = new Date();
            frmDateTextView.setText(format.format(date));
            toDateTextView.setText(format.format(date));
            if(!CommonUtil.frmDate.isEmpty()){
                frmDateTextView.setText(CommonUtil.frmDate);
            }
            if(!CommonUtil.toDate.isEmpty()){
                toDateTextView.setText(CommonUtil.toDate);
            }
            String defaultUser = "ALL";
            if(CommonUtil.loggedinUserRoleID==1){
                defaultUser = CommonUtil.loggedinUser;
            }
            txtUser.getEditText().setText(defaultUser);
            GetDefaultDate();
            datePickerDialog = new DatePickerDialog(ViewBillsActivity.this,myDateListener,year,month,day);
            todatePickerDialog = new DatePickerDialog(ViewBillsActivity.this,mytoDateListener,year,month,day);
            Branch defaultBranch = CommonUtil.branchList.get(0);
            if(CommonUtil.selectedBarnch!=null){
                defaultBranch = CommonUtil.selectedBarnch;
            }
            else if(CommonUtil.branchList.size()<=2){
                defaultBranch = CommonUtil.branchList.get(1);
            }
            txtBranch.getEditText().setText(defaultBranch.getBranch_Name());
            autoCompleteTextView = findViewById(R.id.viewBillsbranches);
            ArrayAdapter<Branch> adapter = new ArrayAdapter<Branch>(this, com.google.android.material.R.layout.support_simple_spinner_dropdown_item,CommonUtil.branchList);
            autoCompleteTextView.setAdapter(adapter);
            autoCompleteTextView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    //TODO
                    new GetSales().execute("");
                }
            });
            ArrayList<String> userlistforAdaptor = new ArrayList<>();
            userlistforAdaptor.add("ALL");
            userlistforAdaptor.addAll(CommonUtil.users);
            ArrayAdapter<String> useradapter = new ArrayAdapter<>(this,com.google.android.material.R.layout.support_simple_spinner_dropdown_item,userlistforAdaptor);
            autoCompleteUsers = findViewById(R.id.viewBillUsers);
            autoCompleteUsers.setAdapter(useradapter);
            autoCompleteUsers.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    new GetSales().execute("");
                }
            });
            searchCustomer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Initialize dialog
                    dialog=new Dialog(ViewBillsActivity.this);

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
                    ArrayAdapter<Customer> adapter=new ArrayAdapter<>(ViewBillsActivity.this, android.R.layout.simple_list_item_1,CommonUtil.customers);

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
                            // Dismiss dialog
                            dialog.dismiss();
                            new GetSales().execute("");
                        }
                    });
                }
            });
            new GetSales().execute("");
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });
            instance = this;
        }
        catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage(),true);
        }
    }
    private Integer GetMemberID(String memberName,String mobileNumber){
        Customer cn = CommonUtil.customers.stream().filter(c->c.MobileNumber.equals(mobileNumber) && c.MemberName.equals(memberName)).findFirst().orElse(null);
        Integer memid = cn!=null ? cn.MemberID:0;
        return memid;
    }
    public static ViewBillsActivity getInstance(){
        return instance;
    }
    @Override
    public void onClick(View v) {
        switch (v.getId()){
            case R.id.viewBillsFrmDate:
                if(CommonUtil.loggedinUserRoleID>1){
                    datePickerDialog.show();
                }
                break;
            case R.id.viewBillsToDate:
                if(CommonUtil.loggedinUserRoleID>1){
                    todatePickerDialog.show();
                }
                break;
        }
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
    private  void GetDefaultDate(){
        calendar = Calendar.getInstance();
        year = calendar.get(Calendar.YEAR);
        month = calendar.get(Calendar.MONTH);
        day = calendar.get(Calendar.DAY_OF_MONTH);
    }
    private DatePickerDialog.OnDateSetListener mytoDateListener = new
            DatePickerDialog.OnDateSetListener() {
                @Override
                public void onDateSet(DatePicker arg0,
                                      int arg1, int arg2, int arg3) {
                    // TODO Auto-generated method stub
                    // arg1 = year
                    // arg2 = month
                    // arg3 = day
                    SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault());
                    SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault());
                    String monthstr = String.valueOf(arg2+1);
                    monthstr = StringUtils.leftPad(monthstr,2,'0');
                    String dt = StringUtils.leftPad(String.valueOf(arg3),2,'0');
                    StringBuilder sb = new StringBuilder().append(dt).append("/")
                            .append(monthstr).append("/").append(arg1);
                    Date date = null;
                    try {
                        date = df.parse(sb.toString());
                        toDateTextView.setText(format.format(date));
                        new GetSales().execute("");
                    } catch (Exception e) {
                        showCustomDialog(SnackbarHelper.Type.ERROR,"Error"+e.getMessage(),false);
                    }
                }
            };
    private DatePickerDialog.OnDateSetListener myDateListener = new
            DatePickerDialog.OnDateSetListener() {
                @Override
                public void onDateSet(DatePicker arg0,
                                      int arg1, int arg2, int arg3) {
                    // TODO Auto-generated method stub
                    // arg1 = year
                    // arg2 = month
                    // arg3 = day
                    //setDate(arg1, arg2+1, arg3);
                    SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault());
                    SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault());
                    String monthstr = String.valueOf(arg2+1);
                    monthstr = StringUtils.leftPad(monthstr,2,'0');
                    String dt = StringUtils.leftPad(String.valueOf(arg3),2,'0');
                    StringBuilder sb = new StringBuilder().append(dt).append("/")
                            .append(monthstr).append("/").append(arg1);
                    Date date = null;
                    try {
                        date = df.parse(sb.toString());
                        frmDateTextView.setText(format.format(date));
                        new GetSales().execute("");
                    } catch (Exception e) {
                        showCustomDialog(SnackbarHelper.Type.ERROR,"Error"+e.getMessage(),false);
                    }

                }
            };

    public int GetSelectedBranchCode(){
        int branchcode = 0;
        List<Branch> sel =CommonUtil.branchList.stream().filter(u->u.getBranch_Name().equals(autoCompleteTextView.getText().toString())).collect(Collectors.toList());
        if(sel.size()>0){
            branchcode = sel.get(0).getBranch_Code();
        }
        return  branchcode;
    }

    private void addCard(Sale sr){
        View view = getLayoutInflater().inflate(R.layout.cart_bills,null);
        TextView billno = view.findViewById(R.id.billsCard_billNo);
        TextView billDate = view.findViewById(R.id.billsCard_billDate);
        TextView billAmt = view.findViewById(R.id.billsCard_billAmt);
        TextView memName = view.findViewById(R.id.billsCard_memberName);
        boolean print = !CommonUtil.PrintOption.equalsIgnoreCase("NONE");
        Button reprintBtn = view.findViewById(R.id.reprintBill);
        reprintBtn.setTag(sr);
        reprintBtn.setVisibility(print?View.VISIBLE:View.INVISIBLE);
        reprintBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Sale s = (Sale) reprintBtn.getTag();
                try{
                    PrinterUtil printerUtil = new PrinterUtil(ViewBillsActivity.this,null,s.billDetails);
                    printerUtil.activity = instance;
                    printerUtil.isActivity = true;
                    printerUtil.Print();
                }
                catch (Exception ex){
                    showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage(),false);
                }
            }
        });
        billno.setText(String.valueOf(sr.Bill_No));
        SimpleDateFormat format = new SimpleDateFormat("dd-MMM-yyyy hh:mm aaa",Locale.getDefault());
        billDate.setText(format.format(sr.Bill_Date));
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(0);
        String symbol = formatter.getCurrency().getSymbol();
        String moneyString = formatter.format(sr.Bill_Amount).replace(symbol,symbol+" ");
        billAmt.setText(moneyString);
        String me = sr.billDetails.MemberName.isEmpty()?"UNKNOWN":sr.billDetails.MemberName;
        memName.setText(me);
        salesRptContainer.addView(view);
    }
    public void  LoadSalesViews(ArrayList<Sale> sales){
        try{
            salesRptContainer.removeAllViews();
            for(int i=0;i<sales.size();i++){
                Sale sr = sales.get(i);
                addCard(sr);
            }
        }
        catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage(),false);
        }
    }
    public class GetSales extends AsyncTask<String,String, ArrayList<Sale>>
    {
        String frmDate = frmDateTextView.getText().toString();
        String toDate = toDateTextView.getText().toString();
        Integer memberID = 0;
        int branchCode = GetSelectedBranchCode();
        Boolean isSuccess = false;
        String error = "";
        String selectedUser = "ALL";
        ConnectionClass connectionClass = null;
        Connection con = null;
        private final ProgressDialog dialog = new ProgressDialog(ViewBillsActivity.this,R.style.CustomProgressStyle);
        SimpleDateFormat dateFormater = new SimpleDateFormat("dd-MMM-yyyy", Locale.getDefault());
        @Override
        protected void onPreExecute() {
            connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
            con = connectionClass.CONN();
            selectedUser = txtUser.getEditText().getText().toString();
            if(frmDate.contains("Sept")){
                frmDate = frmDate.replace("Sept","Sep");
            }
            if(toDate.contains("Sept")){
                toDate = toDate.replace("Sept","Sep");
            }
            String selectedMember = searchCustomer.getText().toString();
            if(!selectedMember.isEmpty()){
                String[] mc = searchCustomer.getText().toString().split("-");
                memberID= GetMemberID(mc[0],mc[1]);
            }
            dialog.setCanceledOnTouchOutside(false);
            dialog.setCancelable(false);
            dialog.setIcon(R.mipmap.salesreport);
            dialog.setMessage("Loading...");
            dialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(ArrayList<Sale> r) {
            if(!error.isEmpty()){
                if(dialog.isShowing()){
                    dialog.hide();
                }
                showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+error,false);
            }
            else {
                LoadSalesViews(r);
            }
            if(dialog.isShowing()){
                dialog.hide();
            }
        }
        private ArrayList<Product> GetBillProducts(int BillNo,Date billDate,int BranchCode,String counter){
            ArrayList<Product> prlist = new ArrayList<>();
            String bddtae=dateFormater.format(billDate);
            if(bddtae.contains("Sept")){
                bddtae = bddtae.replace("Sept","Sep");
            }
            String query = String.format("SELECT BP.PRODUCT_NAME,BP.PRICE,BP.Quantity,BP.Product_ID,BP.BRANCH_CODE,BP.Batch_No,BP.MRP,BP.SNO FROM BILL_PRODUCTS BP,PRODUCTS P WHERE BP.PRODUCT_ID=P.Product_ID AND BP.BRANCH_CODE=P.BRANCH_CODE AND BP.BILL_NO = %d AND BP.BRANCH_CODE = %d AND BP.COUNTER_ID='%s' AND CAST(BP.BILL_DATE AS DATE)='%s' ORDER BY BP.SNO",BillNo,BranchCode,counter,bddtae);
            try{
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery(query);
                while (rs.next()){
                    Product pr = new Product();
                    pr.setProductName(rs.getString("PRODUCT_NAME"));
                    pr.setPrice(rs.getDouble("PRICE"));
                    pr.setQty(rs.getInt("QUANTITY"));
                    pr.setProductID(rs.getString("PRODUCT_ID"));
                    pr.setBranchCode(rs.getInt("BRANCH_CODE"));
                    pr.setBatchNo(rs.getString("BATCH_NO"));
                    pr.setMRP(rs.getDouble("MRP"));
                    pr.setSNo(rs.getInt("SNO"));
                    prlist.add(pr);
                }
                rs.close();
            }
            catch(Exception ex){
              //
            }

            return prlist;
        }
        private Double GetOutstandingAmt(Integer memberID){
            Double outAmt=0d;
            try{
                String query = String.format("SELECT PENDING_AMT FROM MEMBERS WHERE MEMBER_ID=%d",memberID);
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery(query);
                if(rs.next()){
                    outAmt = rs.getDouble("PENDING_AMT");
                }
                rs.close();
            }
            catch(Exception e){
                Log.e("ERROR",e.getMessage());
            }
            return outAmt;
        }
        @Override
        protected ArrayList<Sale> doInBackground(String... params) {
            ArrayList<Sale> sales = new ArrayList<>();
            try {
                if (con == null) {
                    error = "Database Connection Failed.";
                } else {
                    String query = String.format("SELECT Bill_No,cast(BILL_DATE as datetime) as Bill_Date, BILL_AMMOUNT-(BILL_AMMOUNT*(DISCOUNT/100)) AS AMT,Cash_Received,Card_Received,Coupon_Received,Member_ID,User_Name,Branch_Code,Counter_ID FROM SALE WHERE CAST(BILL_DATE AS DATE) BETWEEN '%s' AND '%s'",frmDate,toDate);
                    if(branchCode>0){
                        query = query+String.format(" AND BRANCH_CODE=%s",branchCode);
                    }
                    if(!selectedUser.equals("ALL")){
                        query = query+String.format(" AND USER_NAME='%s' ",selectedUser);
                    }
                    if(memberID>0){
                        query = query+String.format(" AND MEMBER_ID=%d ",memberID);
                    }
                    query = query+" ORDER BY Bill_Date DESC";
                    Statement stmt = con.createStatement();
                    ResultSet rs = stmt.executeQuery(query);
                    while (rs.next())
                    {
                        Sale sale = new Sale();
                        sale.Bill_No = rs.getInt("Bill_No");
                        Timestamp t = rs.getTimestamp("Bill_Date");
                        sale.Bill_Date = new Date(t.getTime());
                        sale.Bill_Amount = rs.getDouble("AMT");
                        sale.Cash_Amount = rs.getDouble("Cash_Received");
                        sale.Card_Amount = rs.getDouble("Card_Received");
                        sale.Upi_Amount = rs.getDouble("Coupon_Received");
                        BillDetails bd = new BillDetails();
                        bd.MemberID = rs.getInt("Member_ID");
                        bd.billUser = rs.getString("User_Name");
                        bd.BillAmount = sale.Bill_Amount;
                        bd.BillNo = sale.Bill_No;
                        bd.billDate = sale.Bill_Date;
                        bd.CashAmt = sale.Cash_Amount;
                        bd.CardAmt = sale.Card_Amount;
                        bd.UpiAmt = sale.Upi_Amount;
                        bd.branchCode = rs.getInt("Branch_Code");
                        bd.counter = rs.getString("Counter_ID");
                        Customer cn = CommonUtil.customers.stream().filter(c->c.MemberID==bd.MemberID).findFirst().orElse(null);
                        bd.MemberName = cn!=null ? cn.MemberName:"";
                        bd.billProducts = GetBillProducts(sale.Bill_No,sale.Bill_Date,bd.branchCode,bd.counter);
                        bd.OutStandingAmt = GetOutstandingAmt(bd.MemberID);
                        sale.billDetails = bd;
                        sales.add(sale);
                        isSuccess = true;
                    }
                    rs.close();
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return sales;
        }
    }
}