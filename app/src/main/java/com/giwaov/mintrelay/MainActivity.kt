package com.giwaov.mintrelay

import android.content.*
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.solanamobile.seekerconnect.compose.SeekerConnectDialogs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val incoming=if(intent.action==Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT)?.take(800).orEmpty() else ""
        setContent {
            val vm:MainViewModel=viewModel()
            MaterialTheme(colorScheme=MintTheme) {
                Surface(modifier=Modifier.fillMaxSize()) { Relay(vm,incoming) }
                SeekerConnectDialogs(vm.dialogs)
            }
        }
    }

    @Composable private fun Relay(vm:MainViewModel,incoming:String) {
        val wallet by vm.uiState.collectAsStateWithLifecycle()
        val prefs=remember { getSharedPreferences("local",MODE_PRIVATE) }
        var pinned by remember { mutableStateOf(prefs.getString("pinned",null)) }
        var entry by rememberSaveable { mutableStateOf(incoming) }
        var mint by rememberSaveable { mutableStateOf("") }
        var wire by rememberSaveable { mutableStateOf("") }
        val note=remember(wire) { if(wire.isBlank()) null else readNote(wire) }
        var pending by remember { mutableStateOf<Note?>(null) }
        var err by rememberSaveable { mutableStateOf("") }
        var compare by rememberSaveable { mutableStateOf("") }
        var checking by rememberSaveable { mutableStateOf(false) }
        var revision by remember { mutableIntStateOf(0) }
        var price by remember(mint) { mutableStateOf<Market?>(null) }
        var loading by remember(mint) { mutableStateOf(false) }
        val scroll=rememberScrollState()
        var toCompare by rememberSaveable { mutableStateOf(false) }
        fun open(value:String) {
            val text=value.trim().replace("\r\n","\n")
            val signed=readNote(text)
            val id=signed?.mint ?: extract(text)
            if(id==null) {
                err=if(text.contains("MintRelay")||text.contains("Proof ")) "Card rejected. The signature or content is invalid." else "Enter one Solana mint, a Solscan token link or a signed card."
                return
            }
            mint=id
            wire=signed?.wire().orEmpty()
            err=""
            compare=""
            checking=false
            entry=""
            revision++
        }
        fun home() { mint="";wire="";checking=false;compare="";err="";pending=null }
        val scan=rememberLauncherForActivityResult(ScanContract()) { result ->
            result.contents?.let {
                if(toCompare)compare=it.take(800) else open(it.take(800))
            }
        }
        fun camera(against:Boolean) {
            toCompare=against
            scan.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(if(against)"Scan the other mint" else "Scan a mint or signed card")
                .setBeepEnabled(false).setOrientationLocked(false))
        }
        fun copy(s:String) {
            getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Solana mint",s))
            Toast.makeText(this,"Mint copied",Toast.LENGTH_SHORT).show()
        }
        LaunchedEffect(Unit) { if(incoming.isNotBlank() && mint.isBlank() && entry==incoming)open(incoming) }
        LaunchedEffect(mint,revision) {
            if(mint.isBlank())return@LaunchedEffect
            loading=true
            price=quote(applicationContext,mint,true)
            val fresh=quote(applicationContext,mint,false)
            if(fresh!=null) price=fresh
            loading=false
        }
        LaunchedEffect(mint,wire,checking){scroll.scrollTo(0)}
        LaunchedEffect(err) { if (err.isNotBlank()) scroll.scrollTo(0) }
        LaunchedEffect(wallet.message,wallet.isLoading) {
            val message=wallet.message ?: return@LaunchedEffect
            if(wallet.isLoading)return@LaunchedEffect
            val request=pending
            pending=null
            if(request!=null && message.startsWith("Signature: ")) {
                val complete=request.copy(signature=message.substringAfter("Signature: "))
                if(complete.mint==mint && complete.verified())open(complete.wire())
                else err="The wallet response could not be verified."
            } else if(!message.startsWith("Signature: "))err=message
        }
        BackHandler(enabled=mint.isNotBlank()) { if(checking)checking=false else home() }
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(scroll)
            .padding(horizontal=21.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.fillMaxWidth()) {
                Image(remember { android.graphics.BitmapFactory.decodeResource(resources,R.drawable.mark).asImageBitmap() },
                    null,Modifier.size(30.dp).border(1.dp,Ink))
                Spacer(Modifier.width(9.dp))
                Text("MintRelay",fontSize=20.sp,letterSpacing=(-0.7).sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if(mint.isNotEmpty()) TextButton(onClick={if(checking)checking=false else home()}) {
                    Text(if(checking)"Back" else "New check")
                } else Kicker("Solana")
            }
            HorizontalDivider(color=Ink.copy(alpha=.25f))
            if(err.isNotBlank())Hint(err,Rose)
            val q=price
            when {
                mint.isBlank() -> {
                    Spacer(Modifier.height(6.dp))
                    Title("Which mint\ndid they mean?")
                    Hint("Check the address behind a ticker. Share the exact one with your wallet signature.")
                    Action("Scan a QR code"){camera(false)}
                    OutlinedTextField(value=entry,onValueChange={entry=it.take(800);err=""},
                        label={Text("Paste mint, link or signed card")},maxLines=4,
                        shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth())
                    if(entry.isNotBlank())Action("Check address"){open(entry)}
                    Spacer(Modifier.height(3.dp))
                    Kicker("Explore a mint")
                    Column(Modifier.background(Leaf,RoundedCornerShape(22.dp))) {
                        for ((name,id) in listOf("Seeker  ·  SKR" to SKR,"Bonk  ·  BONK" to BONK,"Wrapped SOL" to WSOL)) {
                            Row(Modifier.fillMaxWidth().clickable{open(id)}.padding(horizontal=18.dp,vertical=19.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Text(name,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                                Text(id.short()+"  →",fontFamily=mono,fontSize=13.sp)
                            }
                        }
                    }
                    Hint("No swap or transfer. A signature shows who shared an address. It cannot tell you whether a token is safe.")
                    if(wallet.address!=null)TextButton(onClick={vm.disconnect()}){Text("Disconnect "+wallet.address.orEmpty().short())}
                    if(pinned!=null)TextButton(onClick={prefs.edit().remove("pinned").apply();pinned=null}){Text("Forget sender "+pinned.orEmpty().short())}
                }
                checking -> {
                    Title("Compare mints")
                    Kicker(if(note==null)"Reference mint" else "Signed mint")
                    Code(mint)
                    OutlinedTextField(value=compare,onValueChange={compare=it.take(800)},label={Text("Paste the other address")},
                        shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth(),maxLines=5)
                    Action("Scan the other QR",primary=false){camera(true)}
                    val other=remember(compare) { extract(compare) ?: readNote(compare.trim())?.mint }
                    if(other!=null) {
                        val diff=difference(mint,other)
                        Column(Modifier.fillMaxWidth().background(if(diff==null)Citrus else androidx.compose.ui.graphics.Color(0xFFFFE3CF),
                            RoundedCornerShape(22.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                            Text(if(diff==null)"Exact match" else "Different mint",fontWeight=FontWeight.Bold,fontSize=23.sp)
                            if(diff!=null) {
                                Hint("First difference at character "+(diff+1)+". Check the source before continuing.",Rose)
                                Kicker("Reference")
                                Code(mint,other)
                                Kicker("Received")
                                Code(other,mint)
                            } else Hint("Every character matches the reference. Token safety is a separate question.")
                        }
                    } else if(compare.isNotBlank())Hint("Invalid address or signature.",Rose)
                    if(compare.isEmpty())TextButton(onClick={compare=mint.replaceRange(15,16,if(mint[15]=='a')"b" else "a")}) {
                        Text("Try a one-letter change")
                    }
                }
                else -> {
                    if(note!=null){
                        Kicker("Signature verified  /  Ed25519",Ink)
                        Title(if(note.from==wallet.address)"Ready to share" else "Signed mint")
                        Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){QR(wire)}
                        Action("Share signed card"){
                            val send=Intent(Intent.ACTION_SEND).apply { type="text/plain";putExtra(Intent.EXTRA_TEXT,wire) }
                            startActivity(Intent.createChooser(send,"Share signed card"))
                        }
                        Kicker("Sender  /  "+date(note.signed))
                        Code(note.from)
                        when {
                            note.from==pinned -> Hint("Matches your pinned sender.")
                            pinned!=null -> Hint("Different wallet from your pinned sender.",Rose)
                            else -> {
                                Hint("Confirm this wallet with the sender separately. Anyone can sign a card.")
                                TextButton(onClick={pinned=note.from;prefs.edit().putString("pinned",note.from).apply()}){Text("Pin this sender on this device")}
                            }
                        }
                        Hint("Data provided by CoinGecko · sender’s snapshot · "+usd(note.price)+" · pools "+dollars(note.reserve)+"\n"+date(note.at)+
                            "\nSender-reported figures. The signature covers the message, not the accuracy of the quote.")
                    } else Title("Mint details")
                    if(q!=null)Ticket(q,note,loading) {
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://www.coingecko.com/"))) }
                    } else if(loading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Hint("Looking up this mint on CoinGecko. The free service may take a moment to wake.")
                    } else Hint("No market quote available. Check the mint or retry.",Rose)
                    if(q?.cached==true)Hint("Historical figures only. Refresh for a newer quote.",Rose)
                    Kicker("Solana  /  Mainnet mint")
                    Code(mint)
                    if(mint==SKR)Hint("Matches the built-in Seeker (SKR) mint.")
                    else if(q?.symbol=="SKR")Hint("This is a different address from the built-in SKR mint.",Rose)
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                        TextButton(onClick={copy(mint)}){Text("Copy mint")}
                        TextButton(onClick={revision++},enabled=!loading){Text("Refresh quote")}
                    }
                    Action("Compare addresses",primary=false){checking=true;compare=""}
                    if(note==null){
                        val who=wallet.address
                        if(who==null)Action("Connect wallet",!wallet.isLoading){err="";vm.connect(this@MainActivity)}
                        else {
                            Kicker("Signing as  /  Devnet wallet")
                            Code(who)
                            Action("Sign mint card",!wallet.isLoading && q!=null){
                                if(q!=null){
                                    err=""
                                    val next=Note(mint,who,q.price,q.at,q.reserve,now())
                                    pending=next
                                    vm.signMessage(this@MainActivity,next.body())
                                }
                            }
                            TextButton(onClick={vm.disconnect()}){Text("Disconnect")}
                        }
                        Hint("Message only. The card includes the mint, public wallet, price, pool reserves and timestamps. No funds move.")
                    }
                }
            }
            Spacer(Modifier.height(15.dp))
        }
    }
}
