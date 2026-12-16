package com.kicklite.presentation.webprobe

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

private const val HOOK_JS = """
(function(){
 if(window.__klHook) return; window.__klHook=true;
 var RX=/level|xp|exp\b|streak|reward|points|tier|rank/i;
 function scan(o,path,out,d){ if(out.length>10||d>6||o==null) return;
  if(Array.isArray(o)){ for(var i=0;i<Math.min(o.length,3);i++) scan(o[i],path+'['+i+']',out,d+1); return; }
  if(typeof o==='object'){ for(var k in o){ var p=path?path+'.'+k:k; var v=o[k];
    if(RX.test(k)&&(typeof v==='number'||typeof v==='boolean'||(typeof v==='string'&&v.length<40))) out.push(p+'='+v);
    if(v&&typeof v==='object') scan(v,p,out,d+1); } } }
 function rep(u,s,t){ try{ var out=[]; if(t&&t.length<1500000){ scan(JSON.parse(t),'',out,0); } KLProbe.report(String(u),s,out.join(' | ')); }catch(e){ KLProbe.report(String(u),s,''); } }
 var of=window.fetch;
 window.fetch=function(){ var a=arguments; var u=(typeof a[0]==='string')?a[0]:((a[0]&&a[0].url)||'');
  return of.apply(this,a).then(function(r){ try{ r.clone().text().then(function(t){ rep(u,r.status,t); }); }catch(e){} return r; }); };
 var ox=XMLHttpRequest.prototype.open, os=XMLHttpRequest.prototype.send;
 XMLHttpRequest.prototype.open=function(m,u){ this.__u=u; return ox.apply(this,arguments); };
 XMLHttpRequest.prototype.send=function(){ var x=this; x.addEventListener('load',function(){ try{ rep(x.__u,x.status,x.responseText); }catch(e){} }); return os.apply(this,arguments); };
})();
"""

/**
 * Beta "level finder": sign in on the real kick.com inside the app, browse your profile / rewards pages and
 * this screen lists which of Kick's own requests contain level / XP / streak style fields.
 * Nothing leaves the phone and cookies or tokens are never logged.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebProbeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val log = remember { mutableStateListOf<String>() }
    val matches = remember { mutableStateListOf<String>() }
    var web: WebView? = null

    val bridge = remember {
        object {
            @JavascriptInterface
            fun report(url: String, status: Int, found: String) {
                val path = url.substringBefore('?').substringAfter("kick.com")
                if (!path.contains("/api/") && !path.contains("graphql")) return
                val line = "$status $path" + if (found.isNotEmpty()) "\n   → $found" else ""
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    if (found.isNotEmpty()) {
                        if (matches.none { it == line }) matches.add(0, line)
                    } else if (log.none { it == line }) {
                        log.add(0, line)
                        if (log.size > 60) log.removeAt(log.size - 1)
                    }
                }
            }
        }
    }

    BackHandler { if (web?.canGoBack() == true) web?.goBack() else onBack() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back") }
            Text("Level finder (beta)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                val text = "MATCHES\n" + matches.joinToString("\n") + "\n\nOTHER API CALLS\n" + log.joinToString("\n")
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("level finder", text))
            }) { Icon(Icons.Default.ContentCopy, "Copy results") }
        }
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.userAgentString = settings.userAgentString.replace("; wv", "")
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    addJavascriptInterface(bridge, "KLProbe")
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                            view.evaluateJavascript(HOOK_JS, null)
                        }
                        override fun onPageFinished(view: WebView, url: String?) {
                            view.evaluateJavascript(HOOK_JS, null)
                        }
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = false
                    }
                    loadUrl("https://kick.com/")
                    web = this
                }
            }
        )
        Column(
            Modifier.fillMaxWidth().height(230.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(10.dp)
        ) {
            Text(
                "Sign in, then open your profile, rewards or any page that shows your level. Matches appear here.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                items(matches) { Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFF53FC18)) }
                items(log) { Text(it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}
