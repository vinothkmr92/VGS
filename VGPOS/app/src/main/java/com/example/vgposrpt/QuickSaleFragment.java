package com.example.vgposrpt;

import android.app.Dialog;
import android.app.ProgressDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.icu.text.NumberFormat;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;

import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.File;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;
import java.util.stream.Collectors;


public class QuickSaleFragment extends Fragment implements View.OnClickListener {

    Double outStandingAmount;
    TextView viewOutAmt;
    LinearLayout outstandinglyout;
    Dialog itemSearchdialog;
    Dialog dialog;
    TextView billNoTxtView;
    TextView searchCustomer;
    TextView totalAmt;
    EditText prIDEditText;
    EditText prNameEditText;
    EditText prPriceEditText;
    EditText prTrackingIDEditText;
    EditText prQtyEditText;
    LinearLayout saleCartlayout;
    Button btnScanQR;
    private Button btnCancel;
    private Button btnPrint;
    public static QuickSaleFragment quickSaleInstance;
    ArrayList<Product> productCart;
    ArrayList<Product> fullProducts;
    GmsBarcodeScanner scanner;
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        Context cn = getContext();
        View view = inflater.inflate(R.layout.fragment_quick_sale, container, false);
        try{
            searchCustomer = view.findViewById(R.id.quickSaleCustomer);
            saleCartlayout = view.findViewById(R.id.quickSaleCartLayout);
            prIDEditText = view.findViewById(R.id.quickSaleprID);
            prIDEditText.setInputType(CommonUtil.isNumericPR? InputType.TYPE_CLASS_NUMBER :InputType.TYPE_CLASS_TEXT);
            prNameEditText = view.findViewById(R.id.quickSalePrName);
            btnScanQR = view.findViewById(R.id.quickSaleScanbtn);
            btnCancel = view.findViewById(R.id.quickSaleCancelBtn);
            btnPrint = view.findViewById(R.id.quickSalePrintBtn);
            prPriceEditText = view.findViewById(R.id.quickSalePrice);
            totalAmt = view.findViewById(R.id.quickSaleBillAmt);
            prTrackingIDEditText = view.findViewById(R.id.quickSaleTrackingID);
            prQtyEditText = view.findViewById(R.id.quickSaleQty);
            billNoTxtView = view.findViewById(R.id.txtBillNo);
            outstandinglyout = view.findViewById(R.id.outamtlayout);
            viewOutAmt = view.findViewById(R.id.outAmt);
            productCart = new ArrayList<>();
            prPriceEditText.setFilters(new InputFilter[]{new DecimalDigitsInputFilter(10, 2)});
            prPriceEditText.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_NEXT) {
                    String trackingid = prTrackingIDEditText.getText().toString();
                    if(!trackingid.isEmpty()){
                        prQtyEditText.setText("1");
                        String prid = prIDEditText.getText().toString();
                        Product pr = fullProducts.stream().filter(c->c.getProductID().equals(prid)).findFirst().orElse(null);
                        if(pr!=null){
                            String qty = prQtyEditText.getText().toString();
                            Integer qtyi = Integer.valueOf(qty);
                            if(!trackingid.isEmpty() && qtyi>1){
                                showCustomDialog(SnackbarHelper.Type.WARNING,"Quantity Cannot be changed for Tracking ID Products. Reverting it back to 1.");
                                prQtyEditText.setText("1");
                                qtyi = 1;
                            }
                            String price = prPriceEditText.getText().toString();
                            pr.setPrice(Double.valueOf(price));
                            pr.setQty(qtyi);
                            pr.setTrackingID(trackingid);
                            AddItemToCart(pr);
                            prNameEditText.setText("");
                            prPriceEditText.setText("");
                            prIDEditText.setText("");
                            prTrackingIDEditText.setText("");
                            prQtyEditText.setText("");
                            prIDEditText.requestFocus();
                            WindowCompat.getInsetsController(getActivity().getWindow(), prIDEditText).show(WindowInsetsCompat.Type.ime());
                            return true;

                        }
                        else {
                            showCustomDialog(SnackbarHelper.Type.WARNING,"No valid product to add to Cart.");
                        }
                    }
                    else {
                        prQtyEditText.selectAll();
                        prQtyEditText.requestFocus();
                        WindowCompat.getInsetsController(getActivity().getWindow(), prQtyEditText).show(WindowInsetsCompat.Type.ime());
                    }
                }
                return false;
            });
            prQtyEditText.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    String QTY = prQtyEditText.getText().toString();
                    if(!QTY.isEmpty()){
                        String prid = prIDEditText.getText().toString();
                        Product pr = fullProducts.stream().filter(c->c.getProductID().equals(prid)).findFirst().orElse(null);
                        if(pr!=null){
                            String trackingid = prTrackingIDEditText.getText().toString();
                            String qty = prQtyEditText.getText().toString();
                            Integer qtyi = Integer.valueOf(qty);
                            if(!trackingid.isEmpty() && qtyi>1){
                                showCustomDialog(SnackbarHelper.Type.WARNING,"Quantity Cannot be changed for Tracking ID Products. Reverting it back to 1.");
                                prQtyEditText.setText("1");
                                qtyi = 1;
                            }
                            String price = prPriceEditText.getText().toString();
                            pr.setPrice(Double.valueOf(price));
                            pr.setQty(qtyi);
                            pr.setTrackingID(trackingid);
                            AddItemToCart(pr);
                            prNameEditText.setText("");
                            prPriceEditText.setText("");
                            prIDEditText.setText("");
                            prTrackingIDEditText.setText("");
                            prQtyEditText.setText("");
                            prIDEditText.requestFocus();
                            WindowCompat.getInsetsController(getActivity().getWindow(), prIDEditText).show(WindowInsetsCompat.Type.ime());

                        }
                        else {
                            showCustomDialog(SnackbarHelper.Type.WARNING,"No valid product to add to Cart.");
                        }
                    }
                }
                return false;
            });
            prIDEditText.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    String search = prIDEditText.getText().toString();
                    if(search.isEmpty()){
                        OpenItemSearchDialog();
                        return  true;
                    }
                    else {
                        Product prcheck = fullProducts.stream().filter(c->c.getProductID().equals(search)).findFirst().orElse(null);
                        if(prcheck!=null){
                            prTrackingIDEditText.setText("");
                            prIDEditText.setText(prcheck.getProductID());
                            prNameEditText.setText(prcheck.getProductName());
                            prPriceEditText.setText(prcheck.getPrice().toString());
                            prQtyEditText.setText("1");
                            prQtyEditText.selectAll();
                            prQtyEditText.requestFocus();
                            WindowCompat.getInsetsController(getActivity().getWindow(), prQtyEditText).show(WindowInsetsCompat.Type.ime());
                            return true;
                        }
                        else {
                            showCustomDialog(SnackbarHelper.Type.WARNING,"Invalid Product ID.");
                            prTrackingIDEditText.setText("");
                            prIDEditText.setText("");
                            prNameEditText.setText("");
                            prPriceEditText.setText("");
                            prQtyEditText.setText("");
                            return false;
                        }
                    }

                }
                return false;
            });
            fullProducts =  CommonUtil.productsFull;
            fullProducts.forEach(i->i.setQty(1));
            if(CommonUtil.cartItems.size()>0){
                CommonUtil.cartItems.clear();
            }
            btnCancel.setOnClickListener(this);
            btnPrint.setOnClickListener(this);
            btnScanQR.setOnClickListener(this);
            quickSaleInstance = this;
            GmsBarcodeScannerOptions options = new GmsBarcodeScannerOptions.Builder()
                    .setBarcodeFormats(Barcode.FORMAT_QR_CODE,Barcode.FORMAT_CODE_128)
                    .build();
            scanner = GmsBarcodeScanning.getClient(cn,options);
            searchCustomer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // Initialize dialog
                    dialog=new Dialog(QuickSaleFragment.getInstance().getContext());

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
                    ArrayAdapter<Customer> adapter=new ArrayAdapter<>(QuickSaleFragment.getInstance().getContext(), android.R.layout.simple_list_item_1,CommonUtil.customers);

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
                                outstandinglyout.setVisibility(mid>0 ? View.VISIBLE:View.GONE);
                                new GetOutStandingAmt().execute(mid);
                            }
                            // Dismiss dialog
                            dialog.dismiss();
                        }
                    });
                }
            });
            new GetBillNo().execute();
            new LoadCustomers().execute();
            prIDEditText.requestFocus();
            WindowCompat.getInsetsController(getActivity().getWindow(), prIDEditText).show(WindowInsetsCompat.Type.ime());
        }
        catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage());
        }
        return  view;
    }
    private void OpenItemSearchDialog(){
        itemSearchdialog =new Dialog(QuickSaleFragment.getInstance().getContext());

        // set custom dialog
        itemSearchdialog.setContentView(R.layout.dialog_items_search);

        // set custom height and width
        itemSearchdialog.getWindow().setLayout(ViewGroup.LayoutParams.FILL_PARENT,ViewGroup.LayoutParams.FILL_PARENT);

        // set transparent background
        itemSearchdialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        // show dialog
        itemSearchdialog.show();

        // Initialize and assign variable
        EditText editText=itemSearchdialog.findViewById(R.id.edit_textItem);
        ListView listView=itemSearchdialog.findViewById(R.id.list_viewItem);

        // Initialize array adapter
        ArrayAdapter<Product> adapter=new ArrayAdapter<>(QuickSaleFragment.getInstance().getContext(),  R.layout.products_list_view, R.id.list_content,fullProducts);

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
                Product prcheck = adapter.getItem(position);
                if(prcheck!=null){
                    prTrackingIDEditText.setText("");
                    prIDEditText.setText(prcheck.getProductID());
                    prNameEditText.setText(prcheck.getProductName());
                    prPriceEditText.setText(prcheck.getPrice().toString());
                    prQtyEditText.setText("1");
                    prQtyEditText.selectAll();
                    prQtyEditText.requestFocus();
                    WindowCompat.getInsetsController(getActivity().getWindow(), prQtyEditText).show(WindowInsetsCompat.Type.ime());
                }
                itemSearchdialog.dismiss();
            }
        });
    }
    private void ScanQRCode(){
        if(scanner!=null){
            scanner.startScan().addOnSuccessListener(
                            barcode -> {
                                String rawValue = barcode.getRawValue();
                                String[] res = rawValue.split("~");
                                Product prcheck = null;
                                String trackingid = "";
                                if(res.length>1) {
                                    String prid = res[0];
                                    trackingid = rawValue;
                                    prcheck = fullProducts.stream().filter(c->c.getProductID().equals(prid)).findFirst().orElse(null);
                                }
                                else{
                                    prcheck = fullProducts.stream().filter(c->c.getProductID().equals(rawValue)).findFirst().orElse(null);
                                }

                                if(prcheck!=null){
                                    //prQtyEditText.setEnabled(trackingid.isEmpty());
                                    //pr.setTrackingID(trackingid);
                                    if(trackingid.isEmpty()){
                                        prTrackingIDEditText.setText(trackingid);
                                        prIDEditText.setText(prcheck.getProductID());
                                        prNameEditText.setText(prcheck.getProductName());
                                        prPriceEditText.setText(prcheck.getPrice().toString());
                                        prQtyEditText.setText("1");
                                        prQtyEditText.selectAll();
                                        prQtyEditText.requestFocus();
                                        WindowCompat.getInsetsController(getActivity().getWindow(), prQtyEditText).show(WindowInsetsCompat.Type.ime());
                                    }
                                    else {
                                        String trid = trackingid;
                                        Product p = (productCart!=null && productCart.size()>0) ? productCart.stream().filter(c->c.getTrackingID().equals(trid)).findFirst().orElse(null):null;
                                        if(p!=null){
                                            showCustomDialog(SnackbarHelper.Type.WARNING,"Tracking ID already in Cart. Please Verify Tracking ID");
                                        }
                                        else{
                                            prcheck.setTrackingID(trackingid);
                                            new CheckTrackingID().execute(prcheck);
                                        }
                                    }
                                }
                                else {
                                    showCustomDialog(SnackbarHelper.Type.WARNING,"Invalid Product ID. Please Scan Valid Product");
                                }
                            })
                    .addOnCanceledListener(
                            () -> {
                                Snackbar.make(getView(),"Scanning was cancelled", Snackbar.LENGTH_SHORT).setAction("Ok", new View.OnClickListener() {
                                    @Override
                                    public void onClick(View view) {
                                        //
                                    }
                                }).show();
                            })
                    .addOnFailureListener(
                            e -> {
                                Snackbar.make(getView(),"Failed To Scan. Error: "+e.getMessage(), Snackbar.LENGTH_LONG).setAction("Ok", new View.OnClickListener() {
                                    @Override
                                    public void onClick(View view) {
                                        //
                                    }
                                }).show();
                            });
        }
    }
    public static QuickSaleFragment getInstance(){
        return quickSaleInstance;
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
    private void LoadPRView(Product pr){
        View view = getLayoutInflater().inflate(R.layout.items,null);
        TextView prName = view.findViewById(R.id.saleItemName);
        TextView prPrice = view.findViewById(R.id.saleItemRate);
        TextView prQty = view.findViewById(R.id.saleItemQty);
        prName.setText(pr.getProductName());
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        prPrice.setText(formatter.format(pr.getPrice()).replace(symbol,symbol+" "));
        Integer qty = pr.getQty()!=null ? pr.getQty():0;
        prQty.setText(String.valueOf(qty));
        ImageButton btnRemove = view.findViewById(R.id.btnRemoveItem);
        ImageButton btnAdd = view.findViewById(R.id.btnAddItem);
        btnAdd.setVisibility(pr.getTrackingID().isEmpty()?View.VISIBLE:View.GONE);
        btnAdd.setTag(pr.getProductID());
        btnRemove.setTag(pr.getProductID());
        if(qty>0){
            btnRemove.setVisibility(View.VISIBLE);
        }
        else {
            btnRemove.setVisibility(View.INVISIBLE);
        }
        btnRemove.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String prid = (String) v.getTag();
                Product pn = fullProducts.stream().filter(c->c.getProductID().equals(prid)).findFirst().get();
                if(pn!=null){
                    if(pn.getQty()==null){
                        pn.setQty(1);
                    }
                    int qty = RemoveItemToCart(pn,v);
                    prQty.setText(String.valueOf(qty));
                    btnRemove.setVisibility(qty>0 ? View.VISIBLE:View.INVISIBLE);
                }
            }
        });
        btnAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String prid = (String) v.getTag();
                Product pn = fullProducts.stream().filter(c->c.getProductID().equals(prid)).findFirst().get();
                if(pn!=null){
                    if(pn.getQty()==null || pn.getQty()==0){
                        pn.setQty(1);
                    }
                    int qty = AddItemToCart(pn);
                    prQty.setText(String.valueOf(qty));
                    btnRemove.setVisibility(qty>0 ? View.VISIBLE:View.INVISIBLE);
                }
            }
        });
        saleCartlayout.addView(view);
    }
    private int RemoveItemToCart(Product pr,View v){
        int latestQty = 0;
        Product alreadyExits = null;
        for (Product p:productCart) {
            if(p.getProductID()==pr.getProductID()){
                alreadyExits = p;
                break;
            }
        }
        if(alreadyExits!=null){
            Integer qty = alreadyExits.getQty();
            if(qty==1){
                productCart.remove(alreadyExits);
                pr.setQty(0);
            }
            else {
                qty-=1;
                pr.setQty(qty);
                productCart.remove(alreadyExits);
                productCart.add(new Product(pr));
            }
        }
        Double billAmt = productCart.size()>0 ? productCart.stream().mapToDouble(c->c.getAmount()).sum() :0d;
        billAmt += outStandingAmount;
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        totalAmt.setText(formatter.format(billAmt).replace(symbol,symbol+" "));
        latestQty = pr.getQty();
        if(latestQty==0){
            saleCartlayout.removeAllViews();
            for (Product p:
                    productCart) {
                LoadPRView(p);
            }
        }
        return latestQty;
    }
    private int AddItemToCart(Product pr){
        int latestQty = 0;
        int cartSize = productCart.size();
        cartSize++;
        Product alreadyExits = productCart.stream().filter(c->c.getTrackingID().equals(pr.getTrackingID()) && c.getProductID().equals(pr.getProductID())).findFirst().orElse(null);
        if(alreadyExits!=null){
            Integer qty = alreadyExits.getQty();
            qty+=1;
            alreadyExits.setQty(qty);
        }
        else{
            pr.setSNo(cartSize);
            productCart.add(new Product(pr));
        }
        Double billAmt = productCart.size()>0 ? productCart.stream().mapToDouble(c->c.getAmount()).sum() :0d;
        billAmt += outStandingAmount;
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        formatter.setMaximumFractionDigits(2);
        String symbol = formatter.getCurrency().getSymbol();
        totalAmt.setText(formatter.format(billAmt).replace(symbol,symbol+" "));
        latestQty = pr.getQty();
        if(latestQty>0){
            saleCartlayout.removeAllViews();
            Collections.sort(productCart, Comparator.comparingInt(Product::getSNo).reversed());
            for (Product p:
                    productCart) {
                LoadPRView(p);
            }
        }
        return  latestQty;
    }
    public void Cancel() {
        productCart.clear();
        saleCartlayout.removeAllViews();
        prNameEditText.setText("");
        prPriceEditText.setText("");
        prTrackingIDEditText.setText("");
        prIDEditText.setText("");
        prQtyEditText.setText("");
        totalAmt.setText("0");
        viewOutAmt.setText("0");
        outstandinglyout.setVisibility(View.GONE);
        searchCustomer.setText("");
        new GetBillNo().execute();
    }
    public void GetPaymentMode(){
        try {
            Double billAmt = productCart.stream().mapToDouble(c->c.getAmount()).sum();
            GetSplitPaymentsDialog paymentsDialog = new GetSplitPaymentsDialog();
            Integer memid = 0;
            String member = searchCustomer.getText().toString();
            if(!member.isEmpty()){
                String[] mc = member.split("-");
                memid = GetMemberID(mc[0],mc[1]);
            }
            paymentsDialog.memID = memid;
            paymentsDialog.BillAmount = billAmt;
            paymentsDialog.show(getChildFragmentManager(),"");
        }catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage().toString());
        }
    }
    private Integer GetMemberID(String memberName,String mobileNumber){
        Customer cn = CommonUtil.customers.stream().filter(c->c.MobileNumber.equals(mobileNumber) && c.MemberName.equals(memberName)).findFirst().orElse(null);
        Integer memid = cn!=null ? cn.MemberID:0;
        return memid;
    }
    public void getSplitPayments(Double cashAmt,Double cardAmt,Double upiAmt){
        try{
            BillDetails bd = new BillDetails();
            bd.branchCode = CommonUtil.defBranch;
            bd.billProducts = productCart;
            Double billAmt = productCart.stream().mapToDouble(c->c.getAmount()).sum();
            bd.BillAmount = billAmt;
            bd.billUser = CommonUtil.loggedinUser;
            String member = searchCustomer.getText().toString();
            if(!member.isEmpty()){
                String[] mc = member.split("-");
                bd.MemberID = GetMemberID(mc[0],mc[1]);
                bd.MemberName = mc[0];
            }
            else {
                bd.MemberName = "";
                bd.MemberID=0;
            }
            bd.CashAmt = cashAmt;
            bd.CardAmt = cardAmt;
            bd.UpiAmt = upiAmt;
            new SaveNewBill().execute(bd);
        }
        catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage());
        }
    }
    public void getPaymentMode(String paymentMode) {
        try{
            BillDetails bd = new BillDetails();
            bd.branchCode = CommonUtil.defBranch;
            bd.billProducts = productCart;
            Double billAmt = productCart.stream().mapToDouble(c->c.getAmount()).sum();
            bd.BillAmount = billAmt;
            bd.billUser = CommonUtil.loggedinUser;
            bd.paymentMode = paymentMode;
            String member = searchCustomer.getText().toString();
            if(!member.isEmpty()){
                String[] mc = member.split("-");
                bd.MemberID = GetMemberID(mc[0],mc[1]);
                bd.MemberName = mc[0];
            }
            else {
                bd.MemberName = "";
                bd.MemberID=0;
            }
            switch (paymentMode){
                case  "CASH":
                    bd.CashAmt=bd.BillAmount;
                    break;
                case "CARD":
                    bd.CardAmt = bd.BillAmount;
                    break;
                case "UPI":
                    bd.UpiAmt = bd.BillAmount;
            }
            new SaveNewBill().execute(bd);
        }
        catch (Exception ex){
            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage());
        }
    }
    @Override
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.quickSaleScanbtn:
                ScanQRCode();
                break;
            case  R.id.quickSaleCancelBtn:
                Cancel();
                break;
            case R.id.quickSalePrintBtn:
                if(productCart.size()>0) {
                    GetPaymentMode();
                }
                else {
                    showCustomDialog(SnackbarHelper.Type.WARNING,"No products in Cart to Sale");
                }
                break;
        }
    }

    public class CheckTrackingID extends  AsyncTask<Product,String,String>{
        Boolean isSuccess = false;
        String error = "";
        Product pr;
        private final ProgressDialog dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
        @Override
        protected void onPreExecute() {
            connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
            con = connectionClass.CONN();
            dialog.setCanceledOnTouchOutside(false);
            dialog.setCancelable(false);
            dialog.setIcon(R.mipmap.salesreport);
            dialog.setMessage("Checking Tracking ID..");
            dialog.show();
            super.onPreExecute();
        }
        @Override
        protected void onPostExecute(String res) {
            if(isSuccess){
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(res.equals("1")){
                    showCustomDialog(SnackbarHelper.Type.WARNING,"Product Already Sold. Please validate the Tracking ID.");
                    prNameEditText.setText("");
                    prPriceEditText.setText("");
                    prIDEditText.setText("");
                    prQtyEditText.setText("");
                    prTrackingIDEditText.setText("");
                }
                else {
                    prTrackingIDEditText.setText(pr.getTrackingID());
                    prIDEditText.setText(pr.getProductID());
                    prNameEditText.setText(pr.getProductName());
                    prPriceEditText.setText(pr.getPrice().toString());
                    prQtyEditText.setText("1");
                    prPriceEditText.selectAll();
                    prPriceEditText.requestFocus();
                    WindowCompat.getInsetsController(getActivity().getWindow(), prPriceEditText).show(WindowInsetsCompat.Type.ime());
                }
            }
            else {
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(!error.isEmpty()){
                    showCustomDialog(SnackbarHelper.Type.ERROR,error);
                }
            }
            if(dialog.isShowing()){
                dialog.hide();
            }
        }
        @Override
        protected String doInBackground(Product... strings) {
            String res="0";
            pr = strings[0];
            String trackingid = pr.getTrackingID();
            try {
                if (con == null) {
                    error = "Database Connection Failed";
                } else {
                    String query = String.format("SELECT SOLD FROM Products_Tracking WHERE TRACKING_ID='%s' " +
                            "AND BRANCH_CODE=1",trackingid);
                    Statement stmt = con.createStatement();
                    ResultSet billNoRs = stmt.executeQuery(query);
                    if(billNoRs.next()){
                        res = billNoRs.getString("SOLD");
                    }
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return res;
        }
    }
    public class GetBillNo extends  AsyncTask<String,String,Integer>{
        Boolean isSuccess = false;
        String error = "";
        private final ProgressDialog dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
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
        protected void onPostExecute(Integer billNo) {
            if(isSuccess){
                String msg = "";
                if(billNo>0){
                    billNoTxtView.setText(billNo.toString());
                }
                else {
                    msg = "Failed to GetBillNo. Contact support Team.";
                    showCustomDialog(SnackbarHelper.Type.ERROR,msg);
                }

            }
            else {
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(!error.isEmpty()){
                    showCustomDialog(SnackbarHelper.Type.ERROR,error);
                }
            }
            if(dialog.isShowing()){
                dialog.hide();
            }
        }
        private void LoadProducts() {
            try {
                ArrayList<Product> products = new ArrayList<>();
                String productquery = "SELECT P.PPWT,P.MRP,P.BRANCH_CODE,P.PRODUCT_ID,P.PRODUCT_DESCRIPTION,P.SELLING_PRICE,C.Category_Name,s.Supplier_Name,st.available_quantity as av FROM PRODUCTS p,\n" +
                        "(SELECT S.AVAILABLE_QUANTITY,A.* FROM Stocks S,(SELECT PRODUCT_ID,BRANCH_CODE,MAX(UPDATED_DATE) AS DT FROM \n" +
                        "STOCKS GROUP BY PRODUCT_ID,BRANCH_CODE) A WHERE S.PRODUCT_ID=A.PRODUCT_ID AND A.BRANCH_CODE=S.BRANCH_CODE AND \n" +
                        "S.UPDATED_DATE=A.DT) st,Category c,Suppliers s where c.Category_ID=p.CATEGORY_ID and \n" +
                        "s.Supplier_ID=p.SUPPLIER_ID and st.product_id=p.product_id and \n" +
                        "st.branch_code=p.branch_code AND P.BRANCH_CODE=" + CommonUtil.defBranch;
                Statement stmt = con.createStatement();
                ResultSet productResults = stmt.executeQuery(productquery);
                while (productResults.next()) {
                    Product pr = new Product();
                    pr.setBranchCode(productResults.getInt("BRANCH_CODE"));
                    pr.setProductID(productResults.getString("PRODUCT_ID"));
                    pr.setProductName(productResults.getString("PRODUCT_DESCRIPTION"));
                    pr.setPrice(productResults.getDouble("SELLING_PRICE"));
                    pr.setMRP(productResults.getDouble("MRP"));
                    pr.setPurchasedPrice(productResults.getDouble("PPWT"));
                    pr.setCategory(productResults.getString("Category_Name"));
                    pr.setSupplierName(productResults.getString("Supplier_Name"));

                    if (pr.getCategory().isEmpty()) {
                        pr.setCategory("GENERAL");
                    }
                    if (pr.getSupplierName().isEmpty()) {
                        pr.setSupplierName("OWN");
                    }
                    pr.setQty(1);
                    products.add(pr);
                    isSuccess = true;
                }
                productResults.close();

                for (Product p : products) {
                    String query = "SELECT BATCH_NO FROM PRODUCT_BATCH_DETAILS WHERE BRANCH_CODE=" + p.getBranchCode() + " AND PRODUCT_ID='" + p.getProductID() + "' AND AVAILABLE_QUANTITY>0";
                    ResultSet r = stmt.executeQuery(query);
                    if (r.next()) {
                        p.setBatchNo(r.getString("BATCH_NO"));
                    }
                    r.close();
                    if (p.getBatchNo().isEmpty()) {
                        p.setBatchNo(String.valueOf(p.getMRP()));
                    }
                }
                productResults.close();
                stmt.close();
                CommonUtil.productsFull=fullProducts = products;
                CommonUtil.categories = new ArrayList<>(products.stream().map(j -> j.getCategory()).distinct().collect(Collectors.toList()));
            }
            catch (Exception e)
            {
                Log.e("ERROR",e.getMessage());
            }
        }
        @Override
        protected Integer doInBackground(String... params) {
            Integer billNo = 0;
            try {
                if (con == null) {
                    error = "Database Connection Failed";
                } else {
                    String getBillNoQuery = "SELECT MAX(BILL_NO) AS BILL_NO FROM SALE WHERE BRANCH_CODE="+CommonUtil.defBranch+" AND COUNTER_ID='"+CommonUtil.defCounter.CounterID+"' AND BILL_TYPE='Normal'";
                    Statement stmt = con.createStatement();
                    ResultSet billNoRs = stmt.executeQuery(getBillNoQuery);
                    billNo = 0;
                    if(billNoRs.next()){
                        billNo = billNoRs.getInt("BILL_NO");
                    }
                    billNoRs.close();
                    billNo++;
                    LoadProducts();
                    isSuccess = true;
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return billNo;
        }
    }
    public class SaveNewBill extends AsyncTask<BillDetails,String, Integer>
    {
        Boolean isSuccess = false;
        String error = "";
        private final ProgressDialog dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
        BillDetails billDetails;
        @Override
        protected void onPreExecute() {
            connectionClass = new ConnectionClass(CommonUtil.SQL_SERVER,CommonUtil.DB,CommonUtil.USERNAME,CommonUtil.PASSWORD);
            con = connectionClass.CONN();
            dialog.setCanceledOnTouchOutside(false);
            dialog.setCancelable(false);
            dialog.setIcon(R.mipmap.salesreport);
            dialog.setMessage("New Sale Entry..");
            dialog.show();
            super.onPreExecute();
        }

        @Override
        protected void onPostExecute(Integer billNo) {
            if(isSuccess){
                String msg = "";
                if(billNo>0){
                    msg ="Bill No - "+billNo+" is saved Successfully.";
                    CommonUtil.cartItems = new ArrayList<>();
                    //boolean print = !CommonUtil.PrintOption.equalsIgnoreCase("NONE");
                    if(CommonUtil.print){
                        try{
                            PrinterUtil printerUtil = new PrinterUtil(getContext(),getInstance(),billDetails);
                            printerUtil.Print();
                        }
                        catch (Exception ex){
                            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage());
                        }
                    }
                    else{
                        showCustomDialog(SnackbarHelper.Type.INFO,msg);
                        try{
                            ReceiptPdfGenerator gnd = new ReceiptPdfGenerator();
                            File b = gnd.generateThermalPdf(getContext(),billDetails);
                            Uri pdfUri = FileProvider.getUriForFile(
                                    getContext(),
                                    getContext().getPackageName() + ".provider",
                                    b
                            );
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(pdfUri, "application/pdf");
                            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
                            try {
                                startActivity(intent);
                            } catch (ActivityNotFoundException e) {
                                showCustomDialog(SnackbarHelper.Type.WARNING,"No PDF viewer installed on this device");
                            }

                            /*
                            String mobileNumber = "";
                            if(billDetails.MemberID>0){
                                Customer cn = CommonUtil.customers.stream().filter(c->c.MemberID==billDetails.MemberID).findFirst().orElse(null);
                                mobileNumber = cn!=null ? cn.MobileNumber:"";
                            }
                            WhatsAppShareHelper.sharePdfToWhatsApp(getContext(),b,!mobileNumber.isEmpty()?"+91"+mobileNumber:"");*/
                        }
                        catch (Exception ex){
                            showCustomDialog(SnackbarHelper.Type.ERROR,"Error:"+ex.getMessage());
                        }
                        Cancel();
                    }
                }
                else {
                    msg = "Failed to Save new Bill. Contact support Team.";
                    showCustomDialog(SnackbarHelper.Type.ERROR,msg);
                }

            }
            else {
                if(dialog.isShowing()){
                    dialog.hide();
                }
                if(!error.isEmpty()){
                    showCustomDialog(SnackbarHelper.Type.ERROR,error);
                }
            }
            if(dialog.isShowing()){
                dialog.hide();
            }
        }
        private  Double GetAvailableQty(String productID,Integer branchCode) throws SQLException {
            Double qty = 0d;
            String query = "SELECT S.AVAILABLE_QUANTITY FROM Stocks S,(SELECT PRODUCT_ID,BRANCH_CODE,MAX(UPDATED_DATE) AS DT FROM STOCKS GROUP BY PRODUCT_ID,BRANCH_CODE) A WHERE S.PRODUCT_ID=A.PRODUCT_ID AND A.BRANCH_CODE=S.BRANCH_CODE AND S.UPDATED_DATE=A.DT and A.Product_ID='"+productID+"' AND A.BRANCH_CODE="+branchCode;
            Statement stmt = con.createStatement();
            ResultSet s = stmt.executeQuery(query);
            if(s.next()){
                qty = s.getDouble("AVAILABLE_QUANTITY");
            }
            s.close();
            return qty;
        }

        private boolean UpdateStocks(Product pr) throws SQLException {
            boolean isDone = false;
            Double avQty = GetAvailableQty(pr.getProductID(),pr.getBranchCode());
            Double avNow = avQty-pr.getQty();
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault());
            Date date = new Date();
            String upddt = format.format(date);
            String query = "INSERT INTO STOCKS VALUES ('"+pr.getProductID()+"',"+avNow+","+pr.getQty()+",0,'"+upddt+"',"+pr.getBranchCode()+")";
            Statement stmt = con.createStatement();
            Integer rowAff = stmt.executeUpdate(query);
            isDone = rowAff>0;
            if(!pr.getBatchNo().isEmpty()){
                UpdateBatchDetails(pr);
            }
            stmt.close();
            return  isDone;
        }
        private Double GetBatchAvailableQty(String productID,String BatchNo,Integer branchCode) throws SQLException {
            Double qty = 0d;
            String query = "SELECT Available_Quantity FROM Product_Batch_Details WHERE Product_ID = '"+productID+"' AND BRANCH_CODE ="+branchCode+" AND Batch_No='"+BatchNo+"'";
            Statement stmt = con.createStatement();
            ResultSet s = stmt.executeQuery(query);
            if(s.next()){
                qty = s.getDouble("Available_Quantity");
            }
            s.close();
            return qty;
        }
        private void UpdateBatchDetails(Product pr) throws SQLException {
            Double avQty = GetBatchAvailableQty(pr.getProductID(),pr.getBatchNo(),pr.getBranchCode());
            Double avNow = avQty-pr.getQty();
            String query = "UPDATE PRODUCT_BATCH_DETAILS SET AVAILABLE_QUANTITY="+avNow+" WHERE BATCH_NO='"+pr.getBatchNo()+"' AND PRODUCT_ID='"+pr.getProductID()+"' AND BRANCH_CODE="+pr.getBranchCode();
            Statement stmt = con.createStatement();
            stmt.executeUpdate(query);
            stmt.close();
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
                error = "Exceptions"+ex.getMessage();
            }
            paymentID+=1;
            return paymentID;
        }
        private boolean UpdateMemberPayment(MemberPayment mp){
            boolean updated = false;
            try{
                Statement stmt = con.createStatement();
                SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                String billDate = formatter.format(mp.BillDate);
                String query = "INSERT INTO MEMBERS_PAYMENTDETAILS (PAYMENT_ID,BILL_NO,BILL_DATE,COUNTER_ID,MEMBER_ID,PAYMENT_DATE,AMOUNT,PAYMENT_MODE,RECEIVED_BY,UPDATED_USER,BRANCH_CODE) VALUES ("+mp.PaymentID+","+mp.BillNo+",'"+billDate+"','"+mp.CounterID+"',"+mp.MemberID+",GETDATE(),"+mp.AmountPaid+",'"+mp.PaymentMode+"','"+mp.ReceivedBy+"','"+mp.ReceivedBy+"',"+mp.BranchCode+")";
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
                    //UpdateSalePayment(mp.BillNo,mp.BillDate,mp.CounterID,cashAmt,cardAmt,upiAmt,mp.MemberID,mp.BranchCode);
                }
            }
            catch (Exception ex){
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return updated;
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
        private void ProcessPayments(String mode,Double amount,Integer billNo,Date billDate){
            if(amount<=0)
                return;
            MemberPayment m = new MemberPayment();
            m.MemberID = billDetails.MemberID;
            m.PaymentMode = mode;
            m.PaymentID = GetLastPaymentID();
            m.BranchCode = CommonUtil.defBranch;
            m.ReceivedBy = CommonUtil.loggedinUser;
            m.AmountPaid = amount;
            m.CounterID = CommonUtil.defCounter.CounterID;
            m.BillNo = billNo;
            m.BillDate = billDate;
            isSuccess = UpdateMemberPayment(m);
        }
        @Override
        protected Integer doInBackground(BillDetails... params) {
            Integer billNo = 0;
            billDetails = params[0];
            try {
                if (con == null) {
                    error = "Database Connection Failed";
                } else {
                    String getBillNoQuery = "SELECT MAX(BILL_NO) AS BILL_NO FROM SALE WHERE BRANCH_CODE="+CommonUtil.defBranch+" AND COUNTER_ID='"+CommonUtil.defCounter.CounterID+"' AND BILL_TYPE='Normal'";
                    Statement stmt = con.createStatement();
                    ResultSet billNoRs = stmt.executeQuery(getBillNoQuery);
                    billNo = 0;
                    if(billNoRs.next()){
                        billNo = billNoRs.getInt("BILL_NO");
                    }
                    billNoRs.close();
                    billNo++;
                    billDetails.BillNo = billNo;
                    billDetails.billDate = new Date();
                    SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    Date date = new Date();
                    String expdt = format.format(date);
                    int serialNo = 1;
                    boolean billProductsSaved = false;
                    for (Product p:billDetails.billProducts) {
                        try{
                            String billprodQuery = "INSERT INTO BILL_PRODUCTS VALUES ("+billNo+",'"+p.getProductID()+"',GETDATE(),'"+CommonUtil.defCounter.CounterID+"',"+p.getQty()+",'"+p.getBatchNo()+"',"+p.getPrice()+","+p.getMRP()+",'"+p.getProductName()+"','"+p.getSupplierName()+"','"+expdt+"',0,"+p.getBranchCode()+","+serialNo+",'"+p.getCategory()+"','Normal',0,0,'"+p.getTrackingID()+"')";
                            Integer rowAff = stmt.executeUpdate(billprodQuery);
                            billProductsSaved = rowAff>0;
                            if(billProductsSaved){
                                UpdateStocks(p);
                            }
                            else {
                                break;
                            }
                            serialNo++;
                        }
                        catch(Exception ex){
                            billProductsSaved = false;
                            break;
                        }
                    }
                    if(billProductsSaved){
                        Double profit = billDetails.billProducts.stream().mapToDouble(c->(c.getPrice()-c.getPurchasedPrice())*c.getQty()).sum();
                        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm");
                        Date bd = new Date();
                        String billDate = formatter.format(bd);
                        String saleQuery = "INSERT INTO SALE VALUES ("+billNo+",'"+billDate+"','"+CommonUtil.defCounter.CounterID+"','"+billDetails.billUser+"',"+billDetails.BillAmount+","+billDetails.CashAmt+","+billDetails.CardAmt+","+billDetails.UpiAmt+",0,0,'',"+billDetails.MemberID+","+profit+",1,0,0,0,'Normal',0,0,0,'CLOSE','',0,"+billDetails.branchCode+")";
                        Integer rowAff = stmt.executeUpdate(saleQuery);
                        if(rowAff>0){
                            isSuccess = true;
                            if(billDetails.MemberID>0){
                                ProcessPayments("CASH",Double.valueOf(billDetails.CashAmt),billNo,bd);
                                ProcessPayments("CARD",Double.valueOf(billDetails.CardAmt),billNo,bd);
                                ProcessPayments("UPI",Double.valueOf(billDetails.UpiAmt),billNo,bd);
                            }
                            Statement stm = con.createStatement();
                            stm.execute("UPDATE Members SET PENDING_AMT = P.BAL FROM (SELECT MEMBER_ID,ROUND(SUM(BILL_AMMOUNT-(BILL_AMMOUNT*(DISCOUNT/100))) -(SUM(CASH_RECEIVED)+SUM(CARD_RECEIVED)+SUM(COUPON_RECEIVED)+SUM(POINTS_AMOUNT)+SUM(SaleReturn_Amount)),2) BAL FROM SALE WHERE BILL_STATUS='CLOSE'  GROUP BY Member_ID) as P where p.Member_ID = Members.Member_ID");
                            stm.close();
                            billDetails.OutStandingAmt = GetOutstandingAmt(billDetails.MemberID);
                        }
                        for (Product p:billDetails.billProducts) {
                            try{
                                String trackingQuery = String.format("UPDATE Products_Tracking SET SOLD = 1 WHERE PRODUCT_ID='%s' AND BRANCH_CODE=%d AND TRACKING_ID='%s'",p.getProductID(),p.getBranchCode(),p.getTrackingID());
                                stmt.executeUpdate(trackingQuery);
                            }
                            catch(Exception ex)
                            {
                                Log.e("Error",ex.getMessage());
                            }
                        }
                        stmt.close();
                    }
                    else {
                        isSuccess = false;
                        String delBillQuery = "DELETE BILL_PRODUCTS WHERE BILL_NO="+billNo+" AND COUNTER_ID='"+CommonUtil.defCounter.CounterID+"' AND BRANCH_CODE="+billDetails.branchCode;
                        stmt.executeUpdate(delBillQuery);
                        error="[Failed to Update Bill Products] Unable to Save Bill Details. Please Contact Support Team.";
                    }
                }
            }
            catch (Exception ex)
            {
                isSuccess = false;
                error = "Exceptions"+ex.getMessage();
            }
            return billNo;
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
                    dialog=new Dialog(QuickSaleFragment.getInstance().getContext());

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
                    ArrayAdapter<Customer> adapter=new ArrayAdapter<>(QuickSaleFragment.getInstance().getContext(), android.R.layout.simple_list_item_1,CommonUtil.customers);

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
                                outstandinglyout.setVisibility(mid>0 ? View.VISIBLE:View.GONE);
                                new GetOutStandingAmt().execute(mid);
                            }
                            // Dismiss dialog
                            dialog.dismiss();
                        }
                    });
                }
            });
            prIDEditText.requestFocus();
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
    public class GetOutStandingAmt extends AsyncTask<Integer,String,Double> {
        Boolean isSuccess = false;
        String error = "";
        private final ProgressDialog dialog = new ProgressDialog(getContext(),R.style.CustomProgressStyle);
        ConnectionClass connectionClass = null;
        Connection con = null;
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
                outStandingAmount = outAmt;
                NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                formatter.setMaximumFractionDigits(2);
                String symbol = formatter.getCurrency().getSymbol();
                viewOutAmt.setText(formatter.format(outAmt).replace(symbol,symbol+" "));
            }
            else {
                outStandingAmount = 0d;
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
}