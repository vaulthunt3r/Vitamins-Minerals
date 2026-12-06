import fs from 'node:fs/promises';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {createRequire} from 'node:module';
import {spawn} from 'node:child_process';
import {once} from 'node:events';

const require=createRequire(import.meta.url);
let canvasPackage;
try {canvasPackage=require('@napi-rs/canvas');}
catch {canvasPackage=require(process.env.CANVAS_MODULE_PATH || '@napi-rs/canvas');}
const {createCanvas,loadImage,GlobalFonts,Path2D}=canvasPackage;
const HERE=path.dirname(fileURLToPath(import.meta.url));
const OUTPUT=path.resolve(HERE,'..');
const cfg=JSON.parse(await fs.readFile(path.join(HERE,'storyboard.json'),'utf8'));
const {width:W,height:H,fps:FPS}=cfg;
const TOTAL=cfg.scenes.reduce((n,s)=>n+s.duration,0);
const FONT_DIR=process.env.VIDEO_FONT_DIR || path.join(process.env.WINDIR||'C:/Windows','Fonts');
GlobalFonts.registerFromPath(path.join(FONT_DIR,'arial.ttf'),'Arial');
GlobalFonts.registerFromPath(path.join(FONT_DIR,'arialbd.ttf'),'Arial');
const palette={cream:'#F4F5EB',forest:'#163D32',green:'#315E50',mint:'#D9E9C9',gold:'#DAB88F',ink:'#17352D',muted:'#60766B',white:'#F7F8F0',line:'#CAD8CA'};
const files={catalog:'public-en-light-catalog.png',catalogDark:'public-en-dark-catalog.png',detail:'public-en-light-detail.png',food:'public-en-light-food.png',symptoms:'public-en-light-analysis.png',product:'restored-en-light-magnerot-ru.png',settings:'public-en-light-settings.png',settingsDark:'public-ru-dark-settings.png',detailDark:'public-en-dark-detail.png'};
const images={};
for(const [key,name] of Object.entries(files))images[key]=await loadImage(path.join(HERE,'assets',name));
const canvas=createCanvas(W,H),ctx=canvas.getContext('2d');
const prev=createCanvas(W,H),prevCtx=prev.getContext('2d');
const next=createCanvas(W,H),nextCtx=next.getContext('2d');
const layoutWarnings=new Set();
const clamp=(n,a=0,b=1)=>Math.max(a,Math.min(b,n));
const ease=n=>1-Math.pow(1-clamp(n),3);
const smooth=n=>{n=clamp(n);return n*n*(3-2*n);};
const starts=[];let elapsed=0;for(const s of cfg.scenes){starts.push(elapsed);elapsed+=s.duration;}
function font(c,size,weight='normal'){c.font=`${weight} ${size}px Arial`;c.textBaseline='top';}
function rounded(c,x,y,w,h,r,fill,stroke){c.beginPath();c.roundRect(x,y,w,h,r);if(fill){c.fillStyle=fill;c.fill();}if(stroke){c.strokeStyle=stroke;c.lineWidth=2;c.stroke();}}
function text(c,value,x,y,{size=36,color=palette.ink,weight='normal',maxWidth=970,lineHeight=size*1.23,align='left',maxLines=6}={}) {
  font(c,size,weight);c.fillStyle=color;c.textAlign=align;
  const lines=[];
  for(const para of value.split('\n')) {
    let current='';
    for(const word of para.split(' ')) {
      const attempt=current?current+' '+word:word;
      if(c.measureText(attempt).width>maxWidth&&current){lines.push(current);current=word;}else current=attempt;
    }
    lines.push(current);
  }
  if(lines.length>maxLines)layoutWarnings.add('Too many lines: '+value);
  for(let i=0;i<lines.length;i++) {
    if(c.measureText(lines[i]).width>maxWidth+1)layoutWarnings.add('Overflow: '+lines[i]);
    c.fillText(lines[i],x,y+i*lineHeight);
  }
  return lines.length*lineHeight;
}
function icon(c,x,y,size) {
  c.save();c.translate(x,y);c.scale(size/108,size/108);
  rounded(c,0,0,108,108,23,palette.green);
  c.fillStyle='#E9F0D9';c.fill(new Path2D('M29,29h12l13,35 13,-35h12l-20,50h-10z'));
  c.fillStyle=palette.gold;c.fill(new Path2D('M80,70a6,6 0,1 0,0 12a6,6 0,1 0,0 -12'));
  c.restore();
}
function phone(c,image,x,y,w,{rotation=0,opacity=1}={}) {
  const h=w*16/9,b=10;
  c.save();c.globalAlpha=opacity;c.translate(x+w/2,y+h/2);c.rotate(rotation);
  c.shadowColor='rgba(12,35,27,.23)';c.shadowBlur=40;c.shadowOffsetY=18;
  rounded(c,-w/2-b,-h/2-b,w+b*2,h+b*2,32,'#162D26');
  c.shadowBlur=0;c.shadowOffsetY=0;
  c.beginPath();c.roundRect(-w/2,-h/2,w,h,23);c.clip();
  c.drawImage(image,-w/2,-h/2,w,h);c.restore();
}
function backdrop(c,t,dark=false) {
  c.fillStyle=dark?palette.forest:palette.cream;c.fillRect(0,0,W,H);
  const glow=c.createRadialGradient(1500+Math.sin(t*.22)*32,410,30,1500,460,740);
  glow.addColorStop(0,dark?'#325C47':'#DCE8D3');glow.addColorStop(1,dark?palette.forest:palette.cream);
  c.fillStyle=glow;c.fillRect(850,0,1070,918);
  c.save();c.strokeStyle=dark?'rgba(210,231,199,.12)':'rgba(49,94,80,.10)';c.lineWidth=2;
  for(let i=0;i<3;i++){c.beginPath();c.ellipse(1550,475,360+i*82,365+i*82,-.2,0,Math.PI*2);c.stroke();}
  c.restore();
}
function footer(c,index,dark=false) {
  text(c,'Vitamins & Minerals',112,867,{size:22,color:dark?'#C3D3C5':palette.muted});
  text(c,`${String(index+1).padStart(2,'0')} / ${String(cfg.scenes.length).padStart(2,'0')}`,1112,867,{size:21,color:dark?'#C3D3C5':palette.muted,align:'right'});
}
function content(c,i,local) {
  const s=cfg.scenes[i],dark=['intro','close','offline'].includes(s.id);
  backdrop(c,starts[i]+local,dark);
  const enter=ease(local/.85),dx=(1-enter)*38;
  const foreground=dark?palette.white:palette.ink;
  const subtle=dark?'#C7D8C7':palette.muted;
  const drift=Math.sin(local*.36)*5;
  c.save();c.globalAlpha=enter;c.translate(-dx,0);
  if(s.id==='intro') {
    icon(c,112,109,90);
    text(c,'Vitamins\n& Minerals',106,245,{size:108,weight:'bold',color:foreground,maxWidth:1040,lineHeight:119,maxLines:2});
    text(c,s.body,112,538,{size:37,color:'#D3E2CB',maxWidth:940});
    text(c,'Public build 0.24.1',112,655,{size:27,color:palette.gold});
    text(c,'Android 8.0+',112,703,{size:28,color:'#D3E2CB'});
    phone(c,images.catalogDark,1185,190+drift,315,{rotation:-.065,opacity:.65});
    phone(c,images.catalog,1435,83-drift,394,{rotation:.035});
  } else if(s.id==='nutrients') {
    text(c,s.title,112,166,{size:75,weight:'bold',maxWidth:1045,maxLines:1});
    text(c,s.body,112,298,{size:39,lineHeight:58,color:subtle});
    text(c,'29',107,492,{size:153,weight:'bold',color:palette.green});
    text(c,'nutrient profiles',335,551,{size:40,weight:'bold',maxWidth:740});
    text(c,'Age-specific reference values',112,711,{size:31,color:palette.muted});
    phone(c,images.detail,1295,64+drift,454);
  } else if(s.id==='food') {
    text(c,s.title,112,149,{size:76,weight:'bold',maxWidth:1010,maxLines:1});
    text(c,s.body,112,270,{size:36,color:subtle});
    text(c,'50.5 g',107,410,{size:112,weight:'bold',color:palette.green});
    text(c,'Raspberries',112,540,{size:35});
    text(c,'≈ 13.231 mg',108,652,{size:62,weight:'bold',color:palette.green});
    text(c,'Vitamin C in this example',112,733,{size:30,color:subtle});
    phone(c,images.food,1280,64+drift,454);
  } else if(s.id==='symptoms') {
    text(c,s.title,112,166,{size:73,weight:'bold',maxWidth:1060,maxLines:1});
    text(c,s.body,112,300,{size:38,lineHeight:57,color:subtle});
    c.fillStyle=palette.green;c.fillRect(112,505,5,150);
    text(c,'Symptoms alone cannot\nconfirm a deficiency',145,509,{size:40,weight:'bold',lineHeight:56,maxWidth:900});
    text(c,'Educational reference',112,724,{size:29,color:subtle});
    phone(c,images.symptoms,1290,64+drift,454);
  } else if(s.id==='products') {
    text(c,s.title,112,157,{size:71,weight:'bold',maxWidth:1060,maxLines:1});
    text(c,s.body,112,285,{size:37,color:subtle});
    text(c,'45',109,441,{size:125,weight:'bold',color:palette.green});
    text(c,'pharmacy examples',301,487,{size:36,weight:'bold',maxWidth:730});
    text(c,'5 country filters',112,624,{size:40,weight:'bold'});
    text(c,'Listings are dated. Stock can change.',112,723,{size:29,color:subtle,maxWidth:1020});
    phone(c,images.product,1290,64+drift,454);
  } else if(s.id==='settings') {
    text(c,s.title,112,166,{size:76,weight:'bold',maxWidth:1050,maxLines:1});
    text(c,s.body,112,312,{size:44,lineHeight:66,color:subtle});
    text(c,'Your settings stay on your device',112,655,{size:32,color:palette.green,maxWidth:1050});
    const blend=smooth((local-4.0)/.75);
    phone(c,images.settings,1290,64+drift,454);
    if(blend>0)phone(c,images.settingsDark,1290,64+drift,454,{opacity:blend});
  } else if(s.id==='offline') {
    text(c,s.title,112,174,{size:69,weight:'bold',color:foreground,maxWidth:1080,maxLines:1});
    text(c,s.body,112,319,{size:36,lineHeight:60,color:subtle,maxWidth:1050});
    text(c,'Offline',109,558,{size:112,weight:'bold',color:'#D9E9C9'});
    text(c,'No Android permissions requested',112,707,{size:30,color:subtle,maxWidth:1050});
    phone(c,images.detailDark,1290,64+drift,454);
  } else if(s.id==='close') {
    icon(c,1325,226+drift,300);
    text(c,s.title,109,262,{size:85,weight:'bold',color:foreground,maxWidth:1130,maxLines:1});
    text(c,'0.24.1',112,385,{size:45,color:palette.gold});
    text(c,s.body,112,531,{size:49,weight:'bold',color:'#D9E9C9'});
    text(c,'Android 8.0+\nEnglish and Russian',112,624,{size:32,color:subtle,lineHeight:49});
    text(c,'Educational reference',1325,578,{size:27,color:subtle,maxWidth:430});
  }
  c.restore();
  if(s.id!=='intro'&&s.id!=='close')footer(c,i,dark);
}
function subtitleAt(i,local) {
  const captions=cfg.scenes[i].captions;
  return captions[local<cfg.scenes[i].duration/2?0:1];
}
function render(time) {
  let i=starts.findLastIndex(s=>time>=s);if(i<0)i=0;
  const local=time-starts[i];
  if(i>0&&local<.55) {
    content(prevCtx,i-1,cfg.scenes[i-1].duration-.01);
    content(nextCtx,i,local);
    ctx.globalAlpha=1;ctx.drawImage(prev,0,0);ctx.globalAlpha=smooth(local/.55);ctx.drawImage(next,0,0);ctx.globalAlpha=1;
  } else content(ctx,i,local);
  ctx.fillStyle='#0E241D';ctx.fillRect(0,918,W,162);
  ctx.fillStyle='rgba(197,222,184,.2)';ctx.fillRect(112,918,1696,3);
  ctx.fillStyle=palette.gold;ctx.fillRect(112,918,1696*clamp(time/TOTAL),3);
  const caption=subtitleAt(i,local),lines=caption.split('\n').length;
  text(ctx,caption,W/2,lines===2?951:971,{size:34,lineHeight:45,color:'#F5F7EF',align:'center',maxWidth:1660,maxLines:2});
  return canvas;
}
function srtTime(time) {
  const ms=Math.round(time*1000),h=Math.floor(ms/3600000),m=Math.floor(ms/60000)%60,s=Math.floor(ms/1000)%60;
  return [h,m,s].map(v=>String(v).padStart(2,'0')).join(':')+','+String(ms%1000).padStart(3,'0');
}
let srt='',n=1;
cfg.scenes.forEach((s,i)=>s.captions.forEach((caption,j)=>{const a=starts[i]+j*s.duration/2,b=starts[i]+(j+1)*s.duration/2;srt+=`${n++}\n${srtTime(a)} --> ${srtTime(b)}\n${caption}\n\n`;}));
await fs.mkdir(path.join(OUTPUT,'preview'),{recursive:true});
await fs.writeFile(path.join(OUTPUT,'subtitles-ru.srt'),srt);
const previewMode=process.argv.includes('--preview');
if(previewMode) {
  const sheet=createCanvas(1280,4*360),sc=sheet.getContext('2d');
  for(let i=0;i<cfg.scenes.length;i++) {
    const time=starts[i]+cfg.scenes[i].duration*.68;
    render(time);const still=canvas.toBuffer('image/png');
    await fs.writeFile(path.join(OUTPUT,'preview',`${String(i+1).padStart(2,'0')}-${cfg.scenes[i].id}.png`),still);
    sc.drawImage(await loadImage(still),(i%2)*640,Math.floor(i/2)*360,640,360);
  }
  await fs.writeFile(path.join(OUTPUT,'preview','overview.jpg'),sheet.toBuffer('image/jpeg',85));
  render(3.8);await fs.writeFile(path.join(OUTPUT,'poster.png'),canvas.toBuffer('image/png'));
  await fs.writeFile(path.join(OUTPUT,'layout-check.json'),JSON.stringify({warnings:[...layoutWarnings],scenes:cfg.scenes.length,duration:TOTAL,width:W,height:H,audio:false},null,2));
  if(layoutWarnings.size)throw new Error([...layoutWarnings].join('\n'));
  console.log(`Preview: ${cfg.scenes.length} scenes, ${TOTAL} seconds; no text overflow.`);
} else {
  const output=path.join(OUTPUT,'vitamins-minerals-0.24.1-presentation.mp4');
  const ff=spawn(process.env.FFMPEG_PATH||'ffmpeg',['-hide_banner','-y','-f','rawvideo','-pixel_format','rgba','-video_size',`${W}x${H}`,'-framerate',String(FPS),'-i','pipe:0','-an','-c:v','libx264','-preset','veryfast','-crf','20','-pix_fmt','yuv420p','-movflags','+faststart','-metadata','title=Vitamins & Minerals 0.24.1','-metadata','comment=English presentation with Russian captions. No audio.','-r',String(FPS),output],{stdio:['pipe','ignore','pipe'],windowsHide:true});
  let ffLog='';ff.stderr.on('data',v=>{ffLog+=v.toString();});
  const done=once(ff,'close');
  ff.stdin.on('error',error=>{if(error.code!=='EPIPE')console.error(error);});
  for(let frame=0;frame<Math.round(TOTAL*FPS);frame++) {
    render(frame/FPS);
    // Copy the pixels: canvas.data() shares memory with the next rendered frame.
    if(!ff.stdin.write(Buffer.from(canvas.data())))await once(ff.stdin,'drain');
    if(frame%(FPS*5)===0)console.log(`Rendered ${frame/FPS}s / ${TOTAL}s`);
  }
  ff.stdin.end();
  const [code]=await done;await fs.writeFile(path.join(OUTPUT,'render.log'),ffLog);
  if(code!==0)throw new Error('FFmpeg failed: '+ffLog.slice(-4000));
  if(layoutWarnings.size)throw new Error([...layoutWarnings].join('\n'));
  console.log(`Completed ${output}`);
}
