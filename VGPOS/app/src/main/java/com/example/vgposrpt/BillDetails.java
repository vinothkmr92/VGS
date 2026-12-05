package com.example.vgposrpt;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;

public class BillDetails {
    public ArrayList<Product> billProducts;
    public Integer branchCode;
    public String counter = "";
    public String billUser;
    public Double BillAmount;
    public Double CashAmt=0d;
    public Double CardAmt=0d;
    public Double UpiAmt=0d;
    public Integer BillNo=0;
    public Integer MemberID = 0;
    public String MemberName="";
    public Double OutStandingAmt =0d;
    public Date billDate;
    public String paymentMode = "";
}
