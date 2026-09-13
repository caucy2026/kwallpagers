#!/usr/bin/env python3
"""Validate real adb logcat captured during both touch-exit scenarios and repeated starts."""
import re,sys,json
from pathlib import Path
sessions={};exits={};released=set();cleaned=set();observed=set()
for line in Path(sys.argv[1]).read_text(errors='replace').splitlines():
    m=re.search(r'Playlist session=(\d+) first=([12]) order=([12]) ([12])',line)
    if m:
        session,first,a,b=map(int,m.groups());assert first==a and b==3-a
        assert session not in sessions,'Capture must contain one service process lifetime'
        sessions[session]={'first':first,'completions':0,'frames':0,'lastFrame':0,'lastTimeline':-1};observed.add(first)
    m=re.search(r'Shared session=(\d+) item=(\d+) content=([12]) frame=(\d+) pts=(-?\d+) timeline=(\d+) targets=(.*)',line)
    if m:
        session,item,content,frame,pts,timeline=map(int,m.groups()[:6]);targets=m.group(7).split()
        assert targets==['D2','D0'],'A rendered frame did not reach both panels'
        assert session not in released,'Frame rendered after session release'
        info=sessions[session]
        assert content==(info['first'] if item%2==0 else 3-info['first'])
        assert frame>info['lastFrame'] and timeline>=info['lastTimeline']
        info.update(frames=info['frames']+1,lastFrame=frame,lastTimeline=timeline)
    m=re.search(r'Completed session=(\d+) item=(\d+) content=([12]) next=([12])',line)
    if m:
        session,item,content,nxt=map(int,m.groups());info=sessions[session]
        assert item==info['completions'] and nxt==3-content
        assert content==(info['first'] if item%2==0 else 3-info['first'])
        info['completions']+=1
    m=re.search(r'Exit requested session=(\d+) source=(D[02]-touch) targets=D2 D0',line)
    if m:
        session=int(m[1]);assert session not in exits,'Exit re-entered';exits[session]=m[2]
    m=re.search(r'Session released session=(\d+) frames=\d+ targets=0 player=none decoderSurface=none',line)
    if m:released.add(int(m[1]))
    m=re.search(r'Cleanup complete session=(\d+) targets=D2 D0 decoderReleased=true',line)
    if m:cleaned.add(int(m[1]))
assert observed=={1,2},'Need actual A-first and B-first sessions'
assert any(x['completions']>=4 for x in sessions.values()),'Need multiple complete A/B alternations'
assert {'D0-touch','D2-touch'}<=set(exits.values()),'Both panels must be touched in separate sessions'
for session in exits:
    assert session in released and session in cleaned,'Touch session did not fully release'
    assert sessions[session]['frames']>0,'Touch exit session had no video frame evidence'
print(json.dumps({'log_checks':'PASS','sessions':sessions,'touch_exits':exits,
    'note':'Logs alone do not prove desktop restoration or lack of visual flashes; inspect corresponding D2/D0 screenshots and recordings.'},indent=2))
