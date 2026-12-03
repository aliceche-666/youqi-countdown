/* 阳历/农历日期类型与每年重复规则回归测试（持久） */
const fs=require('fs'),vm=require('vm'),path=require('path');
const html=fs.readFileSync(path.join(__dirname,'../web/index.html'),'utf8');
let js=html.match(/<script>([\s\S]*?)<\/script>/)[1].replace(/\(function init\(\)\{[\s\S]*?\}\)\(\);\s*$/,'');
class El{
  constructor(id){this.id=id;this._attrs={};this._children=[];this._classes=new Set();this.value='';this._text='';this._html='';this.disabled=false;this.options=[];this.style={display:'',setProperty(){},removeProperty(){}};const s=this;
    Object.defineProperty(this,'textContent',{get(){return s._text},set(v){s._text=String(v)}});
    this.classList={add(c){s._classes.add(c)},remove(c){s._classes.delete(c)},contains(c){return s._classes.has(c)},toggle(c,f){const on=f===undefined?!s._classes.has(c):!!f;on?s._classes.add(c):s._classes.delete(c);return on}};
    this._qs={};
  }
  getAttribute(k){return this._attrs[k]===undefined?null:this._attrs[k]}
  setAttribute(k,v){this._attrs[k]=String(v)}
  get children(){return this._children}
  addEventListener(){}
  focus(){}
  querySelector(sel){return this._qs[sel]||(this._qs[sel]=new El(sel))}
  set innerHTML(h){this._html=h;this._children=[];
    if(this.id==='fCalType'){['solar','lunar'].forEach(c=>{const e=new El('seg');e._attrs['data-c']=c;if(c==='solar')e._classes.add('on');this._children.push(e)})}
  }
  get innerHTML(){return this._html}
}
const els={};const document={getElementById(id){return els[id]||(els[id]=new El(id))},querySelectorAll(){return[]},querySelector(){return new El('q')},addEventListener(){},body:new El('body')};
const store={};
let bridgePayload=null;
const ctx={console,Date,JSON,Math,String,Number,Array,Object,RegExp,parseInt,isNaN,setTimeout,clearTimeout,document,localStorage:{getItem(k){return store[k]===undefined?null:store[k]},setItem(k,v){store[k]=String(v)}},window:{CountdownBridge:{syncReminders(json){bridgePayload=JSON.parse(json)}}},navigator:{userAgent:'t'}};
const isoD=d=>d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
ctx.isoD=isoD;
vm.createContext(ctx);vm.runInContext(js,ctx);
let pass=0,fail=0;
function ck(name,cond){if(cond){pass++;console.log('PASS',name)}else{fail++;console.log('FAIL',name)}}
const R=(expr)=>vm.runInContext(expr,ctx);

// ---------- 1. 农历 ↔ 公历 ----------
ck('农历换算 2026 春节 = 02-17', R('isoD(lunarToSolar(2026,1,1,false))')==='2026-02-17');
ck('农历换算 2027 春节 = 02-06', R('isoD(lunarToSolar(2027,1,1,false))')==='2027-02-06');
ck('农历换算 2026 中秋 = 09-25', R('isoD(lunarToSolar(2026,8,15,false))')==='2026-09-25');
ck('农历换算 2027 中秋 = 09-15', R('isoD(lunarToSolar(2027,8,15,false))')==='2027-09-15');
ck('农历换算 2026 端午 = 06-19', R('isoD(lunarToSolar(2026,5,5,false))')==='2026-06-19');
ck('公历→农历→公历 往返一致', R('isoD(lunarToSolar(2026,solarToLunar(new Date(2026,1,17)).m,solarToLunar(new Date(2026,1,17)).d,false))')==='2026-02-17');
ck('闰月不存在时回退普通月', R('!!lunarToSolar(2026,6,1,true)'));

// ---------- 2. 每年重复规则 ----------
vm.runInContext('localToday=function(){return new Date(2026,0,1)}',ctx);
const solarXmas={date:'2020-12-25',repeat:true,calType:'solar',remind:false};
const lunarSpring={date:'2026-02-17',repeat:true,calType:'lunar',lunarM:1,lunarD:1,lunarLeap:0,remind:false};
const lunarBirth={date:'2026-09-25',repeat:true,calType:'lunar',lunarM:8,lunarD:15,lunarLeap:0,remind:false};
ck('公历圣诞按 12-25 重复', R('isoD(repeatOccurrence('+JSON.stringify(solarXmas)+',localToday()))')==='2026-12-25');
ck('农历春节按农历正月初一重复', R('isoD(repeatOccurrence('+JSON.stringify(lunarSpring)+',localToday()))')==='2026-02-17');
ck('农历生日按农历八月十五重复', R('isoD(repeatOccurrence('+JSON.stringify(lunarBirth)+',localToday()))')==='2026-09-25');
vm.runInContext('localToday=function(){return new Date(2027,0,1)}',ctx);
ck('跨年农历春节推算 2027-02-06', R('isoD(repeatOccurrence('+JSON.stringify(lunarSpring)+',localToday()))')==='2027-02-06');
ck('跨年农历生日推算 2027-09-15', R('isoD(repeatOccurrence('+JSON.stringify(lunarBirth)+',localToday()))')==='2027-09-15');
ck('跨年公历圣诞仍为 12-25', R('isoD(repeatOccurrence('+JSON.stringify(solarXmas)+',localToday()))')==='2027-12-25');

// ---------- 3. 系统触发时刻 ----------
vm.runInContext('localToday=function(){return new Date(2026,0,1)}',ctx);
const realNow=Date.now();
vm.runInContext('Date.now=function(){return new Date(2026,0,1,0,0,0).getTime()}',ctx);
const timed={date:'2026-09-25',repeat:true,calType:'lunar',lunarM:8,lunarD:15,lunarLeap:0,remind:true,time:'09:30',lead:2};
ck('农历提醒触发 = 中秋前2天 09:30', R('new Date(nextTriggerMs('+JSON.stringify(timed)+')).toString().indexOf("Sep 23 2026 09:30")>=0'));
ck('未开启提醒则不排闹钟', R('nextTriggerMs({date:"2026-12-25",remind:false})')===0);
vm.runInContext('Date.now=function(){return '+realNow+'}' ,ctx);
vm.runInContext('localToday=function(){return new Date(2026,0,1)}',ctx);

// ---------- 4. 菜单与保存 ----------
document.getElementById('fCalType').innerHTML='<div></div>';
R('setCalType("lunar")');
ck('切换到农历', R('currentCalType()')==='lunar');
ck('农历提示文案', document.getElementById('calHint').textContent.indexOf('春节')>=0);
R('setCalType("solar")');
ck('切回阳历', R('currentCalType()')==='solar');
ck('阳历提示文案', document.getElementById('calHint').textContent.indexOf('圣诞节')>=0);

store['cdm_items_v1']=JSON.stringify([]);
store['cdm_cats_v1']=JSON.stringify([{id:'festival',name:'节日',icon:'🎊',c1:'#f66',c2:'#faa'}]);
R('load()');
document.getElementById('fName').value='春节';
document.getElementById('fDate').value='2026-02-17';
R('setCalType("lunar")');
document.getElementById('fRepeat').classList.add('on');
R('saveItem()');
let saved=JSON.parse(store['cdm_items_v1'])[0];
ck('保存日历类型 lunar', saved && saved.calType==='lunar');
ck('保存农历月日', saved && saved.lunarM===1 && saved.lunarD===1 && saved.lunarLeap===0);
ck('桥接 payload 含 nextTriggerMs', bridgePayload && bridgePayload[0]&&'nextTriggerMs' in bridgePayload[0]);
ck('桥接 payload 含 occDate', bridgePayload && bridgePayload[0]&&bridgePayload[0].occDate==='2026-02-17');

// ---------- 5. 编辑回填 ----------
R('openSheet("'+saved.id+'")');
ck('编辑回填农历类型', R('currentCalType()')==='lunar');
ck('编辑回填日期', document.getElementById('fDate').value==='2026-02-17');

// ---------- 6. 默认兼容旧数据 ----------
R('setCalType("solar")');
document.getElementById('fName').value='圣诞节';
document.getElementById('fDate').value='2026-12-25';
document.getElementById('fRepeat').classList.remove('on');
R('saveItem()');
let xmas=JSON.parse(store['cdm_items_v1']).filter(x=>x.name==='圣诞节')[0];
ck('公历节日保存 solar', xmas && xmas.calType==='solar');
ck('公历节日无农历字段', xmas && (!xmas.lunarM || xmas.lunarM===0));

// ---------- 7. 节假日标签与待办提醒折叠 ----------
ck('春节假期区间显示“春节”', R('holidayInfo(new Date(2026,1,18)).name')==='春节');
ck('春节首日仍显示“春节”', R('holidayInfo(new Date(2026,1,15)).name')==='春节');
ck('其他假期区间保留原命名', R('holidayInfo(new Date(2026,9,2)).name')==='国庆节假期');
const remindTs=new Date(2026,11,3,9,0).getTime();
R('updateRemindBtn("todoRemindBtn",'+remindTs+')');
ck('新增待办提醒折叠为时钟图标', document.getElementById('todoRemindBtn').textContent==='⏰');
ck('折叠后仍标记已设置', document.getElementById('todoRemindBtn').classList.contains('on') && document.getElementById('todoRemindBtn').classList.contains('compact'));
ck('折叠后保留完整日期提示', document.getElementById('todoRemindBtn').title.indexOf('2026/12/03 09:00')>=0);
R('updateRemindBtn("todoRemindBtn",0)');
ck('清除提醒后按钮仍为纯图标', document.getElementById('todoRemindBtn').textContent==='⏰' && document.getElementById('todoRemindBtn').classList.contains('compact') && !document.getElementById('todoRemindBtn').classList.contains('on'));
R('updateRemindBtn("teRemindBtn",'+remindTs+')');
ck('编辑页提醒仍显示完整日期', document.getElementById('teRemindBtn').textContent.indexOf('2026/12/03 09:00')>=0 && !document.getElementById('teRemindBtn').classList.contains('compact'));

// ---------- 8. 待办搜索与紧凑日期 ----------
store['cdm_todos_v1']=JSON.stringify([
  {id:'t1',name:'买年货',date:'2026-12-20',listId:'l_default',done:false},
  {id:'t2',name:'缴物业费',date:'2026-12-21',listId:'l_default',done:false},
  {id:'t3',name:'年货清单确认',date:'2026-12-22',listId:'l_default',done:false},
  {id:'t4',name:'已完成年货',date:'2026-12-19',listId:'l_default',done:true}
]);
R('loadTodos()');R('currentList="all"');R('todoFilter="open"');R('todoQuery=""');R('renderTodos()');
ck('默认显示待完成数量', document.getElementById('todoCount').textContent==='3 项待完成');
R('todoQuery="年货"');R('renderTodos()');
let found=document.getElementById('todoList').innerHTML;
ck('搜索匹配多条待办', found.indexOf('买年货')>=0 && found.indexOf('年货清单确认')>=0 && found.indexOf('缴物业费')<0);
ck('搜索时显示匹配数量', document.getElementById('todoCount').textContent==='2 项匹配');
ck('搜索时显示清除按钮', document.getElementById('todoSearchClear').classList.contains('show'));
R('todoQuery="不存在"');R('renderTodos()');
ck('无结果时显示提示', document.getElementById('todoEmpty').textContent.indexOf('没有找到')>=0);
ck('无结果时不渲染卡片', document.getElementById('todoList').innerHTML==='');
R('todoFilter="done"');R('todoQuery="年货"');R('renderTodos()');
ck('已完成筛选下搜索生效', document.getElementById('todoCount').textContent==='1 项匹配' && document.getElementById('todoList').innerHTML.indexOf('已完成年货')>=0);
R('todoFilter="open"');R('todoQuery=""');R('renderTodos()');
ck('清除搜索后恢复默认计数', document.getElementById('todoCount').textContent==='3 项待完成' && !document.getElementById('todoSearchClear').classList.contains('show'));
R('document.getElementById("todoDate").value=toISO(localToday())');R('renderTodoDateLabel()');
ck('日期按钮显示今天', document.getElementById('todoDateLabel').textContent==='今天');
R('document.getElementById("todoDate").value="2026-12-03"');R('renderTodoDateLabel()');
ck('日期按钮显示短日期', document.getElementById('todoDateLabel').textContent==='12/3');
ck('短日期保留完整日期提示', document.getElementById('todoDateBtn').title.indexOf('2026/12/3')>=0);
ck('搜索栏位于新增区上方', html.indexOf('class="todo-search"')>=0 && html.indexOf('class="todo-search"')<html.indexOf('class="todo-add"'));
ck('新增控件恢复同排结构', html.indexOf('class="todo-add-top"')<0 && html.indexOf('class="todo-add-row"')<0 && html.indexOf('id="todoName"')<html.indexOf('id="todoAddBtn"'));

console.log('\n'+pass+' passed, '+fail+' failed');
process.exit(fail?1:0);
