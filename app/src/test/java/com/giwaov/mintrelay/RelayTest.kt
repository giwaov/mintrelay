package com.giwaov.mintrelay

import org.junit.Test

class RelayTest {
    // Public verification vector generated independently with Node crypto.sign.
    private val valid = Note(SKR,"FpQyU8TPismmynoVTjBLJLDUFTWustXgC6neLmqsybec","0.01",1797240644,123,1797240680,"4rDqnPW1PvzzK17eNyRxo4h5ULzX9ic5PQ2hYQrMn1fiHa73Ap1LAYd6p38uN19CLBvtpuxGcGQcrfb1Z7c1EZrD")
    @Test fun roundTrip() {
        check(valid.verified())
        check(readNote(valid.wire())==valid)
    }
    @Test fun walletEnvelope() {
        val body = valid.body().encodeToByteArray()
        val sig = bytes(valid.signature,64)
        check(walletSignature(body,body+sig).contentEquals(sig))
        check(walletSignature(body,sig).contentEquals(sig))
    }
    @Test fun rejectWrongPayloadAndLength() {
        val body = valid.body().encodeToByteArray()
        val sig = bytes(valid.signature,64)
        val other = valid.copy(price="0.02").body().encodeToByteArray()
        for (response in listOf(other+sig,body+sig+sig,sig.copyOf(63),body+sig.copyOf(63))) {
            check(runCatching { walletSignature(body,response) }.isFailure)
        }
    }
    @Test fun tampering() {
        listOf(valid.copy(mint=BONK),valid.copy(reserve=200),valid.copy(price="1"),valid.copy(signed=1797240800),valid.copy(from=SKR)).forEach {
            check(!it.verified() && readNote(it.wire())==null)
        }
        check(readNote(valid.wire()+"\nextra")==null)
        check(readNote(valid.wire().replace("Reference only","Reference"))==null)
        check(readNote("X".repeat(10000))==null)
        check(extract(valid.wire().replace(SKR,BONK))==null)
    }
    @Test fun base58AndLinks() {
        check(address(SKR) && address(BONK) && address(WSOL))
        check(address("1".repeat(32)) && !address("1".repeat(33)))
        check(!address("0"+SKR.drop(1)))
        check(extract("https://solscan.io/token/"+SKR)==SKR)
        check(extract("https://solscan.io.evil/token/"+SKR)==null)
        check(difference(SKR,SKR)==null && difference(SKR,SKR.dropLast(1))==SKR.lastIndex)
        check(difference(SKR,SKR.replaceRange(15,16,"a"))==15)
    }
}
