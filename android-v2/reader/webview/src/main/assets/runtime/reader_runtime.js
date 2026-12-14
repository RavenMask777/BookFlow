(()=>{function Nt(o,l,d){let r=Math.max(1,Math.floor(l)),g=Math.max(r,Math.ceil(d));if(o.length===0){let y=[0];for(let x=r;x<g;x+=r)y.push(x);return y}let b=!0,a=[],m=-1/0,M=-1/0;for(let y=0;y<o.length;y++){let x=o[y];if(!Number.isFinite(x.top)||!Number.isFinite(x.bottom))continue;let v=x.top<0?0:x.top,P=x.bottom;P<=v||((v<m||v===m&&P<M)&&(b=!1),m=v,M=P,a.push(v===x.top?x:{top:v,bottom:P}))}b||a.sort((y,x)=>y.top-x.top||y.bottom-x.bottom);let E=[0],C=0;for(let y=0;y<a.length;y++){let x=a[y];if(!(x.bottom<=C))for(;x.bottom>C+r;){let v=x.top>C+4?Math.floor(x.top):C+r;if(v<=C||v>=g)break;E.push(v),C=v}}for(;E[E.length-1]+r<g-2;)E.push(E[E.length-1]+r);return E}function $t(o){let l=Math.max(120,Math.floor(o.viewportWidthPx)),d=Math.max(0,Math.floor(o.marginLeftPx)),r=Math.max(0,Math.floor(o.marginRightPx));if(o.twoColumnOnWide&&l>=700){let b=Math.max(16,d+r),a=Math.max(120,Math.floor((l-d-r-b)/2));return{columnsPerViewport:2,columnWidthPx:a,columnGapPx:b,contentMaxWidthPx:a}}let g=Math.max(120,l-d-r);return{columnsPerViewport:1,columnWidthPx:g,columnGapPx:d+r,contentMaxWidthPx:g}}function _t(o,l){let d=Math.max(1,l),g=(Math.max(d,o)-2)/d;return Math.max(1,Math.ceil(g))}function J(o,l){if(!Number.isFinite(o))return 0;let d=Math.max(0,l-1);return Math.min(d,Math.max(0,Math.round(o)))}function Ht(o,l){return!o||!l?!0:o!==l}function Ie(o,l,d){if(l<4||d<4||o.length<l*d*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let r=0,g=0,b=0,a=0,m=0,M=Math.max(1,Math.floor(l/64)),E=Math.max(1,Math.floor(d/64)),C=Math.max(2,Math.floor(l*.04)),y=Math.max(2,Math.floor(d*.04));for(let W=0;W<d;W+=E)for(let D=0;D<l;D+=M){let q=(W*l+D)*4,$=o[q],F=o[q+1],U=o[q+2];if(o[q+3]<20)continue;let I=Math.max($,F,U),G=Math.min($,F,U),S=I===0?0:(I-G)/I,B=.2126*$+.7152*F+.0722*U;m++,S>.22&&B>45&&B<225&&a++,(D<C||D>=l-C||W<y||W>=d-y)&&(r++,B>=218&&(S<=.16||I-G<=16)?g++:B<=36&&(S<=.25||I-G<=18)&&b++)}if(r===0||m===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let x=g/r,v=b/r,P=a/m,R=x>=.78&&P<.35,j=v>=.78&&P<.35;return{isTextLikeLightBg:R,isTextLikeDarkBg:j,borderWhiteRatio:x,borderDarkRatio:v}}function Oe(o,l){let d=new Uint8ClampedArray(o.length);for(let r=0;r<o.length;r+=4){let g=o[r],b=o[r+1],a=o[r+2],m=o[r+3];if(m===0){d[r]=0,d[r+1]=0,d[r+2]=0,d[r+3]=0;continue}let M=Math.max(g,b,a),E=Math.min(g,b,a),C=M-E,y=.2126*g+.7152*b+.0722*a;if(l.sourceBgMode==="light"){let x=Math.max(255-g,255-b,255-a),v=m;if(l.transparentBg){if(x<=22&&C<=22)v=0;else if(x<85&&C<40){let P=(x-22)/63;v=Math.round(m*Math.min(1,Math.max(0,P)))}}if(l.targetDarkBg&&v>0)if(C<32){let P=Math.min(1,Math.max(0,(235-y)/215)),R=Math.round(135+P*106);g=R,b=R+2,a=Math.min(255,R+6)}else y<90&&(g=Math.min(255,Math.round(g*1.28+18)),b=Math.min(255,Math.round(b*1.28)),a=Math.min(255,Math.round(a*1.28)));d[r]=g,d[r+1]=b,d[r+2]=a,d[r+3]=v}else{let x=Math.max(g,b,a),v=m;if(l.transparentBg){if(x<=24&&C<=22)v=0;else if(x<80&&C<38){let P=(x-24)/56;v=Math.round(m*Math.min(1,Math.max(0,P)))}}if(!l.targetDarkBg&&v>0&&C<32){let P=Math.min(1,Math.max(0,(y-20)/215)),R=Math.round(110-P*88);g=R,b=R,a=R}d[r]=g,d[r+1]=b,d[r+2]=a,d[r+3]=v}}return d}var Ne=24,Wt=12*1024*1024,V=new Map,Q=0;function $e(o,l){let d=V.get(o);if(d!==void 0&&(Q=Math.max(0,Q-d.length),V.delete(o)),!(l.length>Wt)){for(;V.size>=Ne||Q+l.length>Wt&&V.size>0;){let r=V.keys().next().value;if(r===void 0)break;let g=V.get(r)||"";V.delete(r),Q=Math.max(0,Q-g.length)}V.set(o,l),Q+=l.length}}function _e(o){let l=2166136261;for(let d=0;d<o.length;d++)l^=o.charCodeAt(d),l=Math.imul(l,16777619);return(l>>>0).toString(36)}function He(o,l){return`${l.isDarkTheme?"D":"L"}_${l.transparentImageBackground?"T":"0"}_${l.invertImageInDarkMode?"I":"0"}_${_e(o)}_${o.length}`}function Ft(o){return o?/^data:image\/svg\+xml/i.test(o)||/\.svg(?:[?#].*)?$/i.test(o):!0}async function We(o,l){if(!o||!l.transparentImageBackground&&!(l.isDarkTheme&&l.invertImageInDarkMode))return{src:o,mode:"original"};if(Ft(o))return{src:o,mode:"original"};let d=He(o,l),r=V.get(d);if(r!==void 0)return V.delete(d),V.set(d,r),{src:r,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:o,mode:"original"};try{let g=await new Promise((y,x)=>{let v=new Image;/^https?:/i.test(o)&&(v.crossOrigin="anonymous"),v.onload=()=>y(v),v.onerror=()=>x(new Error("Image load error")),v.src=o}),b=g.naturalWidth,a=g.naturalHeight;if(b<8||a<8||b>2400||a>2400||b*a>4e6)return{src:o,mode:"original"};let m=document.createElement("canvas");m.width=b,m.height=a;let M=m.getContext("2d",{willReadFrequently:!0});if(!M)return{src:o,mode:"original"};M.drawImage(g,0,0);let E=M.getImageData(0,0,b,a),C=Ie(E.data,b,a);if(l.transparentImageBackground&&(C.isTextLikeLightBg||C.isTextLikeDarkBg)){let y=Oe(E.data,{targetDarkBg:l.isDarkTheme,transparentBg:!0,sourceBgMode:C.isTextLikeLightBg?"light":"dark"});E.data.set(y),M.putImageData(E,0,0);let x=m.toDataURL("image/png");return $e(d,x),{src:x,mode:"transparent-text"}}return l.isDarkTheme&&l.invertImageInDarkMode?{src:o,mode:"css-invert"}:{src:o,mode:"original"}}catch{return{src:o,mode:"original"}}}var ut=0;function Dt(o,l,d){ut+=1;let r=ut,g=Array.from(o.querySelectorAll("img"));if(g.length===0)return;let b=l.transparentImageBackground||l.isDarkTheme&&l.invertImageInDarkMode,a=0;for(let m of g){if(m.getAttribute("data-bf-cover")==="true"||m.closest(".bf-cover-page")){m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let M=m.getAttribute("data-bf-orig-src")||m.getAttribute("src")||"";if(!M)continue;if(m.hasAttribute("data-bf-orig-src")||m.setAttribute("data-bf-orig-src",M),!b||Ft(M)){m.getAttribute("src")!==M&&m.setAttribute("src",M),m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let E=m.dataset.bfResolvedUrl||m.currentSrc||m.src||M;E&&!E.startsWith("data:image/png")&&(m.dataset.bfResolvedUrl=E);let C=m.dataset.bfResolvedUrl||M;a+=1,We(C,l).then(y=>{r!==ut||!o.contains(m)||(y.mode==="transparent-text"?(m.removeAttribute("data-bf-invert"),m.setAttribute("data-bf-processed","transparent"),m.setAttribute("src",y.src)):y.mode==="css-invert"?(m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==M&&m.setAttribute("src",M),m.setAttribute("data-bf-invert","true")):(m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==M&&m.setAttribute("src",M)))}).finally(()=>{a-=1,a===0&&r===ut&&d&&d()})}}function Fe(o){return o.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function dt(o){return!!o&&/[\p{L}\p{N}_]/u.test(o)}function zt(o,l){if(!o||!Array.isArray(l)||l.length===0)return[{text:o,ruleId:null,originalText:null}];let d=l.map((a,m)=>({rule:a,index:m})).filter(({rule:a})=>!!(a&&a.enabled!==!1&&a.originalTerm&&a.originalTerm.length>0)).sort((a,m)=>{let M=m.rule.originalTerm.length-a.rule.originalTerm.length;return M!==0?M:a.index-m.index});if(d.length===0)return[{text:o,ruleId:null,originalText:null}];let r=d.map(({rule:a})=>({rule:a,wholeWord:a.wholeWord!==!1,startsWord:dt(a.originalTerm[0]),endsWord:dt(a.originalTerm[a.originalTerm.length-1]),regex:new RegExp(Fe(a.originalTerm),a.caseSensitive?"g":"gi")})),g=[],b=0;for(;b<o.length;){let a=-1,m=-1,M=null,E="";for(let C of r){C.regex.lastIndex=b;let y=C.regex.exec(o);for(;y;){let x=y.index,v=x+y[0].length;if(C.wholeWord){let P=!C.startsWord||x===0||!dt(o[x-1]),R=!C.endsWord||v>=o.length||!dt(o[v]);if(!P||!R){C.regex.lastIndex=x+1,y=C.regex.exec(o);continue}}(a===-1||x<a||x===a&&v-x>m-a)&&(a=x,m=v,M=C.rule,E=y[0]);break}}if(M===null||a===-1){g.push({text:o.slice(b),ruleId:null,originalText:null});break}a>b&&g.push({text:o.slice(b,a),ruleId:null,originalText:null}),g.push({text:M.replacementTerm??"",ruleId:M.id,originalText:E}),b=Math.max(m,a+1)}return g.length>0?g:[{text:o,ruleId:null,originalText:null}]}function Vt(o,l,d=1,r=1){let g=Math.max(10,Math.min(36,Number.isFinite(o)?o:18)),b=Math.max(.7,Math.min(2,Number.isFinite(l)?l:1)),a=Math.max(.75,Math.min(1.35,Number.isFinite(d)?d:1)),m=Math.max(.5,Math.min(2,Number.isFinite(r)?r:1)),M=Math.abs(a-m)>.03?a/m:1;return Math.round(g*b*M*10)/10}function qt(o,l){return o?`#bf-reader-content { text-shadow: ${l?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function Ut(o){return o?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function Gt(o){if(!o)return!1;let l=/text-shadow\s*:\s*([^;!}]+)/gi,d=l.exec(o);for(;d;){let r=d[1].trim().toLowerCase();if(r&&r!=="none"&&r!=="initial"&&r!=="inherit"&&r!=="unset")return!0;d=l.exec(o)}return!1}function De(o){switch((o||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function at(o){if(o.length===0)return 0;let l=[...o].sort((g,b)=>g.value-b.value),d=l.reduce((g,b)=>g+Math.max(1,b.weight),0),r=0;for(let g of l)if(r+=Math.max(1,g.weight),r>=d/2)return g.value;return l[l.length-1].value}function Yt(o,l=1,d=!1){let r=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),g=o.reduce((S,B)=>S+Math.max(0,B.chars),0);if(o.length===0||g<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:d,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let b=o.filter(S=>Number.isFinite(S.fontSizePx)&&S.fontSizePx>0).map(S=>({value:S.fontSizePx/r,weight:Math.max(1,S.chars)})),a=b.length>0?at(b):18,m=Math.max(10,Math.min(36,Math.round(a))),M=o.filter(S=>Number.isFinite(S.fontWeight)&&S.fontWeight>0).map(S=>({value:S.fontWeight,weight:Math.max(1,S.chars)})),E=M.length>0?at(M):400,C=Math.max(300,Math.min(800,Math.round(E/100)*100)),y=0,x=0,v=0,P={},R=[],j=[],W=[];for(let S of o){let B=Math.max(1,S.chars);S.isItalic&&(y+=B),S.isUnderline&&(x+=B),S.hyphenAuto&&(v+=B);let _=De(S.textAlign);P[_]=(P[_]??0)+B;let tt=Math.max(8,S.fontSizePx);S.lineHeightPx!==null&&Number.isFinite(S.lineHeightPx)&&S.lineHeightPx>0?R.push({value:S.lineHeightPx/tt,weight:B}):R.push({value:1.5,weight:B}),Number.isFinite(S.marginBottomPx)&&S.marginBottomPx>=0&&j.push({value:S.marginBottomPx/tt,weight:B}),Number.isFinite(S.letterSpacingPx)&&W.push({value:S.letterSpacingPx/tt,weight:B})}let D=R.length>0?at(R):1.7,q=Math.max(1.1,Math.min(2.6,Math.round(D*20)/20)),$=j.length>0?at(j):1.15,F=Math.max(0,Math.min(2.2,Math.round($*20)/20)),U=W.length>0?at(W):0,z=Math.max(-.04,Math.min(.24,Math.round(U*100)/100)),I="epub-default",G=0;for(let[S,B]of Object.entries(P))B>G&&(I=S,G=B);return{hasProse:!0,fontSizePx:m,fontWeight:C,fontItalic:y>g*.6,fontUnderline:x>g*.6,textShadow:d,lineHeight:q,paragraphSpacingEm:F,letterSpacingEm:z,textAlign:I,hyphenation:v>g*.5}}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let l=1,d=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",r="VERTICAL_SCROLL",g=0,b=0,a=0,m=1,M=[0],E=null,C=null,y=null,x=null,v=null,P=null,R="",j=24,W=24,D=24,q=null,$=!1,F=!1,U=[];function z(){let t=window.visualViewport,e=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(e?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,i=(e?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,i)}}function I(t,e){try{let n=JSON.stringify({schema:l,sessionId:d,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function G(){if(U.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(e=>{let n=e;n.tagName.toLowerCase()==="style"&&U.push({el:n,text:n.textContent||""})})}function S(){try{let t=document.body||document.documentElement;if(!t)return 1;let e=document.createElement("span");e.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),e.textContent="M",t.appendChild(e);let n=Number.parseFloat(window.getComputedStyle(e).fontSize||"100");t.removeChild(e);let i=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,i))}catch{return 1}}function B(){let t=_();G();let e=S(),n=U.some(c=>Gt(c.text));if(!n){let c=t.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),h=Math.min(40,c.length);for(let p=0;p<h;p++){let T=window.getComputedStyle(c[p]).textShadow;if(T&&T!=="none"){n=!0;break}}}let i=[],u=t.querySelectorAll("p, li, blockquote, dd");for(let c=0;c<u.length&&i.length<24;c++){let h=u[c];(h.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(h)}if(i.length<24){let c=t.querySelectorAll('div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"])');for(let h=0;h<c.length&&i.length<24;h++){let p=c[h];if(p.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(p.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(p)}}let s=i.map(c=>{let h=window.getComputedStyle(c),p=(c.textContent||"").replace(/\s+/g," ").trim().length,T=Number.parseFloat(h.fontSize||"18")||18,w=Number.parseInt(h.fontWeight||"400",10)||400,L=h.fontStyle==="italic"||h.fontStyle==="oblique",O=(h.textDecorationLine||h.textDecoration||"").toLowerCase().includes("underline"),A=Number.parseFloat(h.lineHeight||""),H=Number.isFinite(A)&&A>0?A:null,N=Number.parseFloat(h.marginBottom||"0")||0,Y=Number.parseFloat(h.letterSpacing||"0"),nt=Number.isFinite(Y)?Y:0,X=(h.hyphens||h.webkitHyphens||"").toLowerCase();return{chars:p,fontSizePx:T,fontWeight:w,isItalic:L,isUnderline:O,lineHeightPx:H,marginBottomPx:N,letterSpacingPx:nt,textAlign:h.textAlign||"start",hyphenAuto:X==="auto"}}),f=Yt(s,e,n);I("epubCss",{hasProse:f.hasProse,fontSizePx:f.fontSizePx,fontWeight:f.fontWeight,fontItalic:f.fontItalic,fontUnderline:f.fontUnderline,textShadow:f.textShadow,lineHeight:f.lineHeight,paragraphSpacingEm:f.paragraphSpacingEm,letterSpacingEm:f.letterSpacingEm,textAlign:f.textAlign,hyphenation:f.hyphenation,zoomScale:e})}function _(){if(x&&document.body.contains(x))return y=document.getElementById("bf-page-frame"),x;let t=document.getElementById("bf-reader-content");if(t)return x=t,t.classList.add("bookflow-reader-prose"),y=document.getElementById("bf-page-frame"),t;let e=document.createElement("div");e.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return e.appendChild(n),document.body.appendChild(e),y=e,x=n,G(),n}function tt(){if(E&&E.parentNode)return E;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),E=t,t}function Jt(){if(C&&C.parentNode)return C;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),C=t,t}function it(t,e){t.querySelectorAll(`span[${e}]`).forEach(i=>{let u=i.parentNode;if(u){if(e==="data-bf-glossary"){let s=i.getAttribute("data-bf-orig");if(s!==null){u.replaceChild(document.createTextNode(s),i);return}}for(;i.firstChild;)u.insertBefore(i.firstChild,i);u.removeChild(i)}}),t.normalize()}function yt(t,e){let n=[],i=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),u=i.nextNode();for(;u;){let s=u.parentElement;s&&u.nodeValue&&u.nodeValue.trim().length>0&&!s.closest(e)&&n.push(u),u=i.nextNode()}return n}function jt(t,e){if(it(t,"data-bf-glossary"),!e||e==="[]")return;let n=[];try{let s=JSON.parse(e);Array.isArray(s)&&(n=s)}catch{return}let i=n.filter(s=>s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0);if(i.length===0)return;let u=yt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let s of u){let f=s.nodeValue||"",c=zt(f,i);if(!c.some(w=>w.ruleId!==null))continue;let p=s.parentNode;if(!p)continue;let T=document.createDocumentFragment();for(let w of c)if(w.ruleId===null)w.text&&T.appendChild(document.createTextNode(w.text));else{let L=document.createElement("span");L.setAttribute("data-bf-glossary",w.ruleId),L.setAttribute("data-bf-orig",w.originalText??""),L.className="bf-glossary-term",L.textContent=w.text,T.appendChild(L)}p.replaceChild(T,s)}}function Xt(t,e){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${e})`;let i=parseInt(n.slice(0,2),16),u=parseInt(n.slice(2,4),16),s=parseInt(n.slice(4,6),16);return`rgba(${i}, ${u}, ${s}, ${e})`}function Kt(t,e){if(it(t,"data-bf-ann"),!e||e==="[]")return;let n=[];try{let i=JSON.parse(e);Array.isArray(i)&&(n=i)}catch{return}if(n.length!==0)for(let i of n){let u=(i.quoteExact||"").trim();if(!u)continue;let s=yt(t,"script, style, [data-bf-ann]");for(let f of s){let c=f.nodeValue||"",h=c.indexOf(u);if(h===-1)continue;let p=f.parentNode;if(!p)break;let T=document.createDocumentFragment();h>0&&T.appendChild(document.createTextNode(c.slice(0,h)));let w=document.createElement("span");w.setAttribute("data-bf-ann",i.id),w.className=`bf-ann bf-ann-${i.style||"fill"}`,i.style==="underline"?(w.style.borderBottom=`2px solid ${i.colorHex||"#F59E0B"}`,w.style.paddingBottom="1px"):i.style==="strike"?(w.style.textDecoration="line-through",w.style.textDecorationColor=i.colorHex||"#F59E0B",w.style.textDecorationThickness="2px"):i.style==="wavy"?(w.style.textDecoration="underline wavy",w.style.textDecorationColor=i.colorHex||"#F59E0B"):(w.style.backgroundColor=Xt(i.colorHex||"#FACC15",.34),w.style.borderRadius="3px",w.style.padding="0 1px"),i.note&&i.note.trim().length>0&&w.setAttribute("data-bf-has-note","1"),w.textContent=c.slice(h,h+u.length),T.appendChild(w),h+u.length<c.length&&T.appendChild(document.createTextNode(c.slice(h+u.length))),p.replaceChild(T,f);break}}}function Zt(t,e,n){if(it(t,"data-bf-bionic"),it(t,"data-bf-firstword"),!e&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(u=>{let s=document.createTreeWalker(u,NodeFilter.SHOW_TEXT),f=[],c=s.nextNode();for(;c;){let p=c.parentElement;p&&c.nodeValue&&c.nodeValue.trim()&&!p.closest('pre, code, script, style, a[role="doc-noteref"]')&&f.push(c),c=s.nextNode()}let h=!1;for(let p of f){let T=p.nodeValue||"",w=p.parentNode;if(!w)continue;let L=T.split(/(\s+)/),k=document.createDocumentFragment(),O=!1;for(let A of L){if(!A||/^\s+$/.test(A)){k.appendChild(document.createTextNode(A));continue}let H=A.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!h&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(A)){h=!0,O=!0;let N=document.createElement("span");N.setAttribute("data-bf-firstword","1"),N.style.fontWeight="700",N.style.color="var(--bf-link)",N.textContent=A,k.appendChild(N);continue}if(e&&H){O=!0;let N=H[1],Y=H[2],nt=H[3],X=Y.length<=3?1:Math.ceil(Y.length*.48);N&&k.appendChild(document.createTextNode(N));let K=document.createElement("span");K.setAttribute("data-bf-bionic","1"),K.style.fontWeight="700",K.textContent=Y.slice(0,X),k.appendChild(K),k.appendChild(document.createTextNode(Y.slice(X)+nt));continue}k.appendChild(document.createTextNode(A))}O&&w.replaceChild(k,p)}})}function Qt(t){G();for(let n of U)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function te(t,e,n){t.querySelectorAll("[style]").forEach(u=>{let s=u;if(s.hasAttribute("data-bf-ann")||s.hasAttribute("data-bf-bionic")||s.hasAttribute("data-bf-firstword"))return;if(n)s.style.removeProperty("color"),s.style.removeProperty("background-color");else if(e){let c=(s.style.color||"").trim().toLowerCase();(c==="black"||c==="#000"||c==="#000000"||c.startsWith("rgb(0,"))&&s.style.removeProperty("color")}let f=(s.style.fontSize||"").trim().toLowerCase();(f==="0"||f==="0px"||f==="0pt"||f==="0em")&&s.style.removeProperty("font-size"),(s.style.position==="fixed"||s.style.position==="absolute")&&(s.style.position="static")})}function wt(t){q={...t},b+=1,t.mode&&(r=t.mode);let e=document.documentElement,n=_(),i=tt(),u=Jt();u.textContent=t.customFontsCss||"";let s=!!(t.usePublisherStyles??!0);Qt(s);let{vw:f,vh:c}=z(),h=Math.max(4,Number(t.marginHorizontalPx??24)),p=Math.max(4,Number(t.marginVerticalPx??24)),T=Math.max(4,Number(t.marginLeftPx??h)),w=Math.max(4,Number(t.marginRightPx??h)),L=Math.max(4,Number(t.marginTopPx??p)),k=Math.max(4,Number(t.marginBottomPx??p));j=Math.round((L+k)/2),W=L,D=k;let O=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),A=Math.max(.7,Math.min(2,Number(t.fontScale??1))),H=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),N=S(),Y=Vt(O,A,H,N),nt=Math.max(300,Math.min(800,Number(t.fontWeight??400))),X=!!(t.fontItalic??!1),K=!!(t.fontUnderline??!1),le=!!(t.textShadow??!0),ce=!!(t.fontSmoothing??!0),me=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),ue=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),de=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Tt=t.textAlign||"epub-default",Et=Tt!=="epub-default",kt=!!t.isEpubDefault,fe=!!(t.preservePublisherTypography??(kt&&s)),he=t.fontFamilyCss||"Literata, Georgia, serif",ge=t.backgroundColor||"#F7F3EA",pe=t.textColor||"#231F1A",be=t.linkColor||"#1D4ED8",gt=!!(t.isDarkTheme??!1),Pt=!!(t.overridePublisherColors??!0),Lt=!!(t.hyphenation??!1),xe=!!(t.indentFirstLine??!1),ye=!!(t.trimBlankLines??!1),we=!!(t.twoColumnOnWide??!1),Me=!!(t.invertImageInDarkMode??!1),ve=!!(t.transparentImageBackground??!1),Ce=!!(t.hasBackgroundTexture??!1),pt=$t({viewportWidthPx:f,marginLeftPx:T,marginRightPx:w,twoColumnOnWide:we});e.style.setProperty("--bf-bg",ge),e.style.setProperty("--bf-fg",pe),e.style.setProperty("--bf-link",be),e.style.setProperty("--bf-font-family",he),e.style.setProperty("--bf-font-size",`${Y}px`),e.style.setProperty("--bf-font-weight",String(nt)),e.style.setProperty("--bf-line-height",String(me)),e.style.setProperty("--bf-para-gap",`${ue}em`),e.style.setProperty("--bf-letter-spacing",`${de}em`),e.style.setProperty("--bf-margin-h",`${h}px`),e.style.setProperty("--bf-margin-v",`${p}px`),e.style.setProperty("--bf-text-align",Et?Tt:"start");let bt=r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL",Se=r==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",y&&(y.style.height=""),R="";let Te=Pt?`
      body, #bf-reader-content, #bf-reader-content p, #bf-reader-content div,
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-firstword]),
      #bf-reader-content li, #bf-reader-content dd, #bf-reader-content dt,
      #bf-reader-content blockquote, #bf-reader-content td, #bf-reader-content th,
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        color: var(--bf-fg) !important;
        background-color: transparent !important;
      }
      #bf-reader-content a {
        color: var(--bf-link) !important;
      }`:"",At=bt?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(f)}px !important;
        height: ${Math.round(c)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(c)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(c)}px !important;
        padding: ${L}px ${w}px ${k}px ${T}px !important;
        column-width: ${pt.columnWidthPx}px !important;
        column-gap: ${pt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Se?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(f)}px !important;
        height: ${Math.round(c)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${L}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(c)-L-k)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${w}px 0 ${T}px !important;
        will-change: transform;
      }`:`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        min-height: 100% !important;
        height: auto !important;
        overflow-y: visible !important;
        overflow-x: clip !important;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        min-height: 100% !important;
        height: auto !important;
        overflow: visible !important;
      }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${L}px ${w}px ${k}px ${T}px !important;
        overflow-x: hidden;
      }`,Ee=Math.max(160,Math.floor(c)-L-k-24),xt=bt?`${pt.contentMaxWidthPx}px`:"100%",Rt=Ce?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",ot=kt?"":"font-family: var(--bf-font-family) !important;",rt=Et?"text-align: var(--bf-text-align) !important;":"",ke=X?"font-style: italic !important;":"font-style: normal !important;",Bt=X?"font-style: italic !important;":"",It=K?"text-decoration: underline !important;":"text-decoration: none;",Ot=qt(le,gt),mt=Ut(ce),Pe=xe?"#bf-reader-content p { text-indent: 1.6em !important; }":"",Le=ye?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Ae=Math.abs(H-N)>.03?`font-size: ${(H/N*100).toFixed(2)}%;`:"",Re=fe?`
      html {
        ${Ae}
      }
      html, body {
        ${Rt}
        color: var(--bf-fg);
        ${mt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Lt?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${At}
      #bf-reader-content {
        ${mt}
        ${rt}
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${rt}
        text-wrap: balance;
      }
      ${Ot}
      `:`
      html, body {
        ${Rt}
        color: var(--bf-fg);
        ${ot}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${mt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Lt?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${At}
      #bf-reader-content {
        ${ot}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${mt}
        ${rt}
        ${It}
      }
      #bf-reader-content p,
      #bf-reader-content div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"]),
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${ot}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${rt}
        ${ke}
        ${It}
      }
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]) {
        ${ot}
        ${Bt}
        ${K?"text-decoration: underline !important;":""}
      }
      #bf-reader-content p, #bf-reader-content blockquote {
        margin-bottom: var(--bf-para-gap) !important;
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${ot}
        ${rt}
        ${Bt}
        text-wrap: balance;
      }
      #bf-reader-content h1 {
        font-size: calc(var(--bf-font-size) * 1.45) !important;
        line-height: 1.24;
        font-weight: 700;
        margin: 0.55em 0 0.35em;
      }
      #bf-reader-content h2 {
        font-size: calc(var(--bf-font-size) * 1.26) !important;
        line-height: 1.28;
        font-weight: 700;
        margin: 0.5em 0 0.32em;
      }
      #bf-reader-content h3 {
        font-size: calc(var(--bf-font-size) * 1.14) !important;
        line-height: 1.32;
        font-weight: 600;
        margin: 0.42em 0 0.28em;
      }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        font-size: calc(var(--bf-font-size) * 1.04) !important;
        line-height: 1.36;
        font-weight: 600;
        margin: 0.32em 0 0.22em;
      }
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        font-size: 0.78em !important;
        line-height: 1;
      }
      ${Ot}
      `;i.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Re}
      ${Pe}
      ${Le}
      #bf-reader-content figure {
        max-width: ${xt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Ee}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
      }
      #bf-reader-content img[data-bf-invert="true"] {
        filter: invert(0.88) hue-rotate(180deg);
      }
      #bf-reader-content img[data-bf-processed="transparent"] {
        background: transparent !important;
        border-radius: 0 !important;
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace !important;
        font-size: 0.88em;
        max-width: ${xt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${xt} !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      .bf-glossary-term {
        border-bottom: 1px dashed var(--bf-link);
      }
      @keyframes bfChapterEnterNext {
        from { opacity: 0; transform: translate3d(20px, 0, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterPrev {
        from { opacity: 0; transform: translate3d(-20px, 0, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      ${Te}
    `,te(n,gt,Pt),jt(n,t.glossaryJson),Kt(n,t.annotationsJson),Zt(n,!!t.bionicReading,!!t.highlightFirstWord);let Be=b;Dt(n,{transparentImageBackground:ve,invertImageInDarkMode:Me,isDarkTheme:gt},()=>{if(Be!==b)return;Z(a,!1,$&&!F&&r==="VERTICAL_SCROLL")}),!bt&&!t.scrollToEnd&&window.scrollTo(0,0),ee(b),ne(n,b)}function ee(t){let e=document.fonts;!e||!e.ready||e.status==="loaded"||e.ready.then(()=>{if(t!==b)return;let n=$&&!F&&r==="VERTICAL_SCROLL";Z(a,!n,n)}).catch(()=>{})}function ne(t,e){t.querySelectorAll("img").forEach(i=>{let u=i;if(u.complete||u.dataset.bfLoadBound==="1")return;u.dataset.bfLoadBound="1";let s=()=>{if(e!==b)return;Z(a,!1,$&&!F&&r==="VERTICAL_SCROLL")};u.addEventListener("load",s,{once:!0}),u.addEventListener("error",s,{once:!0})})}let oe=new Set(["img","svg","table","figure","pre"]),Mt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function re(t){let e=[],n=t.querySelectorAll(Mt),i=t.getBoundingClientRect(),u=P??(P=document.createRange());for(let s=0;s<n.length;s++){let f=n[s],c=f.tagName.toLowerCase();if(oe.has(c)){let p=f.getBoundingClientRect();p.height>0&&e.push({top:p.top-i.top,bottom:p.bottom-i.top});continue}if((c==="blockquote"||c==="li")&&f.querySelector(Mt))continue;try{u.selectNodeContents(f);let p=u.getClientRects();if(p.length>0){for(let T=0;T<p.length;T++){let w=p[T];w.height>0&&w.width>0&&e.push({top:w.top-i.top,bottom:w.bottom-i.top})}continue}}catch{}let h=f.getBoundingClientRect();h.height>0&&e.push({top:h.top-i.top,bottom:h.bottom-i.top})}try{u.collapse(!0)}catch{}return e}function vt(t,e,n){let i=_(),u=Math.max(120,Math.floor(n)-W-D),s=e[t]??0,f=t+1<e.length?e[t+1]:s+u,c=Math.max(1,Math.min(u,f-s+2));y&&y.style.setProperty("height",`${c}px`,"important"),i.style.transform=`translate3d(0, -${s}px, 0)`}function Z(t,e=!1,n=!1){let i=performance.now(),{vw:u,vh:s}=z(),f=_(),c=1,h=0,p=[];if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let O=Math.max(u,document.documentElement.scrollWidth,f.scrollWidth);c=_t(O,u),p=[],h=J(t??a,c),r==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:h*u,top:0,behavior:"auto"})}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let O=Math.max(120,Math.floor(s)-W-D);f.style.transform="";let A=Math.max(O,f.scrollHeight),H=re(f);p=Nt(H,O,A),c=Math.max(1,p.length),h=J(t??a,c),vt(h,p,s)}else{let O=Math.max(s,document.documentElement.scrollHeight,f.scrollHeight);if(p=[],c=Math.max(1,Math.ceil(O/s)),n){let A=Math.max(0,O-s);window.scrollTo({top:A,left:0,behavior:"auto"}),h=Math.max(0,c-1)}else if(typeof t=="number"&&t>0){let A=J(t,c),H=Math.max(0,O-s),N=A>=c-1?H:A*s;window.scrollTo({top:N,left:0,behavior:"auto"}),h=A}else h=J(Math.round((window.scrollY||0)/s),c)}let T=`${r}:${c}:${Math.round(u)}x${Math.round(s)}:${p.length}:${p[p.length-1]??0}`;if(e&&T===R&&!n)return;R=T,g+=1,m=c,a=h,M=p;let w=Math.round((performance.now()-i)*100)/100,L=f.querySelector("p")||f,k=window.getComputedStyle(L);I("layout",{mode:r,layoutVersion:g,pageCount:m,currentPage:a,viewportWidth:Math.round(u),viewportHeight:Math.round(s),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:M,measureMs:w,computedSample:{fontSizePx:Number.parseFloat(k.fontSize||"18")||18,lineHeightPx:Number.parseFloat(k.lineHeight||"27")||27,fontWeight:Number.parseInt(k.fontWeight||"400",10)||400}}),et()}function Ct(t){let e=[],n=t,i=_();for(;n&&n!==i&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let u=n,s=u.parentNode.children,f=0;for(let c=0;c<s.length;c++)if(s[c]===u){f=c;break}e.unshift(`${u.tagName.toLowerCase()}[${f}]`)}n=n.parentNode}return e.join("/")||"root"}function ae(){let t=_(),{vw:e,vh:n}=z(),i=Math.min(e-24,48),u=Math.min(n-24,j+28),s="",f="root",c,h=document.elementFromPoint(i,u);if(h&&t.contains(h))f=Ct(h),h.id&&(c=h.id),s=(h.textContent||"").trim();else{let k=t.querySelector("p, h1, h2, h3, li");k&&(f=Ct(k),k.id&&(c=k.id),s=(k.textContent||"").trim())}let p=s.replace(/\s+/g," ").trim(),T=p.slice(0,64),w=p.slice(64,96),L=m<=1?0:Math.min(1,Math.max(0,a/(m-1)));if(r==="VERTICAL_SCROLL"){let k=Math.max(0,document.documentElement.scrollHeight-n);L=k<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/k))}return{elementPath:f,elementId:c,textOffset:0,quotePrefix:"",quoteExact:T,quoteSuffix:w,chapterProgress:L}}function et(){v=ae();let{vw:t,vh:e}=z();I("location",{anchor:v,progressInChapter:v.chapterProgress,pageHint:{index:a,pageCount:m,layoutVersion:g,viewportWidth:Math.round(t),viewportHeight:Math.round(e)}})}function st(t){let{vw:e,vh:n}=z();if(a=J(t,m),r==="PROTO_A_JS_SCROLL"||r==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:a*e,top:0,behavior:"auto"});else if(r==="PROTO_B_CONTROLLED_LAYOUT")vt(a,M,n);else{let i=Math.max(0,document.documentElement.scrollHeight-n),u=a>=m-1?i:a*n;window.scrollTo({top:u,left:0,behavior:"auto"})}et()}function ie(t){if(!t||t==="root")return null;let e=_(),n=t.split("/").filter(Boolean);for(let i of n){let u=i.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!u)return null;let s=Number.parseInt(u[2],10),f=e.children[s];if(!f)return null;e=f}return e}function se(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?ie(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&m>1&&st(Math.round(t.chapterProgress*(m-1)));return}let{vw:n}=z();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let u=e.getBoundingClientRect().left+(window.scrollX||0),s=J(Math.floor(u/n),m);st(s)}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let i=_();i.style.transform="";let u=i.getBoundingClientRect(),s=e.getBoundingClientRect().top-u.top,f=0;for(let c=0;c<M.length&&M[c]<=s+12;c++)f=c;st(f)}else e.scrollIntoView({behavior:"auto",block:"start"})}function ft(t){try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||Ht(d,e.sessionId))return;switch(e.type){case"applyStyle":$=!!e.payload?.scrollToEnd,F=!1,wt(e.payload||{}),Z(e.payload?.targetPage,!1,$);break;case"measure":Z(e.payload?.targetPage);break;case"goToPage":$=!1,st(Number(e.payload?.index??0));break;case"goToEnd":{$=!0,F=!1;let{vh:n}=z(),i=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:i,left:0,behavior:"auto"}),a=Math.max(0,m-1),et();break}case"goToAnchor":se(e.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),I("selection",{active:!1,text:""});break}case"chapterEnter":{let n=_(),i=Math.max(120,Math.min(650,Number(e.payload?.durationMs??240))),u=e.payload?.forward===!1?"bfChapterEnterPrev":"bfChapterEnterNext";n.style.animation="none",n.offsetWidth,n.style.animation=`${u} ${i}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{I("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",ft),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",ft):window.BookFlowBridge.onmessage=ft),document.addEventListener("click",t=>{let e=t.target;if(!e)return;let n=e.closest("[data-bf-ann]");if(n){let p=n.getAttribute("data-bf-ann");if(p){I("annotationTapped",{id:p});return}}let i=e.closest("a[href]");if(!i)return;let u=i.getAttribute("href")||"";if(!u.startsWith("#"))return;let s=u.slice(1);if(!s)return;let f=(i.getAttribute("epub:type")||i.getAttribute("role")||"").toLowerCase(),c=(i.textContent||"").trim();if(f.includes("noteref")||f.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(c)||/(?:fn|note|footnote|endnote)/i.test(s)){let p=document.getElementById(s);if(p){t.preventDefault(),t.stopPropagation();let w=((p.closest("aside, li, p, div")||p).textContent||"").trim().slice(0,1200);I("footnoteTapped",{href:u,label:c||"Footnote",inlineHtml:w})}}}),window.addEventListener("touchstart",()=>{F=!0,$=!1},{passive:!0});let lt=null;window.addEventListener("scroll",()=>{lt!==null&&window.clearTimeout(lt),lt=window.setTimeout(()=>{lt=null;let{vw:t,vh:e}=z();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let n=J(Math.round((window.scrollX||0)/t),m);n!==a&&(a=n,et())}else if(r==="VERTICAL_SCROLL"){let n=J(Math.round((window.scrollY||0)/e),m);n!==a&&(a=n),et()}},120)},{passive:!0});let ct=null;window.addEventListener("resize",()=>{ct!==null&&window.clearTimeout(ct),ct=window.setTimeout(()=>{ct=null,q&&wt(q),Z(a,!0)},80)},{passive:!0});let ht=null;document.addEventListener("selectionchange",()=>{ht!==null&&window.clearTimeout(ht),ht=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){I("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();I("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function St(){_(),B(),I("ready",{schema:l})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",St,{once:!0}):St()})();})();
