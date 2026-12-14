import re,subprocess as sp,time,xml.etree.ElementTree as ET
def adb(*args):return sp.check_output(['adb',*map(str,args)],timeout=30)
def snap(name):open('evidence/'+name+'.png','wb').write(adb('exec-out','screencap','-p'))
def state():
    adb('shell','rm','-f','/sdcard/v.xml')
    dump=adb('shell','uiautomator','dump','/sdcard/v.xml')
    if b'error' in dump.lower():return []
    raw=adb('exec-out','cat','/sdcard/v.xml')
    # The accessibility tree can be absent for a moment between apps.
    if b'<hierarchy' not in raw: return []
    try:root=ET.fromstring(raw)
    except ET.ParseError:return []
    rows=[(n.get('text') or n.get('content-desc'),list(map(int,re.findall(r'\d+',n.get('bounds'))))) for n in root.iter('node')]
    print([t[:120] for t,b in rows if t][:28])
    return rows
def tap(b):
    x,y,X,Y=b
    adb('shell','input','tap',(x+X)//2,(y+Y)//2)
    time.sleep(2)
def step(pattern,name='',click=True,n=5):
    for _ in range(n):
        for t,b in state():
            if t and re.fullmatch(pattern,t,re.I):
                if name:snap(name)
                if click:tap(b)
                return
        time.sleep(1)
    snap('failure')
    raise ValueError(pattern)
# This script runs only on a fresh CI emulator with Solana Mobile's test wallet.
def swipe():
    adb('shell','input','swipe',540,1740,540,580,410)
    time.sleep(.8)
def wallet_flow():
    step('Seeker.*SKR','01-home')
    time.sleep(2)
    snap('02-market')
    for i in range(24):
        rows=state()
        if not rows:
            time.sleep(.6)
            continue
        if any(t and ('could not be verified' in t or 'interrupted' in t or t.startswith('Failed:')) for t,b in rows):raise ValueError('Wallet response failed')
        # On Fake Wallet the text SIGN MESSAGE(S) is a title, not a button.
        rows.sort(key=lambda row: (row[0] or '').upper()!='AUTHORIZE')
        if any(t and t.lower()=='signature verified  /  ed25519' for t,b in rows) or any(t=='Ready to share' for t,b in rows):
            snap('03-proof')
            break
        for t,b in rows:
            if t and re.fullmatch(r'Connect wallet|Sign mint card|Authorize|Fake Wallet|Just once',t,re.I):
                if b[3]>2260 and t in ("Connect wallet","Sign mint card"):
                    swipe()
                    break
                if t.upper()=='AUTHORIZE':snap('wallet-'+str(i))
                tap(b)
                break
        else:swipe()
    else:raise ValueError('Signature not verified')
    for i in range(5):
        if any(t=='Compare addresses' and b[3]<2270 for t,b in state()):break
        swipe()
    step('Compare addresses')
    step('Try a one-letter change','compare')
    step('Different mint','04-mismatch',False)
    time.sleep(3)

if __name__=='__main__':
    # Only dismiss the first-boot launcher dialog on this disposable emulator.
    for _ in range(8):
        rows=state()
        if any(t and "launcher" in t.lower() and "responding" in t.lower() for t,b in rows):
            for t,b in rows:
                if t=="Close app":tap(b)
            time.sleep(3)
        elif any(t and re.fullmatch("Seeker.*SKR",t) for t,b in rows):break
        else:time.sleep(1)
    record=sp.Popen(['adb','shell','screenrecord','--bit-rate','8500000','--time-limit','175','/sdcard/demo.mp4'])
    time.sleep(1.5)
    try:wallet_flow()
    finally:
        snap('last')
        sp.run(['adb','shell','pkill','-2','screenrecord'],check=False)
        record.wait(timeout=30)
        sp.run(['adb','pull','/sdcard/demo.mp4','demo.mp4'],check=False)
