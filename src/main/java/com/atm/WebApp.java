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

    public static void main(String[] args) throws IOException {
        database = new DatabaseModule();
        auth = new LoginAuthModule(database);
        withdraw = new WithdrawModule(database);
        deposit = new DepositModule(database);
        receipt = new ReceiptModule();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", WebApp::handle);
        server.setExecutor(null);
        server.start();
        System.out.println("ATM Web UI running at http://localhost:8080");
    }

    static void respond(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type);
        ex.getResponseHeaders().add("Cache-Control", "no-cache, no-store, must-revalidate");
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

    static void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();

        if ("/api/login".equals(path) && "POST".equals(ex.getRequestMethod())) {
            String pin = param(readBody(ex), "pin");
            if (auth.verifyPin(pin)) {
                loggedIn = true;
                respond(ex, 200, "application/json", "{\"ok\":true}");
            } else {
                respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Wrong PIN\"}");
            }
            return;
        }

        if ("/api/logout".equals(path)) {
            loggedIn = false;
            respond(ex, 200, "application/json", "{\"ok\":true}");
            return;
        }

        if ("/api/balance".equals(path)) {
            if (!loggedIn) { respond(ex, 401, "application/json", "{\"ok\":false}"); return; }
            respond(ex, 200, "application/json", "{\"ok\":true,\"balance\":" + database.getAccount().getBalance() + "}");
            return;
        }

        if ("/api/deposit".equals(path) && "POST".equals(ex.getRequestMethod())) {
            if (!loggedIn) { respond(ex, 401, "application/json", "{\"ok\":false}"); return; }
            try {
                double amount = Double.parseDouble(param(readBody(ex), "amount"));
                if (amount <= 0) { respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Amount must be positive\"}"); return; }
                deposit.deposit(amount);
                double bal = database.getAccount().getBalance();
                respond(ex, 200, "application/json", "{\"ok\":true,\"balance\":" + bal + ",\"msg\":\"Deposited $" + String.format("%.2f", amount) + "\"}");
            } catch (NumberFormatException e) {
                respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Invalid amount\"}");
            }
            return;
        }

        if ("/api/withdraw".equals(path) && "POST".equals(ex.getRequestMethod())) {
            if (!loggedIn) { respond(ex, 401, "application/json", "{\"ok\":false}"); return; }
            try {
                double amount = Double.parseDouble(param(readBody(ex), "amount"));
                if (amount <= 0) { respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Amount must be positive\"}"); return; }
                if (withdraw.withdraw(amount)) {
                    double bal = database.getAccount().getBalance();
                    respond(ex, 200, "application/json", "{\"ok\":true,\"balance\":" + bal + ",\"msg\":\"Withdrew $" + String.format("%.2f", amount) + "\"}");
                } else {
                    respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Insufficient balance\"}");
                }
            } catch (NumberFormatException e) {
                respond(ex, 200, "application/json", "{\"ok\":false,\"msg\":\"Invalid amount\"}");
            }
            return;
        }

        String page = """
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>ATM</title>
<style>
*{box-sizing:border-box;margin:0;padding:0}
body{font-family:Segoe UI,Arial,sans-serif;background:linear-gradient(135deg,#0f0c29,#302b63,#24243e);min-height:100vh;display:flex;justify-content:center;align-items:center}
.card{background:#1a1a2e;border-radius:20px;padding:40px;width:380px;box-shadow:0 20px 60px rgba(0,0,0,.5)}
h1{color:#e94560;text-align:center;margin-bottom:25px}
.hide{display:none}
label{color:#a0a0b0;font-size:13px;text-transform:uppercase;letter-spacing:1px;display:block;margin-bottom:6px}
input{width:100%;padding:12px;background:#16213e;border:1px solid #0f3460;color:#fff;border-radius:8px;font-size:16px;outline:none;margin-bottom:15px;text-align:center;font-size:24px;letter-spacing:8px}
input:focus{border-color:#e94560}
button{width:100%;padding:12px;border:none;border-radius:8px;font-size:16px;cursor:pointer;font-weight:600;margin-bottom:8px}
.btn-primary{background:#e94560;color:#fff}
.btn-primary:hover{background:#d63851}
.btn-sec{background:#0f3460;color:#fff}
.btn-sec:hover{background:#1a4a7a}
.msg{padding:10px;border-radius:6px;margin-bottom:12px;text-align:center;font-size:14px;display:none}
.msg.show{display:block}
.msg.err{background:#3a1a1a;color:#e74c3c;border:1px solid #e74c3c}
.msg.ok{background:#1a3a2a;color:#2ecc71;border:1px solid #2ecc71}
.bal{text-align:center;font-size:36px;color:#fff;margin:20px 0}
.bal small{font-size:16px;color:#a0a0b0;display:block;margin-bottom:5px}
.menu{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin-top:20px}
.top{display:flex;justify-content:space-between;align-items:center;margin-bottom:10px}
.top button{width:auto;padding:5px 12px;background:0 0;border:1px solid #e94560;color:#e94560;font-size:12px}
.top button:hover{background:#e94560;color:#fff}
.rec{margin-top:20px;padding:15px;background:#0f3460;border-radius:8px;color:#a0e0a0;font-family:monospace;display:none}
.rec.show{display:block}
</style>
</head>
<body>
<div class="card">
<h1>ATM</h1>
<div id="msg" class="msg"></div>

<div id="loginPage">
<label>Enter PIN</label>
<input type="password" id="pin" maxlength="4" placeholder="****">
<button class="btn-primary" onclick="login()">Login</button>
</div>

<div id="menuPage" class="hide">
<div class="top"><button onclick="logout()">Logout</button></div>
<div class="bal"><small>Balance</small><span id="bal">$0.00</span></div>
<div class="menu">
<button class="btn-primary" onclick="showDeposit()">Deposit</button>
<button class="btn-sec" onclick="showWithdraw()">Withdraw</button>
</div>
<div id="rec" class="rec"></div>
</div>

<div id="depositPage" class="hide">
<p style="color:#e94560;cursor:pointer;margin-bottom:15px" onclick="back()">&larr; Back</p>
<label>Deposit Amount</label>
<input type="number" id="depAmt" min="0.01" step="0.01" placeholder="0.00">
<button class="btn-primary" onclick="doDeposit()">Deposit</button>
</div>

<div id="withdrawPage" class="hide">
<p style="color:#e94560;cursor:pointer;margin-bottom:15px" onclick="back()">&larr; Back</p>
<label>Withdraw Amount</label>
<input type="number" id="wdAmt" min="0.01" step="0.01" placeholder="0.00">
<button class="btn-sec" onclick="doWithdraw()">Withdraw</button>
</div>
</div>

<script>
function msg(t,c){var e=document.getElementById('msg');e.textContent=t;e.className='msg show '+c}
function hide(e){document.querySelectorAll('.card>div').forEach(function(d){d.classList.add('hide')})}
function show(e){hide();document.getElementById(e).classList.remove('hide')}

function login(){
 var p=document.getElementById('pin').value;
 if(!p){msg('Enter PIN','err');return}
 fetch('/api/login',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'pin='+encodeURIComponent(p)})
 .then(function(r){return r.json()}).then(function(d){
  if(d.ok){fetchBal();show('menuPage')}else{msg(d.msg,'err')}
 }).catch(function(e){msg('Error: '+e.message,'err')})
}

function logout(){
 fetch('/api/logout').then(function(){show('loginPage');document.getElementById('pin').value=''})
}

function fetchBal(){
 fetch('/api/balance').then(function(r){return r.json()}).then(function(d){
  if(d.balance!==undefined)document.getElementById('bal').textContent='$'+d.balance.toFixed(2)
 }).catch(function(e){msg('Error: '+e.message,'err')})
}

function showDeposit(){document.getElementById('depAmt').value='';msg('','');show('depositPage');document.getElementById('depAmt').focus()}
function showWithdraw(){document.getElementById('wdAmt').value='';msg('','');show('withdrawPage');document.getElementById('wdAmt').focus()}
function back(){hide();show('menuPage')}

function doDeposit(){
 var a=document.getElementById('depAmt').value;
 fetch('/api/deposit',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'amount='+encodeURIComponent(a)})
 .then(function(r){return r.json()}).then(function(d){
  if(d.ok){msg(d.msg,'ok');fetchBal();document.getElementById('rec').textContent=d.msg;document.getElementById('rec').classList.add('show')}
  else{msg(d.msg,'err')}
 }).catch(function(e){msg('Error: '+e.message,'err')})
}

function doWithdraw(){
 var a=document.getElementById('wdAmt').value;
 fetch('/api/withdraw',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:'amount='+encodeURIComponent(a)})
 .then(function(r){return r.json()}).then(function(d){
  if(d.ok){msg(d.msg,'ok');fetchBal();document.getElementById('rec').textContent=d.msg;document.getElementById('rec').classList.add('show')}
  else{msg(d.msg,'err')}
 }).catch(function(e){msg('Error: '+e.message,'err')})
}

document.getElementById('pin').addEventListener('keydown',function(e){if(e.key==='Enter')login()});
document.getElementById('depAmt').addEventListener('keydown',function(e){if(e.key==='Enter')doDeposit()});
document.getElementById('wdAmt').addEventListener('keydown',function(e){if(e.key==='Enter')doWithdraw()});
</script>
</body>
</html>
""";
        respond(ex, 200, "text/html; charset=UTF-8", page);
    }
}
