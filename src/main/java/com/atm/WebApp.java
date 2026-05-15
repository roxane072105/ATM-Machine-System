package com.atm;

import com.atm.auth.LoginAuthModule;
import com.atm.database.DatabaseModule;
import com.atm.deposit.DepositModule;
import com.atm.receipt.ReceiptModule;
import com.atm.withdraw.WithdrawModule;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public class WebApp {

    private static DatabaseModule database;
    private static LoginAuthModule auth;
    private static WithdrawModule withdraw;
    private static DepositModule deposit;
    private static ReceiptModule receipt;
    private static boolean loggedIn = false;

    static final String PAGE = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>ATM Machine System</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { font-family: 'Segoe UI', Arial, sans-serif; background: linear-gradient(135deg, #0f0c29, #302b63, #24243e); min-height: 100vh; display: flex; justify-content: center; align-items: center; }
  .atm { background: #1a1a2e; border-radius: 20px; padding: 40px; width: 400px; box-shadow: 0 20px 60px rgba(0,0,0,0.5); border: 1px solid #16213e; }
  h1 { color: #e94560; text-align: center; margin-bottom: 25px; font-weight: 300; letter-spacing: 2px; }
  .section { display: none; }
  .section.active { display: block; }
  label { color: #a0a0b0; font-size: 13px; text-transform: uppercase; letter-spacing: 1px; display: block; margin-bottom: 6px; }
  input { width: 100%; padding: 12px 15px; background: #16213e; border: 1px solid #0f3460; color: #fff; border-radius: 8px; font-size: 16px; outline: none; transition: 0.2s; margin-bottom: 15px; }
  input:focus { border-color: #e94560; }
  .btn { width: 100%; padding: 12px; border: none; border-radius: 8px; font-size: 16px; cursor: pointer; font-weight: 600; transition: 0.2s; margin-bottom: 10px; }
  .btn-primary { background: #e94560; color: #fff; }
  .btn-primary:hover { background: #d63851; }
  .btn-secondary { background: #0f3460; color: #fff; }
  .btn-secondary:hover { background: #1a4a7a; }
  .btn-success { background: #2ecc71; color: #fff; }
  .btn-success:hover { background: #27ae60; }
  .btn-danger { background: #e74c3c; color: #fff; }
  .btn-danger:hover { background: #c0392b; }
  .msg { padding: 10px; border-radius: 6px; margin-bottom: 12px; text-align: center; font-size: 14px; display: none; }
  .msg.success { display: block; background: #1a3a2a; color: #2ecc71; border: 1px solid #2ecc71; }
  .msg.error { display: block; background: #3a1a1a; color: #e74c3c; border: 1px solid #e74c3c; }
  .msg.info { display: block; background: #1a2a3a; color: #3498db; border: 1px solid #3498db; }
  .balance { text-align: center; font-size: 36px; color: #fff; margin: 20px 0; font-weight: 300; letter-spacing: 1px; }
  .balance small { font-size: 16px; color: #a0a0b0; display: block; margin-bottom: 5px; }
  .menu-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 20px; }
  .pin-input { text-align: center; }
  .pin-input input { text-align: center; font-size: 24px; letter-spacing: 8px; }
  .amount-input input { text-align: center; font-size: 24px; }
  .back-btn { background: none; border: none; color: #e94560; cursor: pointer; font-size: 14px; margin-bottom: 15px; display: block; padding: 0; }
  .back-btn:hover { text-decoration: underline; }
  .logout { text-align: right; margin-bottom: 10px; }
  .logout button { background: none; border: 1px solid #e94560; color: #e94560; padding: 5px 12px; border-radius: 5px; cursor: pointer; font-size: 12px; }
  .logout button:hover { background: #e94560; color: #fff; }
</style>
</head>
<body>
<div class="atm">
  <h1>ATM</h1>
  <div id="msg" class="msg"></div>

  <!-- Login -->
  <div id="loginSection" class="section active">
    <label>Enter your PIN</label>
    <div class="pin-input"><input type="password" id="pinInput" maxlength="4" placeholder="****" autofocus></div>
    <button class="btn btn-primary" onclick="login()">Login</button>
  </div>

  <!-- Menu -->
  <div id="menuSection" class="section">
    <div class="logout"><button onclick="logout()">Logout</button></div>
    <div class="balance"><small>Current Balance</small><span id="balanceDisplay">$0.00</span></div>
    <div class="menu-grid">
      <button class="btn btn-primary" onclick="showDeposit()">Deposit</button>
      <button class="btn btn-danger" onclick="showWithdraw()">Withdraw</button>
    </div>
  </div>

  <!-- Deposit -->
  <div id="depositSection" class="section">
    <button class="back-btn" onclick="showMenu()">&larr; Back</button>
    <label>Deposit Amount</label>
    <div class="amount-input"><input type="number" id="depositInput" min="0.01" step="0.01" placeholder="0.00" autofocus></div>
    <button class="btn btn-success" onclick="deposit()">Deposit</button>
  </div>

  <!-- Withdraw -->
  <div id="withdrawSection" class="section">
    <button class="back-btn" onclick="showMenu()">&larr; Back</button>
    <label>Withdrawal Amount</label>
    <div class="amount-input"><input type="number" id="withdrawInput" min="0.01" step="0.01" placeholder="0.00" autofocus></div>
    <button class="btn btn-danger" onclick="withdraw()">Withdraw</button>
  </div>
</div>

<script>
function showMsg(text, type) {
  const el = document.getElementById('msg');
  el.textContent = text;
  el.className = 'msg ' + type;
}

function hideMsg() {
  document.getElementById('msg').className = 'msg';
}

function show(id) {
  document.querySelectorAll('.section').forEach(s => s.classList.remove('active'));
  document.getElementById(id).classList.add('active');
}

function login() {
  hideMsg();
  const pin = document.getElementById('pinInput').value;
  fetch('/api/login', {
    method: 'POST',
    headers: {'Content-Type': 'application/x-www-form-urlencoded'},
    body: 'pin=' + encodeURIComponent(pin)
  }).then(r => r.json()).then(d => {
    if (d.success) { fetchBalance(); show('menuSection'); }
    else { showMsg(d.message, 'error'); }
  });
}

function logout() {
  fetch('/api/logout').then(() => { show('loginSection'); document.getElementById('pinInput').value = ''; });
}

function fetchBalance() {
  fetch('/api/balance').then(r => r.json()).then(d => {
    document.getElementById('balanceDisplay').textContent = '$' + d.balance.toFixed(2);
  });
}

function showDeposit() { document.getElementById('depositInput').value = ''; hideMsg(); show('depositSection'); document.getElementById('depositInput').focus(); }
function showWithdraw() { document.getElementById('withdrawInput').value = ''; hideMsg(); show('withdrawSection'); document.getElementById('withdrawInput').focus(); }

function showMenu() { hideMsg(); fetchBalance(); show('menuSection'); }

function deposit() {
  hideMsg();
  const amount = document.getElementById('depositInput').value;
  fetch('/api/deposit', {
    method: 'POST',
    headers: {'Content-Type': 'application/x-www-form-urlencoded'},
    body: 'amount=' + encodeURIComponent(amount)
  }).then(r => r.json()).then(d => {
    if (d.success) { showMsg(d.message, 'success'); fetchBalance(); }
    else { showMsg(d.message, 'error'); }
  });
}

function withdraw() {
  hideMsg();
  const amount = document.getElementById('withdrawInput').value;
  fetch('/api/withdraw', {
    method: 'POST',
    headers: {'Content-Type': 'application/x-www-form-urlencoded'},
    body: 'amount=' + encodeURIComponent(amount)
  }).then(r => r.json()).then(d => {
    if (d.success) { showMsg(d.message, 'success'); fetchBalance(); }
    else { showMsg(d.message, 'error'); }
  });
}

document.getElementById('pinInput').addEventListener('keydown', e => { if (e.key === 'Enter') login(); });
document.getElementById('depositInput').addEventListener('keydown', e => { if (e.key === 'Enter') deposit(); });
document.getElementById('withdrawInput').addEventListener('keydown', e => { if (e.key === 'Enter') withdraw(); });
</script>
</body>
</html>
""";

    public static void main(String[] args) throws IOException {
        database = new DatabaseModule();
        auth = new LoginAuthModule(database);
        withdraw = new WithdrawModule(database);
        deposit = new DepositModule(database);
        receipt = new ReceiptModule();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        server.createContext("/", WebApp::handleStatic);
        server.createContext("/api/login", WebApp::handleLogin);
        server.createContext("/api/logout", WebApp::handleLogout);
        server.createContext("/api/balance", WebApp::handleBalance);
        server.createContext("/api/deposit", WebApp::handleDeposit);
        server.createContext("/api/withdraw", WebApp::handleWithdraw);

        server.setExecutor(null);
        server.start();
        System.out.println("ATM Web UI running at http://localhost:8080");
    }

    static void respond(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    static void respondJson(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(code, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.getResponseBody().close();
    }

    static String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    static String param(String body, String key) {
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) {
                return URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
            }
        }
        return "";
    }

    static void handleStatic(HttpExchange ex) throws IOException {
        respond(ex, 200, PAGE);
    }

    static void handleLogin(HttpExchange ex) throws IOException {
        if (!"POST".equals(ex.getRequestMethod())) { respondJson(ex, 405, "{\"success\":false}"); return; }
        String body = readBody(ex);
        String pin = param(body, "pin");
        if (auth.verifyPin(pin)) {
            loggedIn = true;
            respondJson(ex, 200, "{\"success\":true}");
        } else {
            respondJson(ex, 200, "{\"success\":false,\"message\":\"Invalid PIN\"}");
        }
    }

    static void handleLogout(HttpExchange ex) throws IOException {
        loggedIn = false;
        respondJson(ex, 200, "{\"success\":true}");
    }

    static void handleBalance(HttpExchange ex) throws IOException {
        if (!loggedIn) { respondJson(ex, 401, "{\"success\":false,\"message\":\"Not logged in\"}"); return; }
        double bal = database.getAccount().getBalance();
        respondJson(ex, 200, "{\"success\":true,\"balance\":" + bal + "}");
    }

    static void handleDeposit(HttpExchange ex) throws IOException {
        if (!loggedIn) { respondJson(ex, 401, "{\"success\":false,\"message\":\"Not logged in\"}"); return; }
        if (!"POST".equals(ex.getRequestMethod())) { respondJson(ex, 405, "{\"success\":false}"); return; }
        String body = readBody(ex);
        try {
            double amount = Double.parseDouble(param(body, "amount"));
            if (amount <= 0) {
                respondJson(ex, 200, "{\"success\":false,\"message\":\"Amount must be positive\"}");
                return;
            }
            deposit.deposit(amount);
            double bal = database.getAccount().getBalance();
            respondJson(ex, 200, "{\"success\":true,\"balance\":" + bal + ",\"message\":\"Deposit successful. New balance: $" + String.format("%.2f", bal) + "\"}");
        } catch (NumberFormatException e) {
            respondJson(ex, 200, "{\"success\":false,\"message\":\"Invalid amount\"}");
        }
    }

    static void handleWithdraw(HttpExchange ex) throws IOException {
        if (!loggedIn) { respondJson(ex, 401, "{\"success\":false,\"message\":\"Not logged in\"}"); return; }
        if (!"POST".equals(ex.getRequestMethod())) { respondJson(ex, 405, "{\"success\":false}"); return; }
        String body = readBody(ex);
        try {
            double amount = Double.parseDouble(param(body, "amount"));
            if (amount <= 0) {
                respondJson(ex, 200, "{\"success\":false,\"message\":\"Amount must be positive\"}");
                return;
            }
            if (withdraw.withdraw(amount)) {
                double bal = database.getAccount().getBalance();
                respondJson(ex, 200, "{\"success\":true,\"balance\":" + bal + ",\"message\":\"Withdrawal successful. New balance: $" + String.format("%.2f", bal) + "\"}");
            } else {
                respondJson(ex, 200, "{\"success\":false,\"message\":\"Insufficient balance. Current balance: $" + String.format("%.2f", database.getAccount().getBalance()) + "\"}");
            }
        } catch (NumberFormatException e) {
            respondJson(ex, 200, "{\"success\":false,\"message\":\"Invalid amount\"}");
        }
    }
}
