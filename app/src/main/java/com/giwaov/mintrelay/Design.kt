package com.giwaov.mintrelay

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

val Paper = Color(0xFFF6F5EE)
val Ink = Color(0xFF113D32)
val Muted = Color(0xFF526861)
val Citrus = Color(0xFFECFEA5)
val Orange = Color(0xFFFF9658)
val Rose = Color(0xFF952E1A)
val Leaf = Color(0xFFDFE8DE)
val MintTheme = lightColorScheme(primary=Ink,onPrimary=Paper,background=Paper,onBackground=Ink,
    surface=Paper,onSurface=Ink,secondary=Muted,outline=Muted)
val mono = FontFamily.Monospace

@Composable fun Kicker(s:String,c:Color=Muted) {
    Text(s.uppercase(),color=c,fontFamily=mono,fontWeight=FontWeight.Bold,fontSize=11.sp,letterSpacing=1.sp)
}
@Composable fun Title(s:String) {
    Text(s,color=Ink,fontFamily=FontFamily.Serif,fontSize=38.sp,lineHeight=41.sp,letterSpacing=(-1).sp)
}
@Composable fun Hint(s:String,c:Color=Muted) {
    Text(s,color=c,fontSize=14.sp,lineHeight=19.sp)
}
@Composable fun Action(s:String,on:Boolean=true,primary:Boolean=true,click:()->Unit) {
    Button(onClick=click,enabled=on,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp),
        shape=RoundedCornerShape(16.dp),colors=ButtonDefaults.buttonColors(
        containerColor=if(primary) Ink else Leaf,contentColor=if(primary) Paper else Ink)) {
        Text(s,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
    }
}
@Composable fun Code(s:String,other:String="",color:Color=Ink) {
    val styled=buildAnnotatedString {
        s.forEachIndexed { i,c ->
            if (other.isNotBlank() && other.getOrNull(i)!=c)
                withStyle(SpanStyle(background=Orange,color=Ink,fontWeight=FontWeight.Bold)){ append(c) }
            else append(c)
        }
    }
    Text(styled,fontFamily=mono,color=color,fontSize=15.sp,lineHeight=22.sp,letterSpacing=0.15.sp)
}
@Composable fun QR(s:String) {
    val code=remember(s) {
        val img=QRCodeWriter().encode(s,BarcodeFormat.QR_CODE,640,640)
        val data=IntArray(640*640){if(img[it%640,it/640])Ink.toArgb() else Color.White.toArgb()}
        Bitmap.createBitmap(data,640,640,Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Image(code,contentDescription="Scan this signed mint card",modifier=Modifier.size(244.dp).clip(RoundedCornerShape(16.dp)))
}
@Composable fun Seal(mint:String) {
    val bits=remember(mint){java.security.MessageDigest.getInstance("SHA-256").digest(mint.toByteArray())}
    Canvas(Modifier.size(72.dp)) {
        val unit=size.width/9
        drawCircle(Citrus)
        for(i in 0..4)for(j in 0..2) {
            val value=bits[3*i+j].toInt() and 255
            if (value>60) for(k in setOf(j,4-j))
                drawCircle(if(value<129) Color(0xFFCC521E) else Ink,unit*.434f, Offset((2.5f+k)*unit,(i+2.5f)*unit))
        }
    }
}
@Composable fun Ticket(q:Market,old:Note?,busy:Boolean,source:()->Unit) {
    Column(Modifier.fillMaxWidth().background(Ink,RoundedCornerShape(25.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Kicker(if(q.cached)"Saved quote" else "Market quote",if(q.cached)Orange else Citrus)
                Text(q.symbol,color=Paper,fontSize=30.sp,fontWeight=FontWeight.Bold,letterSpacing=(-1).sp)
                Text(usd(q.price),color=Paper,fontFamily=mono,fontSize=17.sp)
            }
            Seal(q.mint)
        }
        HorizontalDivider(color=Paper.copy(alpha=.22f))
        Row {
            for ((name,n) in listOf("Pool reserve" to q.reserve,"24h DEX vol" to q.volume)) {
                Column(Modifier.weight(1f)){
                    Kicker(name,Leaf)
                    Text(dollars(n),color=Paper,fontWeight=FontWeight.Medium,fontSize=22.sp)
                }
            }
        }
        if(old!=null && !q.cached && q.at > old.at) {
            val move=change(old.price.toDouble(),q.price.toDouble())
            val depth=if(old.reserve>0&&q.reserve>0)"  ·  Pools "+change(old.reserve.toDouble(),q.reserve.toDouble()) else ""
            Hint("Vs sender’s figures\nPrice $move$depth",Citrus)
        }
        Column {
            Text(date(q.at)+if(busy)"  •  refreshing" else "",color=Leaf,fontSize=12.sp)
            Text("Data provided by CoinGecko ↗",color=Citrus,fontSize=13.sp,modifier=Modifier.clickable(onClick=source).padding(vertical=5.dp))
            Text(q.source+" price  ·  Pools via GeckoTerminal",color=Leaf,fontSize=11.sp)
        }
    }
}
