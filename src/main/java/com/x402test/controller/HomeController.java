package com.x402test.controller;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HomeController {

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> home() {
        return ResponseEntity.ok(
                "<!DOCTYPE html>" +
                "<html lang=\"en\">" +
                "<head>" +
                "<meta charset=\"UTF-8\">" +
                "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">" +
                "<title>402 Payment Demo</title>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/sockjs-client/1.6.1/sockjs.min.js\"></script>" +
                "<script src=\"https://cdnjs.cloudflare.com/ajax/libs/stomp.js/2.3.3/stomp.min.js\"></script>" +
                "<style>" +
                "  * { margin:0; padding:0; box-sizing:border-box; }" +
                "  body { font-family:system-ui,sans-serif; background:#f0f2f5; min-height:100vh; display:flex; align-items:center; justify-content:center; }" +
                "  .card { background:white; border-radius:12px; box-shadow:0 4px 24px rgba(0,0,0,0.1); padding:2.5rem; max-width:500px; width:90%; text-align:center; }" +
                "  .card h1 { font-size:1.5rem; margin-bottom:0.5rem; color:#1f2937; }" +
                "  .card p { color:#6b7280; margin-bottom:1.5rem; font-size:0.95rem; }" +
                "  .btn { display:inline-block; border:none; border-radius:8px; padding:14px 32px; font-size:1rem; font-weight:600; cursor:pointer; transition:all 0.2s; text-decoration:none; }" +
                "  .btn-primary { background:#4f46e5; color:white; }" +
                "  .btn-primary:hover { background:#4338ca; }" +
                "  .btn-primary:disabled { background:#9ca3af; cursor:not-allowed; }" +
                "  .btn-success { background:#16a34a; color:white; }" +
                "  .btn-success:hover { background:#15803d; }" +
                "  .btn-outline { background:white; color:#4f46e5; border:2px solid #4f46e5; }" +
                "  .btn-outline:hover { background:#eef2ff; }" +
                "  #result { margin-top:1.5rem; display:none; }" +
                "  #result.visible { display:block; }" +
                "  .loader { width:28px; height:28px; border:3px solid #e0e0e0; border-top:3px solid #4f46e5; border-radius:50%; animation:spin 0.8s linear infinite; margin:1rem auto 0; }" +
                "  @keyframes spin { to { transform:rotate(360deg); } }" +
                "  .payment-box { background:#fef3c7; border:1px solid #fcd34d; border-radius:8px; padding:1.25rem; margin-top:1rem; }" +
                "  .payment-box p { margin-bottom:0.75rem; color:#92400e; font-weight:500; }" +
                "  .payment-box code { display:block; background:#fffbeb; padding:0.5rem; border-radius:4px; font-size:0.8rem; word-break:break-all; margin-bottom:0.75rem; color:#78350f; }" +
                "  .success-box { background:#dcfce7; border:1px solid #86efac; border-radius:8px; padding:1.25rem; margin-top:1rem; }" +
                "  .success-box p { color:#166534; }" +
                "  .error-box { background:#fee2e2; border:1px solid #fca5a5; border-radius:8px; padding:1.25rem; margin-top:1rem; }" +
                "  .error-box p { color:#991b1b; }" +
                "  .websocket-status { font-size:0.8rem; color:#9ca3af; margin-top:1rem; }" +
                "  .websocket-status.connected { color:#16a34a; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class=\"card\">" +
                "  <h1>402 Payment Required Demo</h1>" +
                "  <p>Click the button below to request a protected resource. If unpaid, you'll get a payment link.</p>" +
                "  <button id=\"resourceBtn\" class=\"btn btn-primary\" onclick=\"requestResource()\">Access Resource</button>" +
                "  <div id=\"loading\" class=\"loader\" style=\"display:none;\"></div>" +
                "  <div id=\"result\"></div>" +
                "  <div id=\"wsStatus\" class=\"websocket-status\"></div>" +
                "  <button id=\"resetBtn\" class=\"btn btn-outline\" style=\"display:none;margin-top:1rem;\" onclick=\"resetPage()\">Try Another Request</button>" +
                "</div>" +
                "<script>" +
                "var wsSessionId = null;" +
                "var stompClient = null;" +
                "var paymentUrl = null;" +
                "var currentTxnId = null;" +
                "" +
                "function showLoading() {" +
                "  document.getElementById('resourceBtn').disabled = true;" +
                "  document.getElementById('loading').style.display = 'block';" +
                "  document.getElementById('result').classList.remove('visible');" +
                "  document.getElementById('result').innerHTML = '';" +
                "  document.getElementById('resetBtn').style.display = 'none';" +
                "  wsSessionId = null;" +
                "  if (stompClient) { try { stompClient.disconnect(); } catch(e) {} stompClient = null; }" +
                "  document.getElementById('wsStatus').textContent = '';" +
                "  document.getElementById('wsStatus').classList.remove('connected');" +
                "}" +
                "" +
                "function hideLoading() {" +
                "  document.getElementById('resourceBtn').disabled = false;" +
                "  document.getElementById('loading').style.display = 'none';" +
                "}" +
                "" +
                "function connectWebSocket(sessionId) {" +
                "  wsSessionId = sessionId;" +
                "  var socket = new SockJS('/ws');" +
                "  stompClient = Stomp.over(socket);" +
                "  stompClient.connect({}, function() {" +
                "    document.getElementById('wsStatus').textContent = 'Live - listening for payment...';" +
                "    document.getElementById('wsStatus').classList.add('connected');" +
                "    stompClient.subscribe('/topic/payment/' + sessionId, function(msg) {" +
                "      var data = JSON.parse(msg.body);" +
                "      showPaidResult(data.transaction_id);" +
                "    });" +
                "  }, function() {" +
                "    document.getElementById('wsStatus').textContent = 'WebSocket disconnected';" +
                "    document.getElementById('wsStatus').classList.remove('connected');" +
                "  });" +
                "}" +
                "" +
                "function requestResource() {" +
                "  showLoading();" +
                "  fetch('/resource')" +
                "    .then(function(r) { return r.json().then(function(body) { return {status:r.status,body:body}; }); })" +
                "    .then(function(resp) {" +
                "      hideLoading();" +
                "      var resultDiv = document.getElementById('result');" +
                "      resultDiv.classList.add('visible');" +
                "" +
                "      if (resp.status === 200) {" +
                "        showPaidResult(resp.body.transaction_id);" +
                "      } else if (resp.status === 402) {" +
                "        sessionData = resp.body;" +
"        paymentUrl = sessionData.payment_link;" +
                "        var html = '<div class=\"payment-box\">';" +
                "        html += '<p>&#128179; Payment Required - $10.00</p>';" +
                "        if (sessionData.note) {" +
                "          html += '<code>' + escapeHtml(sessionData.note) + '</code>';" +
                "        }" +
                "        html += '<button id=\"payLink\" class=\"btn btn-success\" onclick=\"openPaymentWindow()\">Pay Now</button>';" +
                "        html += '</div>';" +
                "        if (sessionData.note) {" +
                "          html += '<p style=\"font-size:0.8rem;color:#6b7280;margin-top:0.75rem;\">Session: ' + escapeHtml(sessionData.session) + '</p>';" +
                "        }" +
                "        resultDiv.innerHTML = html;" +
                "        document.getElementById('resetBtn').style.display = 'inline-block';" +
                "        if (sessionData.session) {" +
                "          connectWebSocket(sessionData.session);" +
                "        }" +
                "      } else {" +
                "        resultDiv.innerHTML = '<div class=\"error-box\"><p>Unexpected response (HTTP ' + resp.status + ')</p></div>';" +
                "        document.getElementById('resetBtn').style.display = 'inline-block';" +
                "      }" +
                "    })" +
                "    .catch(function(err) {" +
                "      hideLoading();" +
                "      var resultDiv = document.getElementById('result');" +
                "      resultDiv.classList.add('visible');" +
                "      resultDiv.innerHTML = '<div class=\"error-box\"><p>Error: ' + escapeHtml(err.message) + '</p></div>';" +
                "      document.getElementById('resetBtn').style.display = 'inline-block';" +
                "    });" +
                "}" +
                "" +
                "function showPaidResult(txnId) {" +
                "  var resultDiv = document.getElementById('result');" +
                "  resultDiv.classList.add('visible');" +
                "  resultDiv.innerHTML = '<div class=\"success-box\">' +" +
                "    '<p>&#9989; Payment Successful!</p>' +" +
                "    '<p style=\"font-size:0.85rem;margin-top:0.5rem;\">Transaction ID: <strong>' + escapeHtml(txnId) + '</strong></p>' +" +
                "    '<button class=\"btn btn-primary\" onclick=\"fetchResource()\" style=\"margin-top:1rem;\">View Resource</button>' +" +
                "    '<div id=\"resourceData\" style=\"margin-top:1rem;\"></div>' +" +
                "  '</div>';" +
                "  currentTxnId = txnId;" +
                "  document.getElementById('resetBtn').style.display = 'inline-block';" +
                "  document.getElementById('wsStatus').textContent = 'Payment received!';" +
                "}" +
                "" +
                "function openPaymentWindow() {" +
                "  if (!paymentUrl) return;" +
                "  var w = 500, h = 700;" +
                "  var left = (screen.width - w) / 2;" +
                "  var top = (screen.height - h) / 2;" +
                "  var popup = window.open(paymentUrl, 'paymentPopup', 'width=' + w + ',height=' + h + ',left=' + left + ',top=' + top + ',scrollbars=yes,resizable=yes');" +
                "  if (popup) { popup.focus(); }" +
                "}" +
                "" +
                "function fetchResource() {" +
                "  if (!currentTxnId) return;" +
                "  var dataDiv = document.getElementById('resourceData');" +
                "  dataDiv.innerHTML = '<div class=\"loader\"></div>';" +
                "  fetch('/resource?transaction_id=' + encodeURIComponent(currentTxnId))" +
                "    .then(function(r) { return r.json(); })" +
                "    .then(function(data) {" +
                "      dataDiv.innerHTML = '<div style=\"background:#f0fdf4;border:1px solid #86efac;border-radius:8px;padding:1rem;text-align:left;margin-top:0.5rem;\">' +" +
                "        '<h3 style=\"margin:0 0 0.75rem 0;color:#166534;font-size:1rem;\">Protected Resource</h3>' +" +
                "        '<table style=\"width:100%;border-collapse:collapse;\">' +" +
                "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;width:100px;\">Status</td><td style=\"padding:6px 8px;color:#166534;font-weight:600;\">' + (data.success ? '&#9989; Success' : 'Failed') + '</td></tr>' +" +
                "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;\">Data</td><td style=\"padding:6px 8px;font-size:0.9rem;font-weight:500;\">' + escapeHtml(data.data) + '</td></tr>' +" +
                "        '<tr><td style=\"padding:6px 8px;color:#6b7280;font-size:0.85rem;\">Txn ID</td><td style=\"padding:6px 8px;font-family:monospace;font-size:0.8rem;\">' + escapeHtml(data.transaction_id) + '</td></tr>' +" +
                "        '</table></div>';" +
                "    })" +
                "    .catch(function(err) {" +
                "      dataDiv.innerHTML = '<div style=\"background:#fee2e2;border:1px solid #fca5a5;border-radius:8px;padding:0.75rem;margin-top:0.5rem;color:#991b1b;font-size:0.85rem;\">Error loading resource</div>';" +
                "    });" +
                "}" +
                "" +
                "function resetPage() {" +
                "  document.getElementById('result').classList.remove('visible');" +
                "  document.getElementById('result').innerHTML = '';" +
                "  document.getElementById('resetBtn').style.display = 'none';" +
                "  wsSessionId = null;" +
                "  if (stompClient) { try { stompClient.disconnect(); } catch(e) {} stompClient = null; }" +
                "  document.getElementById('wsStatus').textContent = '';" +
                "  document.getElementById('wsStatus').classList.remove('connected');" +
                "}" +
                "" +
                "function escapeHtml(str) {" +
                "  if (!str) return '';" +
                "  return String(str).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/\"/g,'&quot;');" +
                "}" +
                "</script>" +
                "</body>" +
                "</html>"
        );
    }
}
