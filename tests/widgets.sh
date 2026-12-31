#!/bin/bash
# Portrait AiPaper test. Inspect geometry without printing event names or task contents.
set -eu
export ANDROID_SERIAL=${1:?AiPaper serial}
bash tests/device.sh "$ANDROID_SERIAL"
[[ $(adb shell wm size|tail -1) == *1920x2560 ]]
adb exec-out uiautomator dump /dev/tty|python3 -c '
import sys,xml.etree.ElementTree as E,re
data=sys.stdin.buffer.read()
root=E.fromstring(data[:data.index(b"</hierarchy>")+12])
def bounds(n):return tuple(map(int,re.findall(r"[0-9]+",n.get("bounds"))))
def text(n):return n.get("text","")
def role(n):return n.get("resource-id","").split("/")[-1]
def visible(n):return n.get("class","").endswith("TextView") and text(n)
nodes=list(root.iter("node"))
heads=[next(bounds(n) for n in nodes if text(n)==k and bounds(n)[1]<1500) for k in ("Upcoming","Tasks")]
print("Heading bounds",heads)
left, right=heads
assert left[1:4:2]==right[1:4:2]
arrows=[n for n in nodes if n.get("content-desc")=="Choose task list" and n.get("package")=="dev.vlad.paperhome"]
assert len(arrows)==1,"expected one Tasks list arrow"
arrow=arrows[0]
x,y,r,b=bounds(arrow)
assert x==right[2] and r-x>=96 and b-y>=96 and y==right[1] and b==right[3] and r<=1664
assert arrow.get("enabled")=="true" and arrow.get("clickable")=="true"
print("PASS list selector",bounds(arrow))
assert 920-left[0]==1760-right[0]==760,"panels must be equally wide"
assert left[3]-left[1]<176, "reduce row height"
buttons=[]
for caption,heading,end in [("Add event",left,920),("Add task",right,1760)]:
 actions=[n for n in nodes if n.get("content-desc")==caption and n.get("package")=="dev.vlad.paperhome"]
 assert len(actions)==1,caption+" must have one button"
 button=actions[0]
 x,y,r,b=bounds(button)
 assert x==end-96 and x>=heading[2] and r==end and r-x>=96 and b-y>=96 and y==heading[1] and b==heading[3],caption+" must be at far right with a 48 dp target"
 assert button.get("clickable")=="true" and button.get("enabled")=="true"
 buttons.append((x,y,r,b))
assert left[1]==976 and left[3]==1116, "keep compact header positioning"
print("PASS add buttons",buttons)
assert not any(n.get("content-desc")=="Create new task" and bounds(n)[1]>right[3] for n in nodes), "duplicate plus in list header"
assert not any(role(n)=="glance_view_id_003" and visible(n) and bounds(n)[0]>=right[0] for n in nodes),"duplicate list selector beneath Tasks"
first=[bounds(n)[1] for n in nodes if role(n)=="glance_view_id_009" and visible(n) and bounds(n)[0]>=right[0]]
if first:assert min(first)<right[3]+96,"first task should sit directly below the rule"
print("PASS no second list selector")
cal=[n for n in nodes if visible(n) and left[0]<=bounds(n)[0]<left[2] and left[3]<=bounds(n)[1]<1840]
if len(cal)!=1:
 assert len(cal)%2==0 and 0<len(cal)<=10
 for a,b in zip(cal[::2],cal[1::2]):
  assert bounds(a)[3]<=bounds(b)[1] and bounds(a)[0]==bounds(b)[0] and " · " in text(b),"calendar date must be below title"
print("PASS calendar layout")
total=undated=0
for col in nodes:
 if role(col)!="glance_view_id_007" or not col.get("class","").endswith("LinearLayout"):continue
 cells=list(col.iter("node"))
 a=next((n for n in cells if role(n)=="glance_view_id_009" and visible(n)),None)
 if a is None:continue
 dates=[n for n in cells if visible(n) and (role(n)=="glance_view_id_013" or text(n)=="No date") and n is not a]
 assert len(dates)==1,"one date line per task required"
 assert bounds(dates[0])[1]>=bounds(a)[3],"date below task"
 undated+=text(dates[0])=="No date"
 total+=1
print("Checked",total,"visible tasks including",undated,"without a date")
assert not any(text(n)=="No date" for n in nodes if bounds(n)[1]<right[3])
'
