import re,subprocess as sp,time,xml.etree.ElementTree as ET
def adb(*args):return sp.check_output(['adb',*map(str,args)],timeout=20)
def snap(name):open('evidence/'+name+'.png','wb').write(adb('exec-out','screencap','-p'))
def state():
    adb('shell','uiautomator','dump','/sdcard/v.xml')
    root=ET.fromstring(adb('exec-out','cat','/sdcard/v.xml'))
    rows=[(n.get('text') or n.get('content-desc'),list(map(int,re.findall(r'\d+',n.get('bounds'))))) for n in root.iter('node')]
    print([t[:120] for t,b in rows if t][:28])
    return rows
def tap(b):
    x,y,X,Y=b
    adb('shell','input','tap',(x+X)//2,(y+Y)//2)
    time.sleep(1)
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
allow='authorize.*|allow.*|approve.*|accept.*|connect|confirm|sign|sign messages?|ok|continue'
time.sleep(2)
step('.*connect.*','start')
for i in range(10):
    rows=state()
    if any(t and t.startswith("Signature:") for t,b in rows):
        snap('signature')
        break
    for t,b in rows:
        if t and re.fullmatch(allow+'|fake wallet.*|just once',t,re.I):
            tap(b)
            break
    else:time.sleep(2)
else:raise ValueError('No wallet signature')
