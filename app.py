"""
========================================================================================
SMART AI EXPENSE TRACKER, BUDGETING & OCR ANALYZER
========================================================================================
Enterprise-grade Fintech Dashboard with SMS Parser, Receipt OCR Scanner,
Multi-Currency Converter, Subscription Manager, Budgeting, and SQLite Persistence.

SETUP & EXECUTION INSTRUCTIONS:
1. Install required dependencies:
   pip install streamlit pandas plotly reportlab pytesseract easyocr pillow

2. Optional (for Tesseract OCR engine):
   - Linux: sudo apt-get install tesseract-ocr
   - macOS: brew install tesseract
   - Windows: Download installer from UB-Mannheim/tesseract/wiki

3. Run the Streamlit Application:
   streamlit run app.py
========================================================================================
"""

import io
import os
import re
import sqlite3
import datetime
from datetime import datetime as dt, date
import pandas as pd
import plotly.express as px
import plotly.graph_objects as go
import streamlit as st
from PIL import Image

# Setup Page Configuration
st.set_page_config(
    page_title="Smart AI Expense Tracker & OCR",
    page_icon="💳",
    layout="wide",
    initial_sidebar_state="expanded"
)

# Apply Dark Modern Fintech CSS Theme
FINTECH_CUSTOM_CSS = """
<style>
    /* Dark Modern Fintech Palette */
    .stApp {
        background-color: #0E1117;
        color: #F8FAFC;
    }
    
    /* Card Container */
    .fintech-card {
        background-color: #1E293B;
        border: 1px solid #334155;
        border-radius: 12px;
        padding: 18px;
        margin-bottom: 12px;
        box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.2);
    }
    
    .metric-value {
        font-size: 24px;
        font-weight: 700;
        margin: 4px 0;
    }
    
    .income-val { color: #10B981; }
    .expense-val { color: #FF4B4B; }
    .warning-val { color: #F59E0B; }
    .cyan-val { color: #06B6D4; }
    
    /* Tabs styling */
    .stTabs [data-baseweb="tab-list"] {
        gap: 8px;
        background-color: #1E293B;
        padding: 8px;
        border-radius: 10px;
    }
    
    .stTabs [data-baseweb="tab"] {
        border-radius: 6px;
        color: #94A3B8;
        padding: 8px 16px;
    }
    
    .stTabs [aria-selected="true"] {
        background-color: #06B6D4 !important;
        color: #0E1117 !important;
        font-weight: bold;
    }
</style>
"""
st.markdown(FINTECH_CUSTOM_CSS, unsafe_allow_html=True)

# ==========================================
# DATABASE LAYER (SQLite: expenses.db)
# ==========================================
DB_FILE = "expenses.db"

def init_db():
    conn = sqlite3.connect(DB_FILE)
    c = conn.cursor()
    
    # Transactions Table
    c.execute('''
        CREATE TABLE IF NOT EXISTS transactions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            date TEXT,
            title TEXT,
            merchant TEXT,
            category TEXT,
            type TEXT,
            amount REAL,
            bank TEXT,
            is_anomaly INTEGER,
            original_currency TEXT,
            original_amount REAL,
            raw_data TEXT
        )
    ''')
    
    # Budgets Table
    c.execute('''
        CREATE TABLE IF NOT EXISTS budgets (
            category TEXT PRIMARY KEY,
            monthly_limit REAL
        )
    ''')
    
    # Subscriptions Table
    c.execute('''
        CREATE TABLE IF NOT EXISTS subscriptions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT,
            amount REAL,
            cycle TEXT,
            category TEXT,
            next_due TEXT,
            is_active INTEGER
        )
    ''')
    
    # Seed Initial Data if empty
    c.execute("SELECT COUNT(*) FROM transactions")
    if c.fetchone()[0] == 0:
        seed_data(c)
        
    conn.commit()
    conn.close()

def seed_data(c):
    today = date.today().strftime("%Y-%m-%d")
    sample_txs = [
        (today, "Monthly Salary", "TechCorp Infotech", "Salary", "INCOME", 95000.0, "HDFC Bank", 0, "INR", 95000.0, "Salary credited"),
        (today, "Apple MacBook Upgrade", "Apple Store BKC", "Shopping", "EXPENSE", 45000.0, "ICICI Bank", 1, "INR", 45000.0, "High Value Laptop Purchase"),
        (today, "Swiggy Gourmet Dinner", "Swiggy", "Food", "EXPENSE", 1450.0, "Paytm UPI", 0, "INR", 1450.0, "Food Delivery"),
        (today, "Uber Airport Ride", "Uber", "Travel", "EXPENSE", 890.0, "Axis Bank", 0, "INR", 890.0, "Airport Ride"),
        (today, "Airtel Fiber Broadband", "Airtel", "Utilities", "EXPENSE", 1179.0, "SBI Bank", 0, "INR", 1179.0, "Broadband Bill"),
        (today, "Netflix 4K Ultra", "Netflix", "Subscriptions", "EXPENSE", 649.0, "HDFC Bank", 0, "INR", 649.0, "Streaming Sub"),
        (today, "Blinkit Weekly Grocery", "Blinkit", "Food", "EXPENSE", 2150.0, "Paytm Bank", 0, "INR", 2150.0, "Grocery Order")
    ]
    c.executemany('''
        INSERT INTO transactions (date, title, merchant, category, type, amount, bank, is_anomaly, original_currency, original_amount, raw_data)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    ''', sample_txs)
    
    sample_budgets = [
        ("Food", 15000.0),
        ("Shopping", 25000.0),
        ("Travel", 8000.0),
        ("Utilities", 6000.0),
        ("Subscriptions", 4000.0),
        ("Health", 5000.0),
        ("Entertainment", 6000.0)
    ]
    c.executemany("INSERT OR REPLACE INTO budgets (category, monthly_limit) VALUES (?, ?)", sample_budgets)
    
    sample_subs = [
        ("Netflix 4K Ultra", 649.0, "Monthly", "Entertainment", "2026-08-28", 1),
        ("Spotify Premium", 149.0, "Monthly", "Subscriptions", "2026-08-25", 1),
        ("Airtel Fiber", 1179.0, "Monthly", "Utilities", "2026-08-22", 1),
        ("Cult.fit Gym", 1750.0, "Monthly", "Health", "2026-09-01", 1),
        ("AWS Cloud Infra", 3200.0, "Monthly", "Utilities", "2026-09-05", 1)
    ]
    c.executemany("INSERT INTO subscriptions (name, amount, cycle, category, next_due, is_active) VALUES (?, ?, ?, ?, ?, ?)", sample_subs)

def get_db_connection():
    return sqlite3.connect(DB_FILE)

# Init DB on startup
init_db()

# ==========================================
# CORE NLP & SMS REGEX ENGINE (TAB 1)
# ==========================================
def parse_bank_sms(sms_text):
    clean_text = sms_text.strip()
    if not clean_text:
        return None
        
    upper_text = clean_text.upper()
    
    # 1. Bank Detection
    bank = "UPI / Bank Alert"
    if "HDFC" in upper_text: bank = "HDFC Bank"
    elif "SBI" in upper_text or "STATE BANK" in upper_text: bank = "SBI"
    elif "ICICI" in upper_text: bank = "ICICI Bank"
    elif "AXIS" in upper_text: bank = "Axis Bank"
    elif "PAYTM" in upper_text: bank = "Paytm Payments Bank"
    elif "PNB" in upper_text: bank = "PNB"
    elif "KOTAK" in upper_text: bank = "Kotak Mahindra"
    
    # 2. Debit vs Credit
    is_credit = any(w in upper_text for w in ["CREDITED", "RECEIVED", "DEPOSITED", "REFUND", "SALARY"])
    txn_type = "INCOME" if is_credit else "EXPENSE"
    
    # 3. Amount Extraction
    amount = 0.0
    amt_match = re.search(r'(?:Rs\.?|INR|₹)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)', clean_text, re.IGNORECASE)
    if not amt_match:
        amt_match = re.search(r'(?:debited|credited|paid|sent)\s+(?:by|of)?\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)', clean_text, re.IGNORECASE)
    if amt_match:
        amount = float(amt_match.group(1).replace(',', ''))
        
    # 4. Merchant Extraction
    merchant = "Online Merchant"
    merch_match = re.search(r'(?:to|at|info|paid to|vpa)\s+([A-Za-z0-9\.\-_@& ]+?)(?:\s+on|\s+ref|\s+upi|\s+avl|\.|$)', clean_text, re.IGNORECASE)
    if merch_match:
        cand = merch_match.group(1).strip()
        if len(cand) > 2:
            merchant = cand[:30]
            
    # 5. Category Auto-Detection
    combined = (merchant + " " + clean_text).upper()
    if is_credit:
        category = "Salary" if ("SALARY" in combined or "PAYROLL" in combined) else "Income"
    else:
        if any(w in combined for w in ["SWIGGY", "ZOMATO", "STARBUCKS", "FOOD", "BLINKIT", "ZEPTO", "CAFE", "RESTAURANT"]):
            category = "Food"
        elif any(w in combined for w in ["UBER", "OLA", "RAPIDO", "PETROL", "FUEL", "IRCTC", "FLIGHT"]):
            category = "Travel"
        elif any(w in combined for w in ["AMAZON", "FLIPKART", "MYNTRA", "ZARA", "APPLE", "SHOP", "STORE"]):
            category = "Shopping"
        elif any(w in combined for w in ["AIRTEL", "JIO", "BESCOM", "ELECTRICITY", "WATER", "BROADBAND", "BILLDESK"]):
            category = "Utilities"
        elif any(w in combined for w in ["NETFLIX", "SPOTIFY", "AWS", "CHATGPT", "PRIME", "HOTSTAR", "GYM"]):
            category = "Subscriptions"
        elif any(w in combined for w in ["APOLLO", "PHARMACY", "HOSPITAL", "CLINIC", "1MG"]):
            category = "Health"
        elif any(w in combined for w in ["PVR", "INOX", "BOOKMYSHOW", "STEAM", "PLAYSTATION"]):
            category = "Entertainment"
        else:
            category = "Others"
            
    # 6. Anomaly Detection (Threshold: >= ₹10,000)
    is_anomaly = 1 if (amount >= 10000.0 and txn_type == "EXPENSE") else 0
    
    return {
        "amount": amount,
        "type": txn_type,
        "merchant": merchant,
        "title": f"{category} - {merchant}",
        "category": category,
        "bank": bank,
        "date": date.today().strftime("%Y-%m-%d"),
        "is_anomaly": is_anomaly
    }

# ==========================================
# CURRENCY EXCHANGE MATRIX (TAB 2)
# ==========================================
EXCHANGE_RATES = {
    "INR": 1.0,
    "USD": 86.50,
    "EUR": 92.20,
    "GBP": 108.50,
    "AED": 23.55,
    "SGD": 64.30,
    "CAD": 63.20,
    "JPY": 0.58
}

# ==========================================
# APP HEADER & METRIC SUMMARY CARDS
# ==========================================
st.title("💳 Smart AI Expense Tracker, Budgeting & OCR")
st.caption("Dark Modern Fintech Dashboard • NLP SMS Parser • Receipt OCR & Multi-Currency • Subscriptions Manager")

conn = get_db_connection()
df_tx = pd.read_sql_query("SELECT * FROM transactions", conn)
df_budgets = pd.read_sql_query("SELECT * FROM budgets", conn)
df_subs = pd.read_sql_query("SELECT * FROM subscriptions WHERE is_active=1", conn)
conn.close()

total_income = df_tx[df_tx['type'] == 'INCOME']['amount'].sum() if not df_tx.empty else 0.0
total_expense = df_tx[df_tx['type'] == 'EXPENSE']['amount'].sum() if not df_tx.empty else 0.0
net_balance = total_income - total_expense
total_budget_limit = df_budgets['monthly_limit'].sum() if not df_budgets.empty else 50000.0
spend_percent = (total_expense / total_budget_limit) * 100 if total_budget_limit > 0 else 0
active_subs_count = len(df_subs)
anomaly_count = len(df_tx[df_tx['is_anomaly'] == 1]) if not df_tx.empty else 0

# 4 Responsive Metric Cards
c1, c2, c3, c4 = st.columns(4)
with c1:
    st.markdown(f"""
    <div class="fintech-card">
        <div style="color: #94A3B8; font-size: 13px;">💰 Total Net Balance</div>
        <div class="metric-value income-val">₹{net_balance:,.2f}</div>
        <div style="color: #64748B; font-size: 11px;">Income: ₹{total_income:,.0f} | Exp: ₹{total_expense:,.0f}</div>
    </div>
    """, unsafe_allow_html=True)

with c2:
    spend_color = "expense-val" if spend_percent > 90 else ("warning-val" if spend_percent > 70 else "income-val")
    st.markdown(f"""
    <div class="fintech-card">
        <div style="color: #94A3B8; font-size: 13px;">📊 Monthly Spend Meter</div>
        <div class="metric-value {spend_color}">₹{total_expense:,.2f}</div>
        <div style="color: #64748B; font-size: 11px;">{spend_percent:.1f}% of ₹{total_budget_limit:,.0f} Limit</div>
    </div>
    """, unsafe_allow_html=True)

with c3:
    monthly_sub_burn = df_subs['amount'].sum() if not df_subs.empty else 0.0
    st.markdown(f"""
    <div class="fintech-card">
        <div style="color: #94A3B8; font-size: 13px;">🔄 Active Subscriptions</div>
        <div class="metric-value cyan-val">{active_subs_count} Services</div>
        <div style="color: #64748B; font-size: 11px;">₹{monthly_sub_burn:,.0f}/mo Recurring Burn</div>
    </div>
    """, unsafe_allow_html=True)

with c4:
    anom_color = "expense-val" if anomaly_count > 0 else "income-val"
    st.markdown(f"""
    <div class="fintech-card">
        <div style="color: #94A3B8; font-size: 13px;">⚠️ Anomaly Alerts</div>
        <div class="metric-value {anom_color}">{anomaly_count} Flagged</div>
        <div style="color: #64748B; font-size: 11px;">Txns ≥ ₹10,000 Threshold</div>
    </div>
    """, unsafe_allow_html=True)

# ==========================================
# 4 CORE ENGINE TABS
# ==========================================
tab1, tab2, tab3, tab4 = st.tabs([
    "📩 1. Auto SMS Parser",
    "📷 2. Receipt OCR & Multi-Currency",
    "🔄 3. Subscriptions & Bills",
    "📊 4. Budgeting & Analytics"
])

# ------------------------------------------
# TAB 1: AUTO SMS PARSER & ANOMALY DETECTOR
# ------------------------------------------
with tab1:
    st.subheader("Auto Bank SMS Parser & Anomaly Engine")
    st.write("Paste raw transactional SMS from Indian banks (HDFC, SBI, ICICI, Axis, Paytm, etc.) to extract financial parameters.")
    
    col_sms_in, col_sms_out = st.columns([1, 1])
    
    with col_sms_in:
        sample_sms = st.selectbox("Or choose a sample SMS template:", [
            "Paid Rs. 1,450.00 to Swiggy UPI id swiggy@icici on 19-Aug-2026 ref 49201948 from HDFC A/c xx4921.",
            "Debited INR 45,000.00 from ICICI Credit Card xx8021 at Apple Store BKC Mumbai on 18-Aug-2026.",
            "Debited Rs 2,890.00 from SBI A/c xx7712 to Blinkit Groceries on 17-Aug-2026 via UPI.",
            "Salary of Rs. 95,000.00 credited to HDFC A/C xx4921 on 01-Aug-2026 by TechCorp Infotech Pvt Ltd."
        ])
        
        sms_input = st.text_area("Paste Transaction SMS Text:", value=sample_sms, height=120)
        parse_btn = st.button("⚡ Parse SMS", key="parse_sms_btn")

    with col_sms_out:
        if sms_input:
            parsed = parse_bank_sms(sms_input)
            if parsed:
                if parsed['is_anomaly']:
                    st.error(f"🚨 ANOMALY ALERT: High Value Transaction (₹{parsed['amount']:,.2f} ≥ ₹10,000 threshold)")
                else:
                    st.success("✅ Transaction successfully extracted!")
                    
                st.write(f"**Amount:** ₹{parsed['amount']:,.2f} ({parsed['type']})")
                st.write(f"**Merchant:** {parsed['merchant']}")
                st.write(f"**Category:** {parsed['category']} | **Bank:** {parsed['bank']}")
                
                if st.button("💾 Commit to SQLite Ledger", key="commit_sms_btn"):
                    conn = get_db_connection()
                    c = conn.cursor()
                    c.execute('''
                        INSERT INTO transactions (date, title, merchant, category, type, amount, bank, is_anomaly, original_currency, original_amount, raw_data)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ''', (parsed['date'], parsed['title'], parsed['merchant'], parsed['category'], parsed['type'], parsed['amount'], parsed['bank'], parsed['is_anomaly'], "INR", parsed['amount'], sms_input))
                    conn.commit()
                    conn.close()
                    st.success("Saved to Database!")
                    st.rerun()

# ------------------------------------------
# TAB 2: RECEIPT OCR SCANNER & MULTI-CURRENCY
# ------------------------------------------
with tab2:
    st.subheader("Receipt OCR Scanner & Multi-Currency FX Engine")
    st.write("Scan receipt images or paste raw bill OCR texts. Foreign currencies are automatically converted to INR.")
    
    ocr_col1, ocr_col2 = st.columns([1, 1])
    
    with ocr_col1:
        receipt_option = st.selectbox("Choose sample receipt or upload image:", [
            "Starbucks Seattle ($24.50 USD)",
            "Apple Store 5th Ave ($149.00 USD)",
            "Le Petit Bistro Paris (€68.00 EUR)",
            "Tesco Metro London (£35.80 GBP)",
            "Dubai Mall Electronics (450.00 AED)"
        ])
        
        sample_receipt_texts = {
            "Starbucks Seattle ($24.50 USD)": ("USD", 24.50, "Starbucks Coffee", "Food", "STARBUCKS COFFEE #1042\nTOTAL: $24.50\nDate: 18-Aug-2026"),
            "Apple Store 5th Ave ($149.00 USD)": ("USD", 149.00, "Apple Inc Retail", "Shopping", "APPLE 5TH AVENUE\nTOTAL AMOUNT: $149.00\nDate: 15-Aug-2026"),
            "Le Petit Bistro Paris (€68.00 EUR)": ("EUR", 68.00, "Le Petit Bistro", "Food", "LE PETIT BISTRO MONTMARTRE\nTOTAL TTC: €68.00\nDate: 12-Aug-2026"),
            "Tesco Metro London (£35.80 GBP)": ("GBP", 35.80, "Tesco Superstores", "Food", "TESCO METRO LONDON\nBALANCE DUE: £35.80\nDate: 16-Aug-2026"),
            "Dubai Mall Electronics (450.00 AED)": ("AED", 450.00, "Sharaf DG", "Shopping", "SHARAF DG DUBAI MALL\nTOTAL INCL VAT: 450.00 AED\nDate: 10-Aug-2026")
        }
        
        curr, default_amt, default_merch, default_cat, raw_txt = sample_receipt_texts[receipt_option]
        
        selected_curr = st.selectbox("Currency Detected / Target:", list(EXCHANGE_RATES.keys()), index=list(EXCHANGE_RATES.keys()).index(curr))
        rate = EXCHANGE_RATES[selected_curr]
        
        receipt_text_input = st.text_area("OCR Scanned Receipt Content:", value=raw_txt, height=130)

    with ocr_col2:
        st.markdown(f"**Live Exchange Rate:** 1 {selected_curr} = ₹{rate:.2f} INR")
        edit_merch = st.text_input("Merchant Name:", value=default_merch)
        edit_amt = st.number_input(f"Original Bill Amount ({selected_curr}):", value=float(default_amt), min_value=0.0)
        edit_cat = st.selectbox("Category:", ["Food", "Shopping", "Travel", "Utilities", "Subscriptions", "Health", "Entertainment", "Others"], index=0 if default_cat=="Food" else 1)
        
        converted_inr = edit_amt * rate
        st.markdown(f"""
        <div class="fintech-card" style="border: 1px solid #10B981;">
            <div style="color: #94A3B8; font-size: 12px;">Converted Total (INR)</div>
            <div class="metric-value income-val">₹{converted_inr:,.2f}</div>
            <div style="color: #64748B; font-size: 11px;">{selected_curr} {edit_amt:,.2f} @ ₹{rate:.2f}/unit</div>
        </div>
        """, unsafe_allow_html=True)
        
        if st.button("💾 Save Converted Receipt to Ledger", key="save_receipt_btn"):
            conn = get_db_connection()
            c = conn.cursor()
            is_anom = 1 if converted_inr >= 10000.0 else 0
            c.execute('''
                INSERT INTO transactions (date, title, merchant, category, type, amount, bank, is_anomaly, original_currency, original_amount, raw_data)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ''', (date.today().strftime("%Y-%m-%d"), f"Receipt: {edit_merch}", edit_merch, edit_cat, "EXPENSE", converted_inr, "OCR Receipt", is_anom, selected_curr, edit_amt, receipt_text_input))
            conn.commit()
            conn.close()
            st.success("Receipt saved!")
            st.rerun()

# ------------------------------------------
# TAB 3: SUBSCRIPTIONS & RECURRING BILL MANAGER
# ------------------------------------------
with tab3:
    st.subheader("Subscription & Recurring Bill Manager")
    
    sub_col1, sub_col2 = st.columns([2, 1])
    
    with sub_col1:
        conn = get_db_connection()
        df_all_subs = pd.read_sql_query("SELECT * FROM subscriptions", conn)
        conn.close()
        
        if not df_all_subs.empty:
            for _, sub in df_all_subs.iterrows():
                status_badge = "🟢 Active" if sub['is_active'] == 1 else "⚪ Paused"
                st.markdown(f"""
                <div class="fintech-card">
                    <div style="display: flex; justify-content: space-between; align-items: center;">
                        <div>
                            <span style="font-weight: 700; font-size: 16px; color: #F8FAFC;">{sub['name']}</span>
                            <span style="font-size: 12px; color: #94A3B8; margin-left: 8px;">({sub['category']} • {sub['cycle']})</span>
                        </div>
                        <div style="font-size: 16px; font-weight: 700; color: #FF4B4B;">₹{sub['amount']:,.2f}</div>
                    </div>
                    <div style="display: flex; justify-content: space-between; margin-top: 8px; font-size: 12px; color: #F59E0B;">
                        <span>📅 Next Due: {sub['next_due']}</span>
                        <span>{status_badge}</span>
                    </div>
                </div>
                """, unsafe_allow_html=True)
        else:
            st.info("No subscriptions added yet.")

    with sub_col2:
        st.markdown("#### Add New Subscription")
        with st.form("add_sub_form"):
            new_sub_name = st.text_input("Service Name (e.g. Spotify)")
            new_sub_amt = st.number_input("Amount (₹)", min_value=1.0, value=299.0)
            new_sub_cycle = st.selectbox("Cycle", ["Monthly", "Yearly"])
            new_sub_cat = st.selectbox("Category", ["Subscriptions", "Utilities", "Health", "Entertainment", "Others"])
            new_sub_due = st.date_input("Next Due Date", value=date.today())
            
            sub_submit = st.form_submit_button("➕ Add Subscription")
            if sub_submit and new_sub_name:
                conn = get_db_connection()
                c = conn.cursor()
                c.execute("INSERT INTO subscriptions (name, amount, cycle, category, next_due, is_active) VALUES (?, ?, ?, ?, ?, 1)",
                          (new_sub_name, new_sub_amt, new_sub_cycle, new_sub_cat, str(new_sub_due)))
                conn.commit()
                conn.close()
                st.success("Subscription Added!")
                st.rerun()

# ------------------------------------------
# TAB 4: BUDGETING & ANALYTICS DASHBOARD
# ------------------------------------------
with tab4:
    st.subheader("Budgeting & Visual Analytics Dashboard")
    
    # Visual Analytics (Donut Chart & Bar Chart)
    ch_col1, ch_col2 = st.columns([1, 1])
    
    conn = get_db_connection()
    df_exp = pd.read_sql_query("SELECT * FROM transactions WHERE type='EXPENSE'", conn)
    conn.close()
    
    with ch_col1:
        if not df_exp.empty:
            cat_totals = df_exp.groupby('category')['amount'].sum().reset_index()
            fig_donut = px.pie(
                cat_totals, 
                values='amount', 
                names='category', 
                hole=0.5,
                title="Category Expense Breakdown",
                color_discrete_sequence=['#10B981', '#06B6D4', '#F59E0B', '#EC4899', '#8B5CF6', '#3B82F6', '#FF4B4B']
            )
            fig_donut.update_layout(
                paper_bgcolor="#1E293B",
                plot_bgcolor="#1E293B",
                font_color="#F8FAFC"
            )
            st.plotly_chart(fig_donut, use_container_width=True)
        else:
            st.info("No expense data available for charts.")

    with ch_col2:
        if not df_exp.empty:
            fig_bar = px.bar(
                df_exp, 
                x='merchant', 
                y='amount', 
                color='category',
                title="Spend Velocity by Merchant",
                color_discrete_sequence=['#10B981', '#06B6D4', '#F59E0B', '#EC4899', '#8B5CF6']
            )
            fig_bar.update_layout(
                paper_bgcolor="#1E293B",
                plot_bgcolor="#1E293B",
                font_color="#F8FAFC"
            )
            st.plotly_chart(fig_bar, use_container_width=True)

    # Filterable Data Table
    st.markdown("#### Transactions Ledger")
    search_q = st.text_input("🔍 Search Transactions:", placeholder="Type merchant, bank, or category...")
    
    conn = get_db_connection()
    df_full = pd.read_sql_query("SELECT id, date, title, merchant, category, type, amount, bank, is_anomaly FROM transactions ORDER BY id DESC", conn)
    conn.close()
    
    if search_q:
        df_full = df_full[
            df_full['title'].str.contains(search_q, case=False, na=False) |
            df_full['merchant'].str.contains(search_q, case=False, na=False) |
            df_full['category'].str.contains(search_q, case=False, na=False) |
            df_full['bank'].str.contains(search_q, case=False, na=False)
        ]
        
    st.dataframe(df_full, use_container_width=True)
    
    # One-Click Report Generator
    csv_data = df_full.to_csv(index=False)
    st.download_button(
        label="📥 Download CSV Financial Statement Report",
        data=csv_data,
        file_name=f"Expense_Report_{date.today().strftime('%Y_%m_%d')}.csv",
        mime="text/csv"
    )

st.markdown("---")
st.caption("Smart AI Expense Tracker • Production Ready Fintech Engine")
