(()=>{function te(n,l,i){let r=Math.max(1,Math.floor(l)),f=Math.max(r,Math.ceil(i));if(n.length===0){let y=[0];for(let x=r;x<f;x+=r)y.push(x);return y}let p=!0,d=[],u=-1/0,T=-1/0;for(let y=0;y<n.length;y++){let x=n[y];if(!Number.isFinite(x.top)||!Number.isFinite(x.bottom))continue;let C=x.top<0?0:x.top,L=x.bottom;L<=C||((C<u||C===u&&L<T)&&(p=!1),u=C,T=L,d.push(C===x.top?x:{top:C,bottom:L}))}p||d.sort((y,x)=>y.top-x.top||y.bottom-x.bottom);let E=[0],w=0;for(let y=0;y<d.length;y++){let x=d[y];if(!(x.bottom<=w))for(;x.bottom>w+r;){let C=x.top>w+4?Math.floor(x.top):w+r;if(C<=w||C>=f)break;E.push(C),w=C}}for(;E[E.length-1]+r<f-2;)E.push(E[E.length-1]+r);return E}function ee(n){let l=Math.max(120,Math.floor(n.viewportWidthPx)),i=Math.max(0,Math.floor(n.marginLeftPx)),r=Math.max(0,Math.floor(n.marginRightPx));if(n.twoColumnOnWide&&l>=700){let p=Math.max(16,i+r),d=Math.max(120,Math.floor((l-i-r-p)/2));return{columnsPerViewport:2,columnWidthPx:d,columnGapPx:p,contentMaxWidthPx:d}}let f=Math.max(120,l-i-r);return{columnsPerViewport:1,columnWidthPx:f,columnGapPx:i+r,contentMaxWidthPx:f}}function ne(n,l){let i=Math.max(1,l),f=(Math.max(i,n)-2)/i;return Math.max(1,Math.ceil(f))}function J(n,l){if(!Number.isFinite(n))return 0;let i=Math.max(0,l-1);return Math.min(i,Math.max(0,Math.round(n)))}function oe(n,l){return!n||!l?!0:n!==l}function en(n,l,i){if(l<4||i<4||n.length<l*i*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let r=0,f=0,p=0,d=0,u=0,T=Math.max(1,Math.floor(l/64)),E=Math.max(1,Math.floor(i/64)),w=Math.max(2,Math.floor(l*.04)),y=Math.max(2,Math.floor(i*.04));for(let $=0;$<i;$+=E)for(let F=0;F<l;F+=T){let V=($*l+F)*4,N=n[V],H=n[V+1],K=n[V+2];if(n[V+3]<20)continue;let _=Math.max(N,H,K),U=Math.min(N,H,K),v=_===0?0:(_-U)/_,B=.2126*N+.7152*H+.0722*K;u++,v>.22&&B>45&&B<225&&d++,(F<w||F>=l-w||$<y||$>=i-y)&&(r++,B>=218&&(v<=.16||_-U<=16)?f++:B<=36&&(v<=.25||_-U<=18)&&p++)}if(r===0||u===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let x=f/r,C=p/r,L=d/u,A=x>=.78&&L<.35,z=C>=.78&&L<.35;return{isTextLikeLightBg:A,isTextLikeDarkBg:z,borderWhiteRatio:x,borderDarkRatio:C}}function nn(n,l){let i=new Uint8ClampedArray(n.length);for(let r=0;r<n.length;r+=4){let f=n[r],p=n[r+1],d=n[r+2],u=n[r+3];if(u===0){i[r]=0,i[r+1]=0,i[r+2]=0,i[r+3]=0;continue}let T=Math.max(f,p,d),E=Math.min(f,p,d),w=T-E,y=.2126*f+.7152*p+.0722*d;if(l.sourceBgMode==="light"){let x=Math.max(255-f,255-p,255-d),C=u;if(l.transparentBg){if(x<=22&&w<=22)C=0;else if(x<85&&w<40){let L=(x-22)/63;C=Math.round(u*Math.min(1,Math.max(0,L)))}}if(l.targetDarkBg&&C>0)if(w<32){let L=Math.min(1,Math.max(0,(235-y)/215)),A=Math.round(135+L*106);f=A,p=A+2,d=Math.min(255,A+6)}else y<90&&(f=Math.min(255,Math.round(f*1.28+18)),p=Math.min(255,Math.round(p*1.28)),d=Math.min(255,Math.round(d*1.28)));i[r]=f,i[r+1]=p,i[r+2]=d,i[r+3]=C}else{let x=Math.max(f,p,d),C=u;if(l.transparentBg){if(x<=24&&w<=22)C=0;else if(x<80&&w<38){let L=(x-24)/56;C=Math.round(u*Math.min(1,Math.max(0,L)))}}if(!l.targetDarkBg&&C>0&&w<32){let L=Math.min(1,Math.max(0,(y-20)/215)),A=Math.round(110-L*88);f=A,p=A,d=A}i[r]=f,i[r+1]=p,i[r+2]=d,i[r+3]=C}}return i}var on=24,re=12*1024*1024,D=new Map,rt=0;function rn(n,l){let i=D.get(n);if(i!==void 0&&(rt=Math.max(0,rt-i.length),D.delete(n)),!(l.length>re)){for(;D.size>=on||rt+l.length>re&&D.size>0;){let r=D.keys().next().value;if(r===void 0)break;let f=D.get(r)||"";D.delete(r),rt=Math.max(0,rt-f.length)}D.set(n,l),rt+=l.length}}function an(n){let l=2166136261;for(let i=0;i<n.length;i++)l^=n.charCodeAt(i),l=Math.imul(l,16777619);return(l>>>0).toString(36)}function ln(n,l){return`${l.isDarkTheme?"D":"L"}_${l.transparentImageBackground?"T":"0"}_${l.invertImageInDarkMode?"I":"0"}_${an(n)}_${n.length}`}function ae(n){return n?/^data:image\/svg\+xml/i.test(n)||/\.svg(?:[?#].*)?$/i.test(n):!0}async function sn(n,l){if(!n||!l.transparentImageBackground&&!(l.isDarkTheme&&l.invertImageInDarkMode))return{src:n,mode:"original"};if(ae(n))return{src:n,mode:"original"};let i=ln(n,l),r=D.get(i);if(r!==void 0)return D.delete(i),D.set(i,r),{src:r,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:n,mode:"original"};try{let f=await new Promise((y,x)=>{let C=new Image;/^https?:/i.test(n)&&(C.crossOrigin="anonymous"),C.onload=()=>y(C),C.onerror=()=>x(new Error("Image load error")),C.src=n}),p=f.naturalWidth,d=f.naturalHeight;if(p<8||d<8||p>2400||d>2400||p*d>4e6)return{src:n,mode:"original"};let u=document.createElement("canvas");u.width=p,u.height=d;let T=u.getContext("2d",{willReadFrequently:!0});if(!T)return{src:n,mode:"original"};T.drawImage(f,0,0);let E=T.getImageData(0,0,p,d),w=en(E.data,p,d);if(l.transparentImageBackground&&(w.isTextLikeLightBg||w.isTextLikeDarkBg)){let y=nn(E.data,{targetDarkBg:l.isDarkTheme,transparentBg:!0,sourceBgMode:w.isTextLikeLightBg?"light":"dark"});E.data.set(y),T.putImageData(E,0,0);let x=u.toDataURL("image/png");return rn(i,x),{src:x,mode:"transparent-text"}}return l.isDarkTheme&&l.invertImageInDarkMode?{src:n,mode:"css-invert"}:{src:n,mode:"original"}}catch{return{src:n,mode:"original"}}}var pt=0;function ie(n,l,i){pt+=1;let r=pt,f=Array.from(n.querySelectorAll("img"));if(f.length===0)return;let p=l.transparentImageBackground||l.isDarkTheme&&l.invertImageInDarkMode,d=0;for(let u of f){if(u.getAttribute("data-bf-cover")==="true"||u.closest(".bf-cover-page")){u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed");continue}let T=u.getAttribute("data-bf-orig-src")||u.getAttribute("src")||"";if(!T)continue;if(u.hasAttribute("data-bf-orig-src")||u.setAttribute("data-bf-orig-src",T),!p||ae(T)){u.getAttribute("src")!==T&&u.setAttribute("src",T),u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed");continue}let E=u.dataset.bfResolvedUrl||u.currentSrc||u.src||T;E&&!E.startsWith("data:image/png")&&(u.dataset.bfResolvedUrl=E);let w=u.dataset.bfResolvedUrl||T;d+=1,sn(w,l).then(y=>{r!==pt||!n.contains(u)||(y.mode==="transparent-text"?(u.removeAttribute("data-bf-invert"),u.setAttribute("data-bf-processed","transparent"),u.setAttribute("src",y.src)):y.mode==="css-invert"?(u.removeAttribute("data-bf-processed"),u.getAttribute("src")!==T&&u.setAttribute("src",T),u.setAttribute("data-bf-invert","true")):(u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed"),u.getAttribute("src")!==T&&u.setAttribute("src",T)))}).finally(()=>{d-=1,d===0&&r===pt&&i&&i()})}}function cn(n){return n.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function bt(n){return!!n&&/[\p{L}\p{N}_]/u.test(n)}function le(n){return!Array.isArray(n)||n.length===0?[]:n.map((i,r)=>({rule:i,index:r})).filter(({rule:i})=>!!(i&&i.enabled!==!1&&i.originalTerm&&i.originalTerm.length>0)).sort((i,r)=>{let f=r.rule.originalTerm.length-i.rule.originalTerm.length;return f!==0?f:i.index-r.index}).map(({rule:i})=>({rule:i,wholeWord:i.wholeWord!==!1,startsWord:bt(i.originalTerm[0]),endsWord:bt(i.originalTerm[i.originalTerm.length-1]),regex:new RegExp(cn(i.originalTerm),i.caseSensitive?"g":"gi")}))}function se(n,l){if(!n||l.length===0)return[{text:n,ruleId:null,originalText:null}];let i=new Array(l.length);for(let p=0;p<l.length;p++)i[p]={start:-1,end:-1,matchedText:""};let r=[],f=0;for(;f<n.length;){let p=-1,d=-1,u=null,T="";for(let E=0;E<l.length;E++){let w=i[E];if(w.start===-2)continue;let y=l[E];if(w.start<f){y.regex.lastIndex=f;let x=y.regex.exec(n),C=!1;for(;x;){let L=x.index,A=L+x[0].length;if(y.wholeWord){let z=!y.startsWord||L===0||!bt(n[L-1]),$=!y.endsWord||A>=n.length||!bt(n[A]);if(!z||!$){y.regex.lastIndex=L+1,x=y.regex.exec(n);continue}}w.start=L,w.end=A,w.matchedText=x[0],C=!0;break}if(!C){w.start=-2;continue}}(p===-1||w.start<p||w.start===p&&w.end-w.start>d-p)&&(p=w.start,d=w.end,u=y.rule,T=w.matchedText)}if(u===null||p===-1){if(f===0)return[{text:n,ruleId:null,originalText:null}];r.push({text:n.slice(f),ruleId:null,originalText:null});break}p>f&&r.push({text:n.slice(f,p),ruleId:null,originalText:null}),r.push({text:u.replacementTerm??"",ruleId:u.id,originalText:T}),f=Math.max(d,p+1)}return r.length>0?r:[{text:n,ruleId:null,originalText:null}]}function ce(n,l,i=1,r=1){let f=Math.max(10,Math.min(36,Number.isFinite(n)?n:18)),p=Math.max(.7,Math.min(2,Number.isFinite(l)?l:1)),d=Math.max(.75,Math.min(1.35,Number.isFinite(i)?i:1)),u=Math.max(.5,Math.min(2,Number.isFinite(r)?r:1)),T=Math.abs(d-u)>.03?d/u:1;return Math.round(f*p*T*10)/10}function me(n,l){return n?`#bf-reader-content { text-shadow: ${l?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function ue(n){return n?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function de(n){if(!n)return!1;let l=/text-shadow\s*:\s*([^;!}]+)/gi,i=l.exec(n);for(;i;){let r=i[1].trim().toLowerCase();if(r&&r!=="none"&&r!=="initial"&&r!=="inherit"&&r!=="unset")return!0;i=l.exec(n)}return!1}function mn(n){switch((n||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function ct(n){if(n.length===0)return 0;let l=[...n].sort((f,p)=>f.value-p.value),i=l.reduce((f,p)=>f+Math.max(1,p.weight),0),r=0;for(let f of l)if(r+=Math.max(1,f.weight),r>=i/2)return f.value;return l[l.length-1].value}function fe(n,l=1,i=!1){let r=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),f=n.reduce((v,B)=>v+Math.max(0,B.chars),0);if(n.length===0||f<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:i,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let p=n.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/r,weight:Math.max(1,v.chars)})),d=p.length>0?ct(p):18,u=Math.max(10,Math.min(36,Math.round(d))),T=n.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),E=T.length>0?ct(T):400,w=Math.max(300,Math.min(800,Math.round(E/100)*100)),y=0,x=0,C=0,L={},A=[],z=[],$=[];for(let v of n){let B=Math.max(1,v.chars);v.isItalic&&(y+=B),v.isUnderline&&(x+=B),v.hyphenAuto&&(C+=B);let tt=mn(v.textAlign);L[tt]=(L[tt]??0)+B;let Z=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?A.push({value:v.lineHeightPx/Z,weight:B}):A.push({value:1.5,weight:B}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&z.push({value:v.marginBottomPx/Z,weight:B}),Number.isFinite(v.letterSpacingPx)&&$.push({value:v.letterSpacingPx/Z,weight:B})}let F=A.length>0?ct(A):1.7,V=Math.max(1.1,Math.min(2.6,Math.round(F*20)/20)),N=z.length>0?ct(z):1.15,H=Math.max(0,Math.min(2.2,Math.round(N*20)/20)),K=$.length>0?ct($):0,at=Math.max(-.04,Math.min(.24,Math.round(K*100)/100)),_="epub-default",U=0;for(let[v,B]of Object.entries(L))B>U&&(_=v,U=B);return{hasProse:!0,fontSizePx:u,fontWeight:w,fontItalic:y>f*.6,fontUnderline:x>f*.6,textShadow:i,lineHeight:V,paragraphSpacingEm:H,letterSpacingEm:at,textAlign:_,hyphenation:C>f*.5}}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let l=1,i=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",r="VERTICAL_SCROLL",f=0,p=0,d=0,u=1,T=[0],E=null,w=null,y=null,x=null,C=null,L=null,A="",z=24,$=24,F=24,V=null,N=!1,H=!1,K="",at=null,_=null,U="",v="[]",B="[]",tt="false:false",Z="false:false:false",Rt=!1,mt=[];function j(){let t=window.visualViewport,o=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),e=(o?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,s=(o?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,e),vh:Math.max(1,s)}}function q(t,o){try{let e=JSON.stringify({schema:l,sessionId:i,type:t,payload:o});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(e)}catch{}}function xt(){if(mt.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(o=>{let e=o;e.tagName.toLowerCase()==="style"&&mt.push({el:e,text:e.textContent||""})})}function At(){try{let t=document.body||document.documentElement;if(!t)return 1;let o=document.createElement("span");o.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),o.textContent="M",t.appendChild(o);let e=Number.parseFloat(window.getComputedStyle(o).fontSize||"100");t.removeChild(o);let s=Number.isFinite(e)&&e>0?e/100:1;return Math.max(.5,Math.min(2,s))}catch{return 1}}function he(){let t=G();xt();let o=At(),e=mt.some(m=>de(m.text));if(!e){let m=t.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),b=Math.min(40,m.length);for(let g=0;g<b;g++){let S=window.getComputedStyle(m[g]).textShadow;if(S&&S!=="none"){e=!0;break}}}let s=[],a=t.querySelectorAll("p, li, blockquote, dd");for(let m=0;m<a.length&&s.length<24;m++){let b=a[m];(b.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(b)}if(s.length<24){let m=t.querySelectorAll('div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"])');for(let b=0;b<m.length&&s.length<24;b++){let g=m[b];if(g.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(g.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(g)}}let c=s.map(m=>{let b=window.getComputedStyle(m),g=(m.textContent||"").replace(/\s+/g," ").trim().length,S=Number.parseFloat(b.fontSize||"18")||18,P=Number.parseInt(b.fontWeight||"400",10)||400,I=b.fontStyle==="italic"||b.fontStyle==="oblique",R=(b.textDecorationLine||b.textDecoration||"").toLowerCase().includes("underline"),k=Number.parseFloat(b.lineHeight||""),O=Number.isFinite(k)&&k>0?k:null,W=Number.parseFloat(b.marginBottom||"0")||0,Y=Number.parseFloat(b.letterSpacing||"0"),Q=Number.isFinite(Y)?Y:0,X=(b.hyphens||b.webkitHyphens||"").toLowerCase();return{chars:g,fontSizePx:S,fontWeight:P,isItalic:I,isUnderline:R,lineHeightPx:O,marginBottomPx:W,letterSpacingPx:Q,textAlign:b.textAlign||"start",hyphenAuto:X==="auto"}}),h=fe(c,o,e);q("epubCss",{hasProse:h.hasProse,fontSizePx:h.fontSizePx,fontWeight:h.fontWeight,fontItalic:h.fontItalic,fontUnderline:h.fontUnderline,textShadow:h.textShadow,lineHeight:h.lineHeight,paragraphSpacingEm:h.paragraphSpacingEm,letterSpacingEm:h.letterSpacingEm,textAlign:h.textAlign,hyphenation:h.hyphenation,zoomScale:o})}function G(){if(x&&document.body.contains(x))return y=document.getElementById("bf-page-frame"),x;let t=document.getElementById("bf-reader-content");if(t)return x=t,t.classList.add("bookflow-reader-prose"),y=document.getElementById("bf-page-frame"),t;let o=document.createElement("div");o.id="bf-page-frame";let e=document.createElement("div");for(e.id="bf-reader-content",e.className="bookflow-reader-prose";document.body.firstChild;)e.appendChild(document.body.firstChild);return o.appendChild(e),document.body.appendChild(o),y=o,x=e,xt(),e}function ge(){if(E&&E.parentNode)return E;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),E=t,t}function pe(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function ut(t,o){let e=t.querySelectorAll(`span[${o}]`);e.length!==0&&(e.forEach(s=>{let a=s.parentNode;if(a){if(o==="data-bf-glossary"){let c=s.getAttribute("data-bf-orig");if(c!==null){a.replaceChild(document.createTextNode(c),s);return}}for(;s.firstChild;)a.insertBefore(s.firstChild,s);a.removeChild(s)}}),t.normalize())}function Bt(t,o){let e=[],s=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),a=s.nextNode();for(;a;){let c=a.parentElement;c&&a.nodeValue&&a.nodeValue.trim().length>0&&!c.closest(o)&&e.push(a),a=s.nextNode()}return e}function be(t,o){if(ut(t,"data-bf-glossary"),!o||o==="[]")return;let e=[];try{let c=JSON.parse(o);Array.isArray(c)&&(e=c)}catch{return}let s=le(e);if(s.length===0)return;let a=Bt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of a){let h=c.nodeValue||"",m=se(h,s);if(m.length===1&&m[0].ruleId===null)continue;let b=c.parentNode;if(!b)continue;let g=document.createDocumentFragment();for(let S of m)if(S.ruleId===null)S.text&&g.appendChild(document.createTextNode(S.text));else{let P=document.createElement("span");P.setAttribute("data-bf-glossary",S.ruleId),P.setAttribute("data-bf-orig",S.originalText??""),P.className="bf-glossary-term",P.textContent=S.text,g.appendChild(P)}b.replaceChild(g,c)}}function xe(t,o){let e=t.replace("#","");if(e.length!==6)return`rgba(250, 204, 21, ${o})`;let s=parseInt(e.slice(0,2),16),a=parseInt(e.slice(2,4),16),c=parseInt(e.slice(4,6),16);return`rgba(${s}, ${a}, ${c}, ${o})`}function ye(t,o){if(ut(t,"data-bf-ann"),!o||o==="[]")return;let e=[];try{let a=JSON.parse(o);Array.isArray(a)&&(e=a)}catch{return}if(e.length===0)return;let s=Bt(t,"script, style, [data-bf-ann]");if(s.length!==0)for(let a of e){let c=(a.quoteExact||"").trim();if(c)for(let h=0;h<s.length;h++){let m=s[h],b=m.nodeValue||"",g=b.indexOf(c);if(g===-1)continue;let S=m.parentNode;if(!S)break;let P=document.createDocumentFragment(),I=g>0?document.createTextNode(b.slice(0,g)):null;I&&P.appendChild(I);let M=document.createElement("span");M.setAttribute("data-bf-ann",a.id),M.className=`bf-ann bf-ann-${a.style||"fill"}`,a.style==="underline"?(M.style.borderBottom=`2px solid ${a.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):a.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=a.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):a.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=a.colorHex||"#F59E0B"):(M.style.backgroundColor=xe(a.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),a.note&&a.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=b.slice(g,g+c.length),P.appendChild(M);let R=g+c.length<b.length?document.createTextNode(b.slice(g+c.length)):null;R&&P.appendChild(R),S.replaceChild(P,m);let k=[];I&&I.nodeValue&&I.nodeValue.trim().length>0&&k.push(I),R&&R.nodeValue&&R.nodeValue.trim().length>0&&k.push(R),s.splice(h,1,...k);break}}}function we(t,o,e){if(ut(t,"data-bf-bionic"),ut(t,"data-bf-firstword"),!o&&!e)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(a=>{let c=document.createTreeWalker(a,NodeFilter.SHOW_TEXT),h=[],m=c.nextNode();for(;m;){let g=m.parentElement;g&&m.nodeValue&&m.nodeValue.trim()&&!g.closest('pre, code, script, style, a[role="doc-noteref"]')&&h.push(m),m=c.nextNode()}let b=!1;for(let g of h){let S=g.nodeValue||"",P=g.parentNode;if(!P)continue;let I=S.split(/(\s+)/),M=document.createDocumentFragment(),R=!1;for(let k of I){if(!k||/^\s+$/.test(k)){M.appendChild(document.createTextNode(k));continue}let O=k.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!b&&e&&/[A-Za-z0-9\u00C0-\u024F]/.test(k)){b=!0,R=!0;let W=document.createElement("span");W.setAttribute("data-bf-firstword","1"),W.style.fontWeight="700",W.style.color="var(--bf-link)",W.textContent=k,M.appendChild(W);continue}if(o&&O){R=!0;let W=O[1],Y=O[2],Q=O[3],X=Y.length<=3?1:Math.ceil(Y.length*.48);W&&M.appendChild(document.createTextNode(W));let nt=document.createElement("span");nt.setAttribute("data-bf-bionic","1"),nt.style.fontWeight="700",nt.textContent=Y.slice(0,X),M.appendChild(nt),M.appendChild(document.createTextNode(Y.slice(X)+Q));continue}M.appendChild(document.createTextNode(k))}R&&P.replaceChild(M,g)}})}function Me(t){xt();for(let e of mt)e.el.textContent=t?e.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(e=>{e.disabled=!t})}function Ce(t,o,e){t.querySelectorAll("[style]").forEach(a=>{let c=a;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(e)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(o){let m=(c.style.color||"").trim().toLowerCase();(m==="black"||m==="#000"||m==="#000000"||m.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let h=(c.style.fontSize||"").trim().toLowerCase();(h==="0"||h==="0px"||h==="0pt"||h==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function It(t){let o={...t};delete o.targetPage,delete o.scrollToEnd,V=o,p+=1;let e=r;t.mode&&(r=t.mode);let s=document.documentElement,a=G(),c=ge(),h=pe(),m=t.customFontsCss||"";m!==K&&(h.textContent=m,K=m);let b=!!(t.usePublisherStyles??!0);at!==b&&(Me(b),at=b,_=null);let{vw:g,vh:S}=j(),P=Math.max(4,Number(t.marginHorizontalPx??24)),I=Math.max(4,Number(t.marginVerticalPx??24)),M=Math.max(4,Number(t.marginLeftPx??P)),R=Math.max(4,Number(t.marginRightPx??P)),k=Math.max(4,Number(t.marginTopPx??I)),O=Math.max(4,Number(t.marginBottomPx??I));z=Math.round((k+O)/2),$=k,F=O;let W=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),Y=Math.max(.7,Math.min(2,Number(t.fontScale??1))),Q=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),X=_??(_=At()),nt=ce(W,Y,Q,X),Re=Math.max(300,Math.min(800,Number(t.fontWeight??400))),_t=!!(t.fontItalic??!1),Ht=!!(t.fontUnderline??!1),Ae=!!(t.textShadow??!0),Be=!!(t.fontSmoothing??!0),Ie=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),Oe=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),$e=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Ft=t.textAlign||"epub-default",Dt=Ft!=="epub-default",zt=!!t.isEpubDefault,Ne=!!(t.preservePublisherTypography??(zt&&b)),We=t.fontFamilyCss||"Literata, Georgia, serif",_e=t.backgroundColor||"#F7F3EA",He=t.textColor||"#231F1A",Fe=t.linkColor||"#1D4ED8",ot=!!(t.isDarkTheme??!1),Mt=!!(t.overridePublisherColors??!0),Vt=!!(t.hyphenation??!1),De=!!(t.indentFirstLine??!1),ze=!!(t.trimBlankLines??!1),Ve=!!(t.twoColumnOnWide??!1),Ct=!!(t.invertImageInDarkMode??!1),vt=!!(t.transparentImageBackground??!1),qe=!!(t.hasBackgroundTexture??!1),Tt=ee({viewportWidthPx:g,marginLeftPx:M,marginRightPx:R,twoColumnOnWide:Ve});s.style.setProperty("--bf-bg",_e),s.style.setProperty("--bf-fg",He),s.style.setProperty("--bf-link",Fe),s.style.setProperty("--bf-font-family",We),s.style.setProperty("--bf-font-size",`${nt}px`),s.style.setProperty("--bf-font-weight",String(Re)),s.style.setProperty("--bf-line-height",String(Ie)),s.style.setProperty("--bf-para-gap",`${Oe}em`),s.style.setProperty("--bf-letter-spacing",`${$e}em`),s.style.setProperty("--bf-margin-h",`${P}px`),s.style.setProperty("--bf-margin-v",`${I}px`),s.style.setProperty("--bf-text-align",Dt?Ft:"start");let St=r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL",Ge=r==="PROTO_B_CONTROLLED_LAYOUT";a.style.transform="",y&&(y.style.height=""),A="";let Ue=Mt?`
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
      }`:"",qt=St?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(g)}px !important;
        height: ${Math.round(S)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(S)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(S)}px !important;
        padding: ${k}px ${R}px ${O}px ${M}px !important;
        column-width: ${Tt.columnWidthPx}px !important;
        column-gap: ${Tt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Ge?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(g)}px !important;
        height: ${Math.round(S)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${k}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(S)-k-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${R}px 0 ${M}px !important;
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
        padding: ${k}px ${R}px ${O}px ${M}px !important;
        overflow-x: hidden;
      }`,Ye=Math.max(160,Math.floor(S)-k-O-24),Et=St?`${Tt.contentMaxWidthPx}px`:"100%",Gt=qe?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",lt=zt?"":"font-family: var(--bf-font-family) !important;",st=Dt?"text-align: var(--bf-text-align) !important;":"",Je=_t?"font-style: italic !important;":"font-style: normal !important;",Ut=_t?"font-style: italic !important;":"",Yt=Ht?"text-decoration: underline !important;":"text-decoration: none;",Jt=me(Ae,ot),gt=ue(Be),Ke=De?"#bf-reader-content p { text-indent: 1.6em !important; }":"",je=ze?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Xe=Math.abs(Q-X)>.03?`font-size: ${(Q/X*100).toFixed(2)}%;`:"",Ze=Ne?`
      html {
        ${Xe}
      }
      html, body {
        ${Gt}
        color: var(--bf-fg);
        ${gt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Vt?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${qt}
      #bf-reader-content {
        ${gt}
        ${st}
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${st}
        text-wrap: balance;
      }
      ${Jt}
      `:`
      html, body {
        ${Gt}
        color: var(--bf-fg);
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${gt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Vt?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${qt}
      #bf-reader-content {
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${gt}
        ${st}
        ${Yt}
      }
      #bf-reader-content p,
      #bf-reader-content div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"]),
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${st}
        ${Je}
        ${Yt}
      }
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]) {
        ${lt}
        ${Ut}
        ${Ht?"text-decoration: underline !important;":""}
      }
      #bf-reader-content p, #bf-reader-content blockquote {
        margin-bottom: var(--bf-para-gap) !important;
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${lt}
        ${st}
        ${Ut}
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
      ${Jt}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Ze}
      ${Ke}
      ${je}
      #bf-reader-content figure {
        max-width: ${Et} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Ye}px !important;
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
        max-width: ${Et} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Et} !important;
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
      ${Ue}
    `;let Kt=`${ot}:${Mt}`;Kt!==U&&(Ce(a,ot,Mt),U=Kt);let kt=t.glossaryJson||"[]",Pt=t.annotationsJson||"[]",jt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Xt=kt!==v,Zt=Xt||Pt!==B,Qe=Zt||jt!==tt;Xt&&(be(a,kt),v=kt),Zt&&(ye(a,Pt),B=Pt),Qe&&(we(a,!!t.bionicReading,!!t.highlightFirstWord),tt=jt);let Lt=`${ot}:${vt}:${Ct}`,Qt=vt||ot&&Ct;if(Lt!==Z&&(Qt||Rt)){Z=Lt,Rt=Qt;let tn=p;ie(a,{transparentImageBackground:vt,invertImageInDarkMode:Ct,isDarkTheme:ot},()=>{if(tn!==p)return;et(d,!1,N&&!H&&r==="VERTICAL_SCROLL")})}else Z=Lt;!St&&!t.scrollToEnd&&(e!==r||t.targetPage===0)&&window.scrollTo(0,0),ve(p),Te(a,p)}function ve(t){let o=document.fonts;!o||!o.ready||o.status==="loaded"||o.ready.then(()=>{if(t!==p)return;let e=N&&!H&&r==="VERTICAL_SCROLL";et(d,!e,e)}).catch(()=>{})}function Te(t,o){t.querySelectorAll("img").forEach(s=>{let a=s;if(a.complete||a.dataset.bfLoadBound==="1")return;a.dataset.bfLoadBound="1";let c=()=>{if(o!==p)return;et(d,!1,N&&!H&&r==="VERTICAL_SCROLL")};a.addEventListener("load",c,{once:!0}),a.addEventListener("error",c,{once:!0})})}let Se=new Set(["img","svg","table","figure","pre"]),Ot="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Ee(t){let o=[],e=t.querySelectorAll(Ot),s=t.getBoundingClientRect(),a=L??(L=document.createRange());for(let c=0;c<e.length;c++){let h=e[c],m=h.tagName.toLowerCase();if(Se.has(m)){let g=h.getBoundingClientRect();g.height>0&&o.push({top:g.top-s.top,bottom:g.bottom-s.top});continue}if((m==="blockquote"||m==="li")&&h.querySelector(Ot))continue;try{a.selectNodeContents(h);let g=a.getClientRects();if(g.length>0){for(let S=0;S<g.length;S++){let P=g[S];P.height>0&&P.width>0&&o.push({top:P.top-s.top,bottom:P.bottom-s.top})}continue}}catch{}let b=h.getBoundingClientRect();b.height>0&&o.push({top:b.top-s.top,bottom:b.bottom-s.top})}try{a.collapse(!0)}catch{}return o}function $t(t,o,e){let s=G(),a=Math.max(120,Math.floor(e)-$-F),c=o[t]??0,h=t+1<o.length?o[t+1]:c+a,m=Math.max(1,Math.min(a,h-c+2));y&&y.style.setProperty("height",`${m}px`,"important"),s.style.transform=`translate3d(0, -${c}px, 0)`}function et(t,o=!1,e=!1){let s=performance.now(),{vw:a,vh:c}=j(),h=G(),m=1,b=0,g=[];if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let R=Math.max(a,document.documentElement.scrollWidth,h.scrollWidth);m=ne(R,a),g=[],b=J(t??d,m),r==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:b*a,top:0,behavior:"auto"})}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let R=Math.max(120,Math.floor(c)-$-F);h.style.transform="";let k=Math.max(R,h.scrollHeight),O=Ee(h);g=te(O,R,k),m=Math.max(1,g.length),b=J(t??d,m),$t(b,g,c)}else{let R=Math.max(c,document.documentElement.scrollHeight,h.scrollHeight);if(g=[],m=Math.max(1,Math.ceil(R/c)),e){let k=Math.max(0,R-c);window.scrollTo({top:k,left:0,behavior:"auto"}),b=Math.max(0,m-1)}else if(typeof t=="number"&&t>0){let k=J(t,m),O=Math.max(0,R-c),W=k>=m-1?O:k*c;window.scrollTo({top:W,left:0,behavior:"auto"}),b=k}else b=J(Math.round((window.scrollY||0)/c),m)}let S=`${r}:${m}:${Math.round(a)}x${Math.round(c)}:${g.length}:${g[g.length-1]??0}`;if(o&&S===A&&!e)return;A=S,f+=1,u=m,d=b,T=g;let P=Math.round((performance.now()-s)*100)/100,I=h.querySelector("p")||h,M=window.getComputedStyle(I);q("layout",{mode:r,layoutVersion:f,pageCount:u,currentPage:d,viewportWidth:Math.round(a),viewportHeight:Math.round(c),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:T,measureMs:P,computedSample:{fontSizePx:Number.parseFloat(M.fontSize||"18")||18,lineHeightPx:Number.parseFloat(M.lineHeight||"27")||27,fontWeight:Number.parseInt(M.fontWeight||"400",10)||400}}),it()}function Nt(t){let o=[],e=t,s=G();for(;e&&e!==s&&e!==document.body&&e!==document.documentElement;){if(e.nodeType===Node.ELEMENT_NODE&&e.parentNode){let a=e,c=a.parentNode.children,h=0;for(let m=0;m<c.length;m++)if(c[m]===a){h=m;break}o.unshift(`${a.tagName.toLowerCase()}[${h}]`)}e=e.parentNode}return o.join("/")||"root"}function ke(){let t=G(),{vw:o,vh:e}=j(),s=Math.min(o-24,48),a=Math.min(e-24,z+28),c="",h="root",m,b=document.elementFromPoint(s,a);if(b&&t.contains(b))h=Nt(b),b.id&&(m=b.id),c=(b.textContent||"").trim();else{let M=t.querySelector("p, h1, h2, h3, li");M&&(h=Nt(M),M.id&&(m=M.id),c=(M.textContent||"").trim())}let g=c.replace(/\s+/g," ").trim(),S=g.slice(0,64),P=g.slice(64,96),I=u<=1?0:Math.min(1,Math.max(0,d/(u-1)));if(r==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-e);I=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:h,elementId:m,textOffset:0,quotePrefix:"",quoteExact:S,quoteSuffix:P,chapterProgress:I}}function it(){C=ke();let{vw:t,vh:o}=j();q("location",{anchor:C,progressInChapter:C.chapterProgress,pageHint:{index:d,pageCount:u,layoutVersion:f,viewportWidth:Math.round(t),viewportHeight:Math.round(o)}})}function dt(t){let{vw:o,vh:e}=j();if(d=J(t,u),r==="PROTO_A_JS_SCROLL"||r==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:d*o,top:0,behavior:"auto"});else if(r==="PROTO_B_CONTROLLED_LAYOUT")$t(d,T,e);else{let s=Math.max(0,document.documentElement.scrollHeight-e),a=d>=u-1?s:d*e;window.scrollTo({top:a,left:0,behavior:"auto"})}it()}function Pe(t){if(!t||t==="root")return null;let o=G(),e=t.split("/").filter(Boolean);for(let s of e){let a=s.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!a)return null;let c=Number.parseInt(a[2],10),h=o.children[c];if(!h)return null;o=h}return o}function Le(t){let o=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?Pe(t.elementPath):null);if(!o){typeof t.chapterProgress=="number"&&u>1&&dt(Math.round(t.chapterProgress*(u-1)));return}let{vw:e}=j();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let a=o.getBoundingClientRect().left+(window.scrollX||0),c=J(Math.floor(a/e),u);dt(c)}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let s=G();s.style.transform="";let a=s.getBoundingClientRect(),c=o.getBoundingClientRect().top-a.top,h=0;for(let m=0;m<T.length&&T[m]<=c+12;m++)h=m;dt(h)}else o.scrollIntoView({behavior:"auto",block:"start"})}function yt(t){try{let o=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!o||typeof o!="object"||oe(i,o.sessionId))return;switch(o.type){case"applyStyle":N=!!o.payload?.scrollToEnd,H=!1,It(o.payload||{}),et(o.payload?.targetPage,!1,N);break;case"measure":et(o.payload?.targetPage);break;case"goToPage":N=!1,dt(Number(o.payload?.index??0));break;case"goToEnd":{N=!0,H=!1;let{vh:e}=j(),s=Math.max(0,document.documentElement.scrollHeight-e);window.scrollTo({top:s,left:0,behavior:"auto"}),d=Math.max(0,u-1),it();break}case"goToAnchor":Le(o.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),q("selection",{active:!1,text:""});break}case"chapterEnter":{let e=G(),s=Math.max(120,Math.min(650,Number(o.payload?.durationMs??240))),a=o.payload?.forward===!1?"bfChapterEnterPrev":"bfChapterEnterNext";e.style.animation="none",e.offsetWidth,e.style.animation=`${a} ${s}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{q("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",yt),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",yt):window.BookFlowBridge.onmessage=yt),document.addEventListener("click",t=>{let o=t.target;if(!o)return;let e=o.closest("[data-bf-ann]");if(e){let g=e.getAttribute("data-bf-ann");if(g){q("annotationTapped",{id:g});return}}let s=o.closest("a[href]");if(!s)return;let a=s.getAttribute("href")||"";if(!a.startsWith("#"))return;let c=a.slice(1);if(!c)return;let h=(s.getAttribute("epub:type")||s.getAttribute("role")||"").toLowerCase(),m=(s.textContent||"").trim();if(h.includes("noteref")||h.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(m)||/(?:fn|note|footnote|endnote)/i.test(c)){let g=document.getElementById(c);if(g){t.preventDefault(),t.stopPropagation();let P=((g.closest("aside, li, p, div")||g).textContent||"").trim().slice(0,1200);q("footnoteTapped",{href:a,label:m||"Footnote",inlineHtml:P})}}}),window.addEventListener("touchstart",()=>{H=!0,N=!1},{passive:!0});let ft=null;window.addEventListener("scroll",()=>{ft!==null&&window.clearTimeout(ft),ft=window.setTimeout(()=>{ft=null;let{vw:t,vh:o}=j();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let e=J(Math.round((window.scrollX||0)/t),u);e!==d&&(d=e,it())}else if(r==="VERTICAL_SCROLL"){let e=J(Math.round((window.scrollY||0)/o),u);e!==d&&(d=e),it()}},120)},{passive:!0});let ht=null;window.addEventListener("resize",()=>{ht!==null&&window.clearTimeout(ht),ht=window.setTimeout(()=>{ht=null,_=null,V&&It(V),et(d,!0)},80)},{passive:!0});let wt=null;document.addEventListener("selectionchange",()=>{wt!==null&&window.clearTimeout(wt),wt=window.setTimeout(()=>{let t=window.getSelection(),o=t?t.toString().trim():"";if(!o||!t||t.rangeCount===0){q("selection",{active:!1,text:""});return}let e=t.getRangeAt(0).getBoundingClientRect();q("selection",{active:!0,text:o.slice(0,1200),rect:{left:e.left,top:e.top,right:e.right,bottom:e.bottom}})},90)});function Wt(){G(),he(),q("ready",{schema:l})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",Wt,{once:!0}):Wt()})();})();
