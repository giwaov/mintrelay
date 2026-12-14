import test from 'node:test'
import assert from 'node:assert/strict'
import {valid,quote,server} from './proxy.mjs'
const m='SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3'
test('address length and alphabet',()=>{
 assert.ok(valid(m));for(const s of [m+'Z','1'.repeat(33),'0'+m.slice(1),'../'+m])assert.ok(!valid(s))
})
test('exact contract only',async()=>{
 const get=async()=>Response.json({[m.toLowerCase()]:{usd:10},data:{attributes:{address:m.toLowerCase(),price_usd:10}}})
 await assert.rejects(quote(m,get))
})
test('CoinGecko price, matching DEX reserve and timestamp',async()=>{
 const q=await quote(m,async()=>Response.json({[m]:{usd:0.02,last_updated_at:123},data:{attributes:{address:m,price_usd:10,total_reserve_in_usd:'9'}}}))
 assert.equal(q.price,'0.02');assert.equal(q.reserve,9);assert.equal(q.at,123)
})
test('invalid input never reaches upstream',async()=>{
 const s=server().listen(0,'127.0.0.1');await new Promise(r=>s.once('listening',r))
 try{assert.equal((await fetch('http://127.0.0.1:'+s.address().port+'/v1/invalid')).status,400)}finally{s.close()}
})
