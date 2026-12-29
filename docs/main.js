// Falling effects: stars, snowflakes and sakura petals, drawn from the app's own images.
(function(){
  const c=document.getElementById('fx'),x=c.getContext('2d');
  const reduce=matchMedia('(prefers-reduced-motion: reduce)').matches;
  const imgs=['star','snow','sakura'].map(n=>{const i=new Image();i.src='assets/fx_'+n+'.png';return i});
  let W,H,dpr;
  function size(){dpr=Math.min(devicePixelRatio||1,2);W=c.width=innerWidth*dpr;H=c.height=innerHeight*dpr}
  addEventListener('resize',size);size();
  const N=innerWidth<700?16:30;
  let mode=(function(){try{return localStorage.getItem('fx')||'mix'}catch(e){return 'mix'}})();
  window.setFx=function(k){mode=k;try{localStorage.setItem('fx',k)}catch(e){}};
  const m=Array.from({length:N},()=>({x:Math.random(),y:Math.random(),s:14+Math.random()*26,v:.015+Math.random()*.035,ph:Math.random()*6.28,k:Math.random()<.55?0:(Math.random()<.5?1:2),r:Math.random()*360}));
  let last=performance.now();
  function frame(t){
    const dt=Math.min((t-last)/1000,.05);last=t;x.clearRect(0,0,W,H);
    if(mode==='off'){requestAnimationFrame(frame);return}
    for(const p of m){
      const want=mode==='mix'?null:({star:0,snow:1,sakura:2})[mode];const kk=want===null?p.k:want;
      if(!reduce)p.y+=p.v*dt; if(p.y>1.05){p.y=-.05;p.x=Math.random()}
      const cx=(p.x+Math.sin(t/1700+p.ph)*.02)*W,cy=p.y*H;
      let a=.55,sc=1;
      if(kk===0){const s=.5+.5*Math.sin(t/520+p.ph*3);a=.1+.75*s;sc=.75+.4*s}
      x.save();x.globalAlpha=a;x.translate(cx,cy);if(kk)x.rotate((p.r+t/40)*Math.PI/180*(p.ph/6.28+.3)/2);
      const d=p.s*dpr*sc;if(imgs[kk].complete)x.drawImage(imgs[kk],-d/2,-d/2,d,d);x.restore();
    }
    requestAnimationFrame(frame);
  }
  requestAnimationFrame(frame);
})();

// Scroll reveal
const io=new IntersectionObserver(es=>es.forEach(e=>{if(e.isIntersecting){e.target.classList.add('in');io.unobserve(e.target)}}),{threshold:.12});
document.querySelectorAll('.rv').forEach((el,i)=>{el.style.transitionDelay=(i%3)*80+'ms';io.observe(el)});

// Cards: light follows the pointer and tilt
document.querySelectorAll('.feat').forEach(el=>{
  el.addEventListener('pointermove',e=>{const r=el.getBoundingClientRect(),px=(e.clientX-r.left)/r.width,py=(e.clientY-r.top)/r.height;
    el.style.setProperty('--mx',px*100+'%');el.style.setProperty('--my',py*100+'%');
    el.style.transform=`perspective(700px) rotateY(${(px-.5)*8}deg) rotateX(${(.5-py)*8}deg) translateY(-4px)`});
  el.addEventListener('pointerleave',()=>{el.style.transform=''});
});

// Latest release info from GitHub
fetch('https://api.github.com/repos/qp76/kick/releases/latest').then(r=>r.ok?r.json():Promise.reject()).then(r=>{
  const a=(r.assets||[]).find(a=>/\.apk$/i.test(a.name));
  if(a){['dl','dl2'].forEach(id=>{const e=document.getElementById(id);if(e)e.href=a.browser_download_url})}
  document.getElementById('pillv').textContent='Version '+(r.name||r.tag_name)+' · Open source';
  document.getElementById('ver').innerHTML='Latest: <b>'+(r.name||r.tag_name)+'</b>'+(a?' · '+(a.size/1048576).toFixed(0)+' MB':'');
  if(r.body){document.getElementById('notes').style.display='block';document.getElementById('nv').textContent="What's new in "+(r.name||r.tag_name);document.getElementById('nn').textContent=r.body}
}).catch(()=>{});


// M3E expressive shapes for icon badges (scalloped "cookie" outlines)
(function(){
  function path(n,amp,steps){let d='';for(let i=0;i<=steps;i++){const a=i/steps*Math.PI*2,r=46+amp*Math.cos(n*a);d+=(i?'L':'M')+(50+r*Math.cos(a)).toFixed(2)+' '+(50+r*Math.sin(a)).toFixed(2)}return d+'Z'}
  const shapes=[path(9,4,180),path(6,5,180),path(8,4.5,180)];
  document.querySelectorAll('.ico').forEach((el,i)=>{
    const svg="<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'><path d='"+shapes[i%3]+"'/></svg>";
    el.style.setProperty('--shape',"url(\"data:image/svg+xml,"+encodeURIComponent(svg)+"\")");
  });
})();

// Phone slideshow (shared-axis slide + fade), swipe and dots
(function(){
  const slides=[...document.querySelectorAll('#slides .slide')],dots=[...document.querySelectorAll('#dots .dot')];
  if(!slides.length)return;let i=0,timer;
  function go(n){if(n===i)return;slides[i].classList.remove('on');slides[i].classList.add('out');const old=slides[i];
    setTimeout(()=>old.classList.remove('out'),800);i=(n+slides.length)%slides.length;slides[i].classList.add('on');dots.forEach((d,k)=>d.classList.toggle('on',k===i))}
  function auto(){clearInterval(timer);timer=setInterval(()=>go(i+1),4200)}
  dots.forEach((d,k)=>d.addEventListener('click',()=>{go(k);auto()}));
  let sx=null;const st=document.querySelector('.phone');
  st.addEventListener('pointerdown',e=>{sx=e.clientX});
  addEventListener('pointerup',e=>{if(sx!==null&&Math.abs(e.clientX-sx)>40){go(i+(e.clientX<sx?1:-1));auto()}sx=null});
  auto();
})();

// Navigation pill demo
(function(){
  const hl=document.getElementById('phl'),tip=document.getElementById('ptip'),pd=document.getElementById('pd');if(!hl)return;
  const names=['Home','Search','Following','Profile'],icons=[...pd.querySelectorAll('.pbar svg')];let k=0,step=0;
  function set(n){k=n;hl.style.transform='translateX('+(n*100)+'%)';icons.forEach((s,q)=>s.classList.toggle('on',q===n));
    const bar=pd.querySelector('.pbar').getBoundingClientRect(),w=bar.width/4;tip.textContent=names[n];tip.style.left=(w*n+w/2-tip.offsetWidth/2)+'px'}
  const seq=[[0,1],[1,1],[2,1],[3,1],[3,0],[0,0]];
  function tick(){const [n,show]=seq[step%seq.length];set(n);tip.classList.toggle('show',!!show);step++}
  tick();setInterval(tick,1100);addEventListener('resize',()=>set(k));
})();

// Background effect picker
(function(){
  const box=document.getElementById('fxpick'),fab=document.getElementById('fab');if(!box)return;
  const btns=[...document.querySelectorAll('#fxopts button')];
  let cur='mix';try{cur=localStorage.getItem('fx')||'mix'}catch(e){}
  function mark(){btns.forEach(b=>b.classList.toggle('sel',b.dataset.k===cur))}
  mark();
  fab.addEventListener('click',e=>{e.stopPropagation();box.classList.toggle('open')});
  btns.forEach(b=>b.addEventListener('click',e=>{e.stopPropagation();cur=b.dataset.k;window.setFx&&window.setFx(cur);mark();setTimeout(()=>box.classList.remove('open'),180)}));
  addEventListener('click',()=>box.classList.remove('open'));
})();

// Long-press menus are off
addEventListener('contextmenu',e=>e.preventDefault());
addEventListener('selectstart',e=>e.preventDefault());

// Launch intro: logo pops, letters stagger in, a bar fills, then the two panels split open.
(function(){
  const el=document.getElementById('launch');if(!el)return;
  let seen=false;try{seen=sessionStorage.getItem('launched')==='1'}catch(e){}
  if(seen||matchMedia('(prefers-reduced-motion: reduce)').matches){el.remove();return}
  document.body.classList.add('launching');
  const w=document.getElementById('lword');
  w.innerHTML=[...w.textContent].map((c,i)=>'<span style="animation-delay:'+(0.45+i*0.06)+'s">'+(c===' '?'&nbsp;':c)+'</span>').join('');
  const done=()=>{el.classList.add('out');document.body.classList.remove('launching');
    try{sessionStorage.setItem('launched','1')}catch(e){}
    setTimeout(()=>el.remove(),1100)};
  setTimeout(done,2100);
  el.addEventListener('click',done);
})();
