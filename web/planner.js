"use strict";
const $=id=>document.getElementById(id), api="/api/planner", types=["Breakfast","Lunch","Dinner","Snacks"], times=["08:00","13:00","19:00","16:00"];
const today=()=>{const d=new Date();return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,10)};
const shift=(s,n)=>{const d=new Date(s+"T00:00:00Z");d.setUTCDate(d.getUTCDate()+n);return d.toISOString().slice(0,10)};
const monday=s=>shift(s,-((new Date(s+"T00:00:00Z").getUTCDay()+6)%7));
const fmt=n=>Number(n).toLocaleString(undefined,{maximumFractionDigits:2});
let catalog=[],week=[],weekRequest=0,dayRequest=0,recRequest=0;
function node(tag,text="",cls=""){const e=document.createElement(tag);e.textContent=text;if(cls)e.className=cls;return e}
function status(msg,error=false){const bar=$("status");bar.classList.remove("requires-login");bar.classList.toggle("error",error);if(/^Sign in to continue\.?$/i.test(msg)){bar.replaceChildren(document.createTextNode("Sign in to use meal planning. "));const a=document.createElement("a");a.href="/login.html";a.target="_top";a.textContent="Sign in";bar.append(a);bar.classList.add("requires-login");return}bar.textContent=msg}
async function req(path,method="GET",body){const r=await fetch(api+path,{method,headers:{"Content-Type":"application/json"},...(body?{body:JSON.stringify(body)}:{})});const data=await r.json();if(!r.ok)throw Error(data.error||"Operation failed");return data}
async function work(fn,btn){if(btn)btn.disabled=true;try{await fn();status("");}catch(e){status(e.message,true)}finally{if(btn)btn.disabled=false}}
function button(text,fn,cls="secondary"){const b=node("button",text,cls);b.type="button";b.onclick=()=>work(fn,b);return b}
function setWeek(date){$("weekDate").value=monday(date);$("planDate").value=date;return loadWeek()}
async function loadCatalog(){catalog=await req("/catalog");$("catalogFood").replaceChildren(new Option("Select food",""),...catalog.map(f=>new Option(f.name,f.id)));$("alternative").replaceChildren(new Option("All catalog foods",""),...catalog.map(f=>new Option(f.name,f.id)));updateServing()}
function updateServing(){const f=catalog.find(f=>f.id===Number($("catalogFood").value));$("unit").textContent=f?f.unit:"";$("quantity").value=f?f.serving:""}
function updateTime(){const entry=week.find(p=>p.date===$("planDate").value&&p.type===$("mealType").value);$("mealTime").value=entry?entry.time:times[types.indexOf($("mealType").value)]}
async function loadWeek(){const id=++weekRequest,start=monday($("weekDate").value);const data=await req("/week?date="+start);if(id!==weekRequest)return;week=data;renderWeek(start);updateTime()}
function renderWeek(start){const tbody=$("calendarBody");tbody.replaceChildren();for(let i=0;i<7;i++){const date=shift(start,i),tr=node("tr"),heading=node("th",new Date(date+"T00:00:00Z").toLocaleDateString(undefined,{weekday:"short",month:"short",day:"numeric",timeZone:"UTC"}));tr.append(heading);
for(const type of types){const td=node("td"),slot=node("div","","slot"),items=week.filter(p=>p.date===date&&p.type===type);
if(items.length){const time=document.createElement("input");time.type="time";time.value=items[0].time;time.setAttribute("aria-label",type+" scheduled time "+date);slot.append(time,button("Update time",async()=>{await req("/time","POST",{planId:items[0].planId,time:time.value});await loadWeek()}));
for(const item of items){const box=node("div","","item");box.append(node("strong",item.food),node("small",fmt(item.quantity)+" "+item.unit+" · "+fmt(item.calories)+" kcal"),button("Remove",async()=>{await req("/items?id="+item.id,"DELETE");await loadWeek()},"remove"));slot.append(box)}}
slot.append(button(items.length?"Add food":"Schedule",async()=>{$("planDate").value=date;$("mealType").value=type;updateTime();$("catalogFood").focus()}));td.append(slot);tr.append(td)}tbody.append(tr)}}
async function loadDay(){const id=++dayRequest,date=$("trackingDate").value,data=await req("/day?date="+date);if(id!==dayRequest)return;
$("waterTotal").textContent=fmt(data.actual.water)+" ml logged";$("waterList").replaceChildren(...data.water.map(w=>{const div=node("div","","entry");div.append(node("span",fmt(w.amount)+" ml"),button("Remove",async()=>{await req("/water?id="+w.id,"DELETE");await loadDay()},"remove"));return div}));
const units={calories:"kcal",protein:"g",carbs:"g",fats:"g",water:"ml"},labels={calories:"Energy",protein:"Protein",carbs:"Carbs",fats:"Fats",water:"Water"};
$("progress").replaceChildren();for(const k of Object.keys(units)){const goal=data.goal?.[k];$(k).value=goal??"";const d=node("div","","metric");d.append(node("span",labels[k]+": "+fmt(data.actual[k])+" "+units[k]+(goal?" / "+fmt(goal)+" "+units[k]:" · No goal set")));if(goal){const p=document.createElement("progress");p.max=goal;p.value=Math.min(goal,data.actual[k]);p.setAttribute("aria-label",labels[k]+" logged versus goal");d.append(p)}$("progress").append(d)}}
async function recommend(){const id=++recRequest,selected=$("alternative").value,query=new URLSearchParams({date:$("trackingDate").value,focus:$("focus").value});if(selected)query.set("foodId",selected);const data=await req("/recommendations?"+query);if(id!==recRequest)return;$("recommendLabel").textContent=(selected?"Higher "+data.focus+" per equal quantity (same serving unit).":"Ranked by "+data.focus+" per catalog serving.")+(data.foods.length?"":" No matching foods found.");$("suggestions").replaceChildren(...data.foods.map(f=>{const tr=node("tr");[f.name,fmt(f.serving)+" "+f.unit,fmt(f.calories),fmt(f.protein),fmt(f.carbs),fmt(f.fats)].forEach(v=>tr.append(node("td",v)));const td=node("td");td.append(button("Select",async()=>{$("catalogFood").value=f.id;updateServing();$("planDate").focus()}));tr.append(td);return tr}))}
function onForm(id,fn){$(id).onsubmit=e=>{e.preventDefault();work(fn,e.submitter)}}
$("weekDate").value=monday(today());$("planDate").value=$("trackingDate").value=today();
$("prev").onclick=()=>work(()=>setWeek(shift($("weekDate").value,-7)));$("next").onclick=()=>work(()=>setWeek(shift($("weekDate").value,7)));$("today").onclick=()=>work(()=>setWeek(today()));$("weekDate").onchange=()=>work(()=>setWeek($("weekDate").value));$("trackingDate").onchange=()=>work(async()=>{await loadDay();await recommend()});
$("catalogFood").onchange=updateServing;$("planDate").onchange=updateTime;$("mealType").onchange=updateTime;
onForm("mealForm",async()=>{const date=$("planDate").value;await req("/items","POST",{date,type:$("mealType").value,time:$("mealTime").value,foodId:Number($("catalogFood").value),quantity:Number($("quantity").value)});await setWeek(date)});
onForm("waterForm",async()=>{await req("/water","POST",{date:$("trackingDate").value,amount:Number($("waterAmount").value)});$("waterAmount").value="";await loadDay()});
onForm("goalForm",async()=>{const body={date:$("trackingDate").value};for(const k of ["calories","protein","carbs","fats","water"])body[k]=Number($(k).value);await req("/goals","POST",body);await loadDay();await recommend()});
$("suggest").onclick=()=>work(recommend,$("suggest"));
work(async()=>{await Promise.all([loadCatalog(),loadWeek(),loadDay()]);await recommend()});
