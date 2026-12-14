package com.giwaov.mintrelay

import android.content.Context
import java.net.URL
import java.net.HttpURLConnection
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import java.util.TimeZone

fun now() = System.currentTimeMillis()/1000
fun date(sec:Long) = SimpleDateFormat("dd MMM yy · HH:mm 'UTC'",Locale.US).apply {
    timeZone = TimeZone.getTimeZone("UTC")
}.format(Date(sec*1000))
fun String.short() = take(4)+"…"+takeLast(4)
fun dollars(n:Long):String = when {
    n>=1_000_000_000 -> "$%.2fB".format(Locale.US,n/1e9)
    n>=1_000_000 -> "$%.2fM".format(Locale.US,n/1e6)
    n>=1000 -> "$%.1fK".format(Locale.US,n/1e3)
    n>0 -> "$"+n
    else -> "—"
}
fun usd(s:String) = "$"+s.toBigDecimal().round(java.math.MathContext(6)).stripTrailingZeros().toPlainString()
fun change(before:Double, after:Double) = "%+.1f%%".format(Locale.US,100*(after/before-1))
private fun market(mint:String,raw:String,cache:Boolean):Market {
    val obj=JSONObject(raw)
    require(obj.getString("mint")==mint)
    val price=obj.getString("price").toBigDecimal().stripTrailingZeros().toPlainString()
    require(price.length<=48 && price.toBigDecimal().signum()>0)
    val at=obj.getLong("at")
    return Market(mint,obj.getString("symbol"),price,at,obj.optLong("reserve",0),obj.optLong("volume",0),
        obj.getString("source"),cache||obj.optBoolean("stale")||now()-at !in 0L..600L)
}
suspend fun quote(context:Context,mint:String,local:Boolean):Market? = withContext(Dispatchers.IO){
    require(address(mint))
    val file=java.io.File(context.cacheDir,"quote-$mint")
    if(local) {
        return@withContext runCatching { market(mint,file.readText(),true) }.getOrNull()
            ?:runCatching { market(mint,context.assets.open("$mint.json").bufferedReader().use { it.readText() },true) }.getOrNull()
    }
    runCatching {
        val con=URL("https://mintrelay-giwaov.onrender.com/v1/$mint").openConnection() as HttpURLConnection
        con.connectTimeout=10000
        con.readTimeout=55000
        con.instanceFollowRedirects=false
        try {
            val raw=con.inputStream.bufferedReader().use { it.readText() }
            val result=market(mint,raw,false)
            runCatching { file.writeText(raw) }
            result
        } finally { con.disconnect() }
    }.getOrNull()
}
