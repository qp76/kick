// Falling effects: stars, snowflakes and sakura petals, drawn from the app's own images.
(function(){
  const c=document.getElementById('fx'),x=c.getContext('2d');
  const reduce=matchMedia('(prefers-reduced-motion: reduce)').matches;
  const imgs=['star','snow','sakura'].map(n=>{const i=new Image();i.src='assets/fx_'+n+'.png';return i});
  let W,H,dpr;
  function size(){dpr=Math.min(devicePixelRatio||1,2);W=c.width=innerWidth*dpr;H=c.height=innerHeight*dpr}
  addEventListener('resize',size);size();
  const N=innerWidth<700?16:30;
  const m=Array.from({length:N},()=>({x:Math.random(),y:Math.random(),s:14+Math.random()*26,v:.015+Math.random()*.035,ph:Math.random()*6.28,k:Math.random()<.55?0:(Math.random()<.5?1:2),r:Math.random()*360}));
  let last=performance.now();
  function frame(t){
    const dt=Math.min((t-last)/1000,.05);last=t;x.clearRect(0,0,W,H);
    for(const p of m){
      if(!reduce)p.y+=p.v*dt; if(p.y>1.05){p.y=-.05;p.x=Math.random()}
      const cx=(p.x+Math.sin(t/1700+p.ph)*.02)*W,cy=p.y*H;
      let a=.55,sc=1;
      if(p.k===0){const s=.5+.5*Math.sin(t/520+p.ph*3);a=.1+.75*s;sc=.75+.4*s}
      x.save();x.globalAlpha=a;x.translate(cx,cy);if(p.k)x.rotate((p.r+t/40)*Math.PI/180*(p.ph/6.28+.3)/2);
      const d=p.s*dpr*sc;if(imgs[p.k].complete)x.drawImage(imgs[p.k],-d/2,-d/2,d,d);x.restore();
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

// Phone tooltip label follows the nav demo
(function(){const t=document.getElementById('tip');if(!t)return;const names=['Home','Search','Following','Profile'];const T=8000;
  const marks=[.14,.34,.56,.78];let i=0;
  setInterval(()=>{const p=(performance.now()%T)/T;let k=0;for(let j=0;j<4;j++)if(p>=marks[j]-.05)k=j;t.textContent=names[k]},120)})();

// Latest release info from GitHub
fetch('https://api.github.com/repos/qp76/kick/releases/latest').then(r=>r.ok?r.json():Promise.reject()).then(r=>{
  const a=(r.assets||[]).find(a=>/\.apk$/i.test(a.name));
  if(a){['dl','dl2'].forEach(id=>{const e=document.getElementById(id);if(e)e.href=a.browser_download_url})}
  document.getElementById('pillv').textContent='Version '+(r.name||r.tag_name)+' · Open source';
  document.getElementById('ver').innerHTML='Latest: <b>'+(r.name||r.tag_name)+'</b>'+(a?' · '+(a.size/1048576).toFixed(0)+' MB':'');
  if(r.body){document.getElementById('notes').style.display='block';document.getElementById('nv').textContent="What's new in "+(r.name||r.tag_name);document.getElementById('nn').textContent=r.body}
}).catch(()=>{});
