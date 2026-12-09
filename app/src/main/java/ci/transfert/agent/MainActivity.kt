package ci.transfert.agent

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE),
            101
        )

        val webView = WebView(this)
        setContentView(webView)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
        }

        webView.addJavascriptInterface(AndroidBridge(this), "AndroidNative")
        webView.webViewClient = WebViewClient()
        
        webView.loadUrl("https://transfert-ci-go.base44.app")
    }
}

class AndroidBridge(private val activity: AppCompatActivity) {
    @JavascriptInterface
    fun lancerUssd(codeUssd: String, simSlot: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (ActivityCompat.checkSelfPermission(activity, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(activity, "Autorisation d'appel manquante", Toast.LENGTH_LONG).show()
            return
        }

        val subManager = activity.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
        val targetSub = subManager.activeSubscriptionInfoList?.find { it.simSlotIndex == simSlot }

        if (targetSub == null) {
            Toast.makeText(activity, "Carte SIM introuvable sur le port ${simSlot + 1}", Toast.LENGTH_SHORT).show()
            return
        }

        val baseTelephony = activity.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val simTelephony = baseTelephony.createForSubscriptionId(targetSub.subscriptionId)

        simTelephony.sendUssdRequest(codeUssd, object : TelephonyManager.UssdResponseCallback() {
            override fun onReceiveUssdResponse(tm: TelephonyManager, req: String, res: CharSequence) {
                Toast.makeText(activity, "Réussi : $res", Toast.LENGTH_LONG).show()
            }
            override fun onReceiveUssdResponseFailed(tm: TelephonyManager, req: String, code: Int) {
                Toast.makeText(activity, "Échec USSD (Erreur $code)", Toast.LENGTH_LONG).show()
            }
        }, Handler(Looper.getMainLooper()))
    }
}
