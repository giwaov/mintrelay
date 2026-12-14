package com.giwaov.mintrelay

import java.math.BigInteger
import org.bouncycastle.math.ec.rfc8032.Ed25519

const val SKR = "SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3"
const val BONK = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263"
const val WSOL = "So11111111111111111111111111111111111111112"
const val HEADER = "MintRelay v1 / Solana mainnet"
private const val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

fun bytes(s: String, size: Int): ByteArray {
    require(s.length in size..(size*138/100+1))
    var x = BigInteger.ZERO
    for (c in s) {
        val digit = alphabet.indexOf(c)
        require(digit >= 0)
        x = x * BigInteger.valueOf(58) + BigInteger.valueOf(digit.toLong())
    }
    val b = x.toByteArray().dropWhile { it == 0.toByte() }.toByteArray()
    val zeros = s.takeWhile { it == '1' }.length
    require(b.size + zeros == size)
    return ByteArray(zeros) + b
}

fun address(s: String) = runCatching { bytes(s,32) }.isSuccess
fun difference(expected: String, other: String): Int? {
    val n = minOf(expected.length,other.length)
    return (0 until n).firstOrNull { expected[it] != other[it] }
        ?: n.takeUnless { expected.length == other.length }
}

data class Market(val mint:String, val symbol:String, val price:String, val at:Long,
                  val reserve:Long, val volume:Long, val source:String, val cached:Boolean)

data class Note(val mint:String, val from:String, val price:String, val at:Long,
                val reserve:Long, val signed:Long, val signature:String = "") {
    fun body() = listOf(HEADER,"Mint $mint","From $from","USD $price","Quote UTC sec $at",
        "Pool USD $reserve","Signed UTC sec $signed","Reference only").joinToString("\n")
    fun wire() = body()+"\nProof "+signature
    fun verified(): Boolean = runCatching {
        require(address(mint) && price.length <= 48 && price.matches(Regex("[0-9]+(\\.[0-9]+)?")))
        require(price.toBigDecimal().signum() > 0 && reserve >= 0 && at in 1..4102444800L && signed in 1..4102444800L)
        val message = body().encodeToByteArray()
        val key = bytes(from,32)
        Ed25519.validatePublicKeyFull(key,0) &&
            Ed25519.verify(bytes(signature,64),0,key,0,message,0,message.size)
    }.getOrDefault(false)
}

fun readNote(input:String):Note? = runCatching {
    require(input.length <= 720)
    val lines = input.lines()
    require(lines.size == 9)
    fun field(i:Int) = lines[i].substringAfterLast(' ')
    val n = Note(field(1),field(2),field(3),field(4).toLong(),field(5).toLong(),field(6).toLong(),field(8))
    require(n.wire()==input && n.verified())
    n
}.getOrNull()

// Only accept single addresses and specific token pages. Never extract a fallback
// address from a failed signature or open untrusted links.
fun extract(input:String):String? {
    val raw = input.trim()
    if (address(raw)) return raw
    val pattern = Regex("""https://(?:solscan\.io/token/|(?:www\.)?geckoterminal\.com/solana/tokens/|(?:www\.)?coingecko\.com/en/coins/solana/contract/|explorer\.solana\.com/address/)([A-Za-z0-9]{32,44})/?""")
    return pattern.matchEntire(raw)?.groupValues?.get(1)?.takeIf(::address)
}

// MWA signMessages returns message || signature for a single signer.
// A detached response is also valid. Always check the Ed25519 signature
// against the original bytes and selected wallet before displaying a card.
fun walletSignature(message: ByteArray, response: ByteArray): ByteArray {
    if (response.size == 64) return response.copyOf()
    require(response.size == message.size + 64)
    require(response.copyOfRange(0, message.size).contentEquals(message))
    return response.copyOfRange(message.size, response.size)
}
