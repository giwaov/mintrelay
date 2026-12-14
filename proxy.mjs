import http from 'node:http'
import {pathToFileURL} from 'node:url'
import {readFileSync} from 'node:fs'
const base='https://api.coingecko.com/api/v3'
const alphabet='123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz'
export function valid(m) {
 if(!/^[1-9A-HJ-NP-Za-km-z]{32,44}$/.test(m))return false
 let x=0n
 for(const c of m)x=x*58n+BigInt(alphabet.indexOf(c))
 return m.match(/^1*/)[0].length+(x?Math.ceil(x.toString(16).length/2):0)===32
}
const num=v=>Number.isFinite(+v)&&+v>0?+v:null
export async function quote(m,get=fetch) {
 const cg=async path=>{
  const key=process.env.COINGECKO_DEMO_KEY
  const r=await get(base+path,{headers:key?{'x-cg-demo-api-key':key}:{},signal:AbortSignal.timeout(7000),redirect:'error'})
  if(!r.ok)throw Error('CoinGecko '+r.status)
  return r.json()
 }
 const simple=async()=>{
  const q=await cg('/simple/token_price/solana?contract_addresses='+m+'&vs_currencies=usd&include_24hr_vol=true&include_last_updated_at=true')
  if(!num(q[m]?.usd)||!num(q[m].last_updated_at))throw Error('No quote')
  return q[m]
 }
 const dex=async()=>{
  const r=await get('https://api.geckoterminal.com/api/v2/networks/solana/tokens/'+m,{signal:AbortSignal.timeout(7500),redirect:'error'})
  if(!r.ok)throw Error('GeckoTerminal '+r.status)
  const a=(await r.json()).data.attributes
  if(a.address!==m)throw Error('Mint mismatch')
  return a
 }
 let [a,d]=await Promise.all([simple().catch(()=>null),dex().catch(()=>null)])
 if(!a&&!num(d?.price_usd)){
  const coin=await cg('/coins/solana/contract/'+m)
  const price=num(coin.market_data?.current_price?.usd)
  const time=Date.parse(coin.last_updated)
  if(coin.platforms?.solana!==m || !price || !Number.isFinite(time))throw Error('No market')
  a={usd:price,last_updated_at:Math.floor(time/1000)}
  d={symbol:coin.symbol}
 }
 const symbol=String(d?.symbol||({'SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3':'SKR','DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263':'BONK','So11111111111111111111111111111111111111112':'WSOL'})[m]||'SPL').replace(/[^a-z0-9.-]/gi,'').slice(0,12).toUpperCase()||'SPL'
 return {mint:m,symbol,price:String(a?.usd??d.price_usd),at:a?.last_updated_at??Math.floor(Date.now()/1000),reserve:num(d?.total_reserve_in_usd),volume:num(d?.volume_usd?.h24),source:a?'CoinGecko':'GeckoTerminal',fetched:Date.now()}
}
const cache=new Map(),pending=new Map()
let reset=0,budget=0
export function server(){
 return http.createServer(async(req,res)=>{
  const send=(code,data)=>{res.writeHead(code,{'Content-Type':'application/json','Cache-Control':'no-store'});res.end(JSON.stringify(data))}
  if(req.url==='/.well-known/assetlinks.json')return send(200,[{
    relation:['delegate_permission/common.handle_all_urls'],
    target:{namespace:'android_app',package_name:'com.giwaov.mintrelay',sha256_cert_fingerprints:['35:D1:AA:FB:D3:05:B3:74:F5:2C:20:42:BE:74:27:B6:EA:86:A7:0A:59:31:D3:67:48:90:F4:4A:7E:AF:31:D6']}
  }])
  if(req.url==='/'||req.url==='/health')return send(200,{app:'MintRelay',market:'Data provided by CoinGecko',website:'https://www.coingecko.com',source:'https://github.com/giwaov/mintrelay'})
  if(req.url==='/icon.png'){res.writeHead(200,{'Content-Type':'image/png'});return res.end(readFileSync(new URL('./icon.png',import.meta.url)))}
  const mint=/^\/v1\/([a-zA-Z0-9]+)$/.exec(req.url)?.[1]
  if(req.method!=='GET'||!mint||!valid(mint))return send(400,{error:'Expected a 32-byte Solana address'})
  const old=cache.get(mint)
  if(old&&Date.now()-old.fetched<60000)return send(200,old)
  if(!pending.has(mint)){
   if(reset<Date.now()){reset=Date.now()+60000;budget=24}
   if(budget--<=0)return send(429,{error:'Try again in a minute'})
   pending.set(mint,quote(mint).finally(()=>pending.delete(mint)))
  }
  try{
   const q=await pending.get(mint)
   if(cache.size>=256)cache.delete(cache.keys().next().value)
   cache.set(mint,q);send(200,q)
  }catch{if(old)return send(200,{...old,stale:true})
   send(503,{error:'No quote available'})}
 })
}
if(process.argv[1]&&import.meta.url===pathToFileURL(process.argv[1]).href)server().listen(Number(process.env.PORT||3000),'0.0.0.0')
