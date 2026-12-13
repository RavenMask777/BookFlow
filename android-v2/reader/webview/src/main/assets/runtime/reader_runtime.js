(()=>{function Rt(o,m,u){let i=Math.max(1,Math.floor(m)),x=Math.max(i,Math.ceil(u));if(o.length===0){let y=[0];for(let f=i;f<x;f+=i)y.push(f);return y}let p=!0,r=[],s=-1/0,M=-1/0;for(let y=0;y<o.length;y++){let f=o[y];if(!Number.isFinite(f.top)||!Number.isFinite(f.bottom))continue;let w=f.top<0?0:f.top,L=f.bottom;L<=w||((w<s||w===s&&L<M)&&(p=!1),s=w,M=L,r.push(w===f.top?f:{top:w,bottom:L}))}p||r.sort((y,f)=>y.top-f.top||y.bottom-f.bottom);let C=[0],T=0;for(let y=0;y<r.length;y++){let f=r[y];if(!(f.bottom<=T))for(;f.bottom>T+i;){let w=f.top>T+4?Math.floor(f.top):T+i;if(w<=T||w>=x)break;C.push(w),T=w}}for(;C[C.length-1]+i<x-2;)C.push(C[C.length-1]+i);return C}function St(o){let m=Math.max(120,Math.floor(o.viewportWidthPx)),u=Math.max(0,Math.floor(o.marginLeftPx)),i=Math.max(0,Math.floor(o.marginRightPx));if(o.twoColumnOnWide&&m>=700){let p=Math.max(16,u+i),r=Math.max(120,Math.floor((m-u-i-p)/2));return{columnsPerViewport:2,columnWidthPx:r,columnGapPx:p,contentMaxWidthPx:r}}let x=Math.max(120,m-u-i);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:u+i,contentMaxWidthPx:x}}function Pt(o,m){let u=Math.max(1,m),x=(Math.max(u,o)-2)/u;return Math.max(1,Math.ceil(x))}function z(o,m){if(!Number.isFinite(o))return 0;let u=Math.max(0,m-1);return Math.min(u,Math.max(0,Math.round(o)))}function At(o,m){return!o||!m?!0:o!==m}function xe(o,m,u){if(m<4||u<4||o.length<m*u*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let i=0,x=0,p=0,r=0,s=0,M=Math.max(1,Math.floor(m/64)),C=Math.max(1,Math.floor(u/64)),T=Math.max(2,Math.floor(m*.04)),y=Math.max(2,Math.floor(u*.04));for(let W=0;W<u;W+=C)for(let D=0;D<m;D+=M){let V=(W*m+D)*4,O=o[V],N=o[V+1],q=o[V+2];if(o[V+3]<20)continue;let A=Math.max(O,N,q),G=Math.min(O,N,q),I=A===0?0:(A-G)/A,Y=.2126*O+.7152*N+.0722*q;s++,I>.22&&Y>45&&Y<225&&r++,(D<T||D>=m-T||W<y||W>=u-y)&&(i++,Y>=218&&(I<=.16||A-G<=16)?x++:Y<=36&&(I<=.25||A-G<=18)&&p++)}if(i===0||s===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let f=x/i,w=p/i,L=r/s,P=f>=.78&&L<.35,Q=w>=.78&&L<.35;return{isTextLikeLightBg:P,isTextLikeDarkBg:Q,borderWhiteRatio:f,borderDarkRatio:w}}function ye(o,m){let u=new Uint8ClampedArray(o.length);for(let i=0;i<o.length;i+=4){let x=o[i],p=o[i+1],r=o[i+2],s=o[i+3];if(s===0){u[i]=0,u[i+1]=0,u[i+2]=0,u[i+3]=0;continue}let M=Math.max(x,p,r),C=Math.min(x,p,r),T=M-C,y=.2126*x+.7152*p+.0722*r;if(m.sourceBgMode==="light"){let f=Math.max(255-x,255-p,255-r),w=s;if(m.transparentBg){if(f<=22&&T<=22)w=0;else if(f<85&&T<40){let L=(f-22)/63;w=Math.round(s*Math.min(1,Math.max(0,L)))}}if(m.targetDarkBg&&w>0)if(T<32){let L=Math.min(1,Math.max(0,(235-y)/215)),P=Math.round(135+L*106);x=P,p=P+2,r=Math.min(255,P+6)}else y<90&&(x=Math.min(255,Math.round(x*1.28+18)),p=Math.min(255,Math.round(p*1.28)),r=Math.min(255,Math.round(r*1.28)));u[i]=x,u[i+1]=p,u[i+2]=r,u[i+3]=w}else{let f=Math.max(x,p,r),w=s;if(m.transparentBg){if(f<=24&&T<=22)w=0;else if(f<80&&T<38){let L=(f-24)/56;w=Math.round(s*Math.min(1,Math.max(0,L)))}}if(!m.targetDarkBg&&w>0&&T<32){let L=Math.min(1,Math.max(0,(y-20)/215)),P=Math.round(110-L*88);x=P,p=P,r=P}u[i]=x,u[i+1]=p,u[i+2]=r,u[i+3]=w}}return u}var we=24,Bt=12*1024*1024,$=new Map,j=0;function Me(o,m){let u=$.get(o);if(u!==void 0&&(j=Math.max(0,j-u.length),$.delete(o)),!(m.length>Bt)){for(;$.size>=we||j+m.length>Bt&&$.size>0;){let i=$.keys().next().value;if(i===void 0)break;let x=$.get(i)||"";$.delete(i),j=Math.max(0,j-x.length)}$.set(o,m),j+=m.length}}function Te(o){let m=2166136261;for(let u=0;u<o.length;u++)m^=o.charCodeAt(u),m=Math.imul(m,16777619);return(m>>>0).toString(36)}function ve(o,m){return`${m.isDarkTheme?"D":"L"}_${m.transparentImageBackground?"T":"0"}_${m.invertImageInDarkMode?"I":"0"}_${Te(o)}_${o.length}`}function It(o){return o?/^data:image\/svg\+xml/i.test(o)||/\.svg(?:[?#].*)?$/i.test(o):!0}async function Ce(o,m){if(!o||!m.transparentImageBackground&&!(m.isDarkTheme&&m.invertImageInDarkMode))return{src:o,mode:"original"};if(It(o))return{src:o,mode:"original"};let u=ve(o,m),i=$.get(u);if(i!==void 0)return $.delete(u),$.set(u,i),{src:i,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:o,mode:"original"};try{let x=await new Promise((y,f)=>{let w=new Image;/^https?:/i.test(o)&&(w.crossOrigin="anonymous"),w.onload=()=>y(w),w.onerror=()=>f(new Error("Image load error")),w.src=o}),p=x.naturalWidth,r=x.naturalHeight;if(p<8||r<8||p>2400||r>2400||p*r>4e6)return{src:o,mode:"original"};let s=document.createElement("canvas");s.width=p,s.height=r;let M=s.getContext("2d",{willReadFrequently:!0});if(!M)return{src:o,mode:"original"};M.drawImage(x,0,0);let C=M.getImageData(0,0,p,r),T=xe(C.data,p,r);if(m.transparentImageBackground&&(T.isTextLikeLightBg||T.isTextLikeDarkBg)){let y=ye(C.data,{targetDarkBg:m.isDarkTheme,transparentBg:!0,sourceBgMode:T.isTextLikeLightBg?"light":"dark"});C.data.set(y),M.putImageData(C,0,0);let f=s.toDataURL("image/png");return Me(u,f),{src:f,mode:"transparent-text"}}return m.isDarkTheme&&m.invertImageInDarkMode?{src:o,mode:"css-invert"}:{src:o,mode:"original"}}catch{return{src:o,mode:"original"}}}var lt=0;function Ot(o,m,u){lt+=1;let i=lt,x=Array.from(o.querySelectorAll("img"));if(x.length===0)return;let p=m.transparentImageBackground||m.isDarkTheme&&m.invertImageInDarkMode,r=0;for(let s of x){if(s.getAttribute("data-bf-cover")==="true"||s.closest(".bf-cover-page")){s.removeAttribute("data-bf-invert"),s.removeAttribute("data-bf-processed");continue}let M=s.getAttribute("data-bf-orig-src")||s.getAttribute("src")||"";if(!M)continue;if(s.hasAttribute("data-bf-orig-src")||s.setAttribute("data-bf-orig-src",M),!p||It(M)){s.getAttribute("src")!==M&&s.setAttribute("src",M),s.removeAttribute("data-bf-invert"),s.removeAttribute("data-bf-processed");continue}let C=s.dataset.bfResolvedUrl||s.currentSrc||s.src||M;C&&!C.startsWith("data:image/png")&&(s.dataset.bfResolvedUrl=C);let T=s.dataset.bfResolvedUrl||M;r+=1,Ce(T,m).then(y=>{i!==lt||!o.contains(s)||(y.mode==="transparent-text"?(s.removeAttribute("data-bf-invert"),s.setAttribute("data-bf-processed","transparent"),s.setAttribute("src",y.src)):y.mode==="css-invert"?(s.removeAttribute("data-bf-processed"),s.getAttribute("src")!==M&&s.setAttribute("src",M),s.setAttribute("data-bf-invert","true")):(s.removeAttribute("data-bf-invert"),s.removeAttribute("data-bf-processed"),s.getAttribute("src")!==M&&s.setAttribute("src",M)))}).finally(()=>{r-=1,r===0&&i===lt&&u&&u()})}}function Ee(o){return o.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function st(o){return!!o&&/[\p{L}\p{N}_]/u.test(o)}function _t(o,m){if(!o||!Array.isArray(m)||m.length===0)return[{text:o,ruleId:null,originalText:null}];let u=m.map((r,s)=>({rule:r,index:s})).filter(({rule:r})=>!!(r&&r.enabled!==!1&&r.originalTerm&&r.originalTerm.length>0)).sort((r,s)=>{let M=s.rule.originalTerm.length-r.rule.originalTerm.length;return M!==0?M:r.index-s.index});if(u.length===0)return[{text:o,ruleId:null,originalText:null}];let i=u.map(({rule:r})=>({rule:r,wholeWord:r.wholeWord!==!1,startsWord:st(r.originalTerm[0]),endsWord:st(r.originalTerm[r.originalTerm.length-1]),regex:new RegExp(Ee(r.originalTerm),r.caseSensitive?"g":"gi")})),x=[],p=0;for(;p<o.length;){let r=-1,s=-1,M=null,C="";for(let T of i){T.regex.lastIndex=p;let y=T.regex.exec(o);for(;y;){let f=y.index,w=f+y[0].length;if(T.wholeWord){let L=!T.startsWord||f===0||!st(o[f-1]),P=!T.endsWord||w>=o.length||!st(o[w]);if(!L||!P){T.regex.lastIndex=f+1,y=T.regex.exec(o);continue}}(r===-1||f<r||f===r&&w-f>s-r)&&(r=f,s=w,M=T.rule,C=y[0]);break}}if(M===null||r===-1){x.push({text:o.slice(p),ruleId:null,originalText:null});break}r>p&&x.push({text:o.slice(p,r),ruleId:null,originalText:null}),x.push({text:M.replacementTerm??"",ruleId:M.id,originalText:C}),p=Math.max(s,r+1)}return x.length>0?x:[{text:o,ruleId:null,originalText:null}]}function $t(o,m){let u=Math.max(10,Math.min(36,Number.isFinite(o)?o:18)),i=Math.max(.7,Math.min(2,Number.isFinite(m)?m:1));return Math.round(u*i*10)/10}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let m=1,u=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",i="VERTICAL_SCROLL",x=0,p=0,r=0,s=1,M=[0],C=null,T=null,y=null,f=null,w=null,L=null,P="",Q=24,W=24,D=24,V=null,O=!1,N=!1,q=[];function F(){let t=window.visualViewport,e=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(e?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,l=(e?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,l)}}function A(t,e){try{let n=JSON.stringify({schema:m,sessionId:u,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function G(){if(q.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(e=>{let n=e;n.tagName.toLowerCase()==="style"&&q.push({el:n,text:n.textContent||""})})}function I(){if(f&&document.body.contains(f))return y=document.getElementById("bf-page-frame"),f;let t=document.getElementById("bf-reader-content");if(t)return f=t,t.classList.add("bookflow-reader-prose"),y=document.getElementById("bf-page-frame"),t;let e=document.createElement("div");e.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return e.appendChild(n),document.body.appendChild(e),y=e,f=n,G(),n}function Y(){if(C&&C.parentNode)return C;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),C=t,t}function bt(){if(T&&T.parentNode)return T;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),T=t,t}function tt(t,e){t.querySelectorAll(`span[${e}]`).forEach(l=>{let c=l.parentNode;if(c){if(e==="data-bf-glossary"){let a=l.getAttribute("data-bf-orig");if(a!==null){c.replaceChild(document.createTextNode(a),l);return}}for(;l.firstChild;)c.insertBefore(l.firstChild,l);c.removeChild(l)}}),t.normalize()}function xt(t,e){let n=[],l=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),c=l.nextNode();for(;c;){let a=c.parentElement;a&&c.nodeValue&&c.nodeValue.trim().length>0&&!a.closest(e)&&n.push(c),c=l.nextNode()}return n}function Nt(t,e){if(tt(t,"data-bf-glossary"),!e||e==="[]")return;let n=[];try{let a=JSON.parse(e);Array.isArray(a)&&(n=a)}catch{return}let l=n.filter(a=>a&&a.enabled!==!1&&a.originalTerm&&a.originalTerm.length>0);if(l.length===0)return;let c=xt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let a of c){let g=a.nodeValue||"",d=_t(g,l);if(!d.some(b=>b.ruleId!==null))continue;let h=a.parentNode;if(!h)continue;let k=document.createDocumentFragment();for(let b of d)if(b.ruleId===null)b.text&&k.appendChild(document.createTextNode(b.text));else{let R=document.createElement("span");R.setAttribute("data-bf-glossary",b.ruleId),R.setAttribute("data-bf-orig",b.originalText??""),R.className="bf-glossary-term",R.textContent=b.text,k.appendChild(R)}h.replaceChild(k,a)}}function Ht(t,e){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${e})`;let l=parseInt(n.slice(0,2),16),c=parseInt(n.slice(2,4),16),a=parseInt(n.slice(4,6),16);return`rgba(${l}, ${c}, ${a}, ${e})`}function Wt(t,e){if(tt(t,"data-bf-ann"),!e||e==="[]")return;let n=[];try{let l=JSON.parse(e);Array.isArray(l)&&(n=l)}catch{return}if(n.length!==0)for(let l of n){let c=(l.quoteExact||"").trim();if(!c)continue;let a=xt(t,"script, style, [data-bf-ann]");for(let g of a){let d=g.nodeValue||"",v=d.indexOf(c);if(v===-1)continue;let h=g.parentNode;if(!h)break;let k=document.createDocumentFragment();v>0&&k.appendChild(document.createTextNode(d.slice(0,v)));let b=document.createElement("span");b.setAttribute("data-bf-ann",l.id),b.className=`bf-ann bf-ann-${l.style||"fill"}`,l.style==="underline"?(b.style.borderBottom=`2px solid ${l.colorHex||"#F59E0B"}`,b.style.paddingBottom="1px"):l.style==="strike"?(b.style.textDecoration="line-through",b.style.textDecorationColor=l.colorHex||"#F59E0B",b.style.textDecorationThickness="2px"):l.style==="wavy"?(b.style.textDecoration="underline wavy",b.style.textDecorationColor=l.colorHex||"#F59E0B"):(b.style.backgroundColor=Ht(l.colorHex||"#FACC15",.34),b.style.borderRadius="3px",b.style.padding="0 1px"),l.note&&l.note.trim().length>0&&b.setAttribute("data-bf-has-note","1"),b.textContent=d.slice(v,v+c.length),k.appendChild(b),v+c.length<d.length&&k.appendChild(document.createTextNode(d.slice(v+c.length))),h.replaceChild(k,g);break}}}function Dt(t,e,n){if(tt(t,"data-bf-bionic"),tt(t,"data-bf-firstword"),!e&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(c=>{let a=document.createTreeWalker(c,NodeFilter.SHOW_TEXT),g=[],d=a.nextNode();for(;d;){let h=d.parentElement;h&&d.nodeValue&&d.nodeValue.trim()&&!h.closest('pre, code, script, style, a[role="doc-noteref"]')&&g.push(d),d=a.nextNode()}let v=!1;for(let h of g){let k=h.nodeValue||"",b=h.parentNode;if(!b)continue;let R=k.split(/(\s+)/),E=document.createDocumentFragment(),B=!1;for(let S of R){if(!S||/^\s+$/.test(S)){E.appendChild(document.createTextNode(S));continue}let H=S.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!v&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(S)){v=!0,B=!0;let _=document.createElement("span");_.setAttribute("data-bf-firstword","1"),_.style.fontWeight="700",_.style.color="var(--bf-link)",_.textContent=S,E.appendChild(_);continue}if(e&&H){B=!0;let _=H[1],J=H[2],dt=H[3],rt=J.length<=3?1:Math.ceil(J.length*.48);_&&E.appendChild(document.createTextNode(_));let X=document.createElement("span");X.setAttribute("data-bf-bionic","1"),X.style.fontWeight="700",X.textContent=J.slice(0,rt),E.appendChild(X),E.appendChild(document.createTextNode(J.slice(rt)+dt));continue}E.appendChild(document.createTextNode(S))}B&&b.replaceChild(E,h)}})}function Ft(t){G();for(let n of q)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function zt(t,e,n){t.querySelectorAll("[style]").forEach(c=>{let a=c;if(a.hasAttribute("data-bf-ann")||a.hasAttribute("data-bf-bionic")||a.hasAttribute("data-bf-firstword"))return;if(n)a.style.removeProperty("color"),a.style.removeProperty("background-color");else if(e){let d=(a.style.color||"").trim().toLowerCase();(d==="black"||d==="#000"||d==="#000000"||d.startsWith("rgb(0,"))&&a.style.removeProperty("color")}let g=(a.style.fontSize||"").trim().toLowerCase();(g==="0"||g==="0px"||g==="0pt"||g==="0em")&&a.style.removeProperty("font-size"),(a.style.position==="fixed"||a.style.position==="absolute")&&(a.style.position="static")})}function yt(t){V={...t},p+=1,t.mode&&(i=t.mode);let e=document.documentElement,n=I(),l=Y(),c=bt();c.textContent=t.customFontsCss||"";let a=!!(t.usePublisherStyles??!0);Ft(a);let{vw:g,vh:d}=F(),v=Math.max(4,Number(t.marginHorizontalPx??24)),h=Math.max(4,Number(t.marginVerticalPx??24)),k=Math.max(4,Number(t.marginLeftPx??v)),b=Math.max(4,Number(t.marginRightPx??v)),R=Math.max(4,Number(t.marginTopPx??h)),E=Math.max(4,Number(t.marginBottomPx??h));Q=Math.round((R+E)/2),W=R,D=E;let B=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),S=Math.max(.7,Math.min(2,Number(t.fontScale??1))),H=$t(B,S),_=Math.max(300,Math.min(800,Number(t.fontWeight??400))),J=!!(t.fontItalic??!1),dt=!!(t.fontUnderline??!1),rt=!!(t.textShadow??!1),X=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),jt=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),Kt=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Ct=t.textAlign||"epub-default",Et=Ct!=="epub-default",Zt=!!t.isEpubDefault,Qt=t.fontFamilyCss||"Literata, Georgia, serif",te=t.backgroundColor||"#F7F3EA",ee=t.textColor||"#231F1A",ne=t.linkColor||"#1D4ED8",kt=!!(t.isDarkTheme??!1),Lt=!!(t.overridePublisherColors??!0),oe=!!(t.hyphenation??!1),re=!!(t.indentFirstLine??!1),ae=!!(t.trimBlankLines??!1),ie=!!(t.twoColumnOnWide??!1),le=!!(t.invertImageInDarkMode??!1),se=!!(t.transparentImageBackground??!1),ce=!!(t.hasBackgroundTexture??!1),ut=St({viewportWidthPx:g,marginLeftPx:k,marginRightPx:b,twoColumnOnWide:ie});e.style.setProperty("--bf-bg",te),e.style.setProperty("--bf-fg",ee),e.style.setProperty("--bf-link",ne),e.style.setProperty("--bf-font-family",Qt),e.style.setProperty("--bf-font-size",`${H}px`),e.style.setProperty("--bf-font-weight",String(_)),e.style.setProperty("--bf-line-height",String(X)),e.style.setProperty("--bf-para-gap",`${jt}em`),e.style.setProperty("--bf-letter-spacing",`${Kt}em`),e.style.setProperty("--bf-margin-h",`${v}px`),e.style.setProperty("--bf-margin-v",`${h}px`),e.style.setProperty("--bf-text-align",Et?Ct:"start");let ft=i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL",me=i==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",y&&(y.style.height=""),P="";let de=Lt?`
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
      }`:"",ue=ft?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(g)}px !important;
        height: ${Math.round(d)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(d)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(d)}px !important;
        padding: ${R}px ${b}px ${E}px ${k}px !important;
        column-width: ${ut.columnWidthPx}px !important;
        column-gap: ${ut.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:me?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(g)}px !important;
        height: ${Math.round(d)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${R}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(d)-R-E)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${b}px 0 ${k}px !important;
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
        padding: ${R}px ${b}px ${E}px ${k}px !important;
        overflow-x: hidden;
      }`,fe=Math.max(160,Math.floor(d)-R-E-24),gt=ft?`${ut.contentMaxWidthPx}px`:"100%",ge=ce?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",Z=Zt?"":"font-family: var(--bf-font-family) !important;",pt=Et?"text-align: var(--bf-text-align) !important;":"",at=J?"font-style: italic !important;":"",ht=dt?"text-decoration: underline !important;":"",it=rt?"text-shadow: 0 1px 2px rgba(0, 0, 0, 0.35) !important;":"",pe=re?"#bf-reader-content p { text-indent: 1.6em !important; }":"",he=ae?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"";l.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      html, body {
        ${ge}
        color: var(--bf-fg);
        ${Z}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${oe?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${ue}
      #bf-reader-content {
        ${Z}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${pt}
        ${at}
        ${ht}
        ${it}
      }
      #bf-reader-content p,
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${Z}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${pt}
        ${at}
        ${ht}
        ${it}
      }
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]) {
        ${Z}
        ${at}
        ${ht}
        ${it}
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${Z}
        ${pt}
        ${at}
        ${it}
        text-wrap: balance;
      }
      #bf-reader-content p, #bf-reader-content blockquote {
        margin-bottom: var(--bf-para-gap) !important;
      }
      #bf-reader-content h1 {
        font-size: calc(var(--bf-font-size) * 1.45);
        line-height: 1.24;
        font-weight: 700;
        margin: 0.55em 0 0.35em;
      }
      #bf-reader-content h2 {
        font-size: calc(var(--bf-font-size) * 1.26);
        line-height: 1.28;
        font-weight: 700;
        margin: 0.5em 0 0.32em;
      }
      #bf-reader-content h3 {
        font-size: calc(var(--bf-font-size) * 1.14);
        line-height: 1.32;
        font-weight: 600;
        margin: 0.42em 0 0.28em;
      }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        font-size: calc(var(--bf-font-size) * 1.04);
        line-height: 1.36;
        font-weight: 600;
        margin: 0.32em 0 0.22em;
      }
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        font-size: 0.78em;
        line-height: 1;
      }
      ${pe}
      ${he}
      #bf-reader-content figure {
        max-width: ${gt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${fe}px !important;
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
        max-width: ${gt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${gt} !important;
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
      ${de}
    `,zt(n,kt,Lt),Nt(n,t.glossaryJson),Wt(n,t.annotationsJson),Dt(n,!!t.bionicReading,!!t.highlightFirstWord);let be=p;Ot(n,{transparentImageBackground:se,invertImageInDarkMode:le,isDarkTheme:kt},()=>{if(be!==p)return;U(r,!1,O&&!N&&i==="VERTICAL_SCROLL")}),!ft&&!t.scrollToEnd&&window.scrollTo(0,0),Vt(p),qt(n,p)}function Vt(t){let e=document.fonts;!e||!e.ready||e.status==="loaded"||e.ready.then(()=>{if(t!==p)return;let n=O&&!N&&i==="VERTICAL_SCROLL";U(r,!n,n)}).catch(()=>{})}function qt(t,e){t.querySelectorAll("img").forEach(l=>{let c=l;if(c.complete||c.dataset.bfLoadBound==="1")return;c.dataset.bfLoadBound="1";let a=()=>{if(e!==p)return;U(r,!1,O&&!N&&i==="VERTICAL_SCROLL")};c.addEventListener("load",a,{once:!0}),c.addEventListener("error",a,{once:!0})})}let Gt=new Set(["img","svg","table","figure","pre"]),wt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Yt(t){let e=[],n=t.querySelectorAll(wt),l=t.getBoundingClientRect(),c=L??(L=document.createRange());for(let a=0;a<n.length;a++){let g=n[a],d=g.tagName.toLowerCase();if(Gt.has(d)){let h=g.getBoundingClientRect();h.height>0&&e.push({top:h.top-l.top,bottom:h.bottom-l.top});continue}if((d==="blockquote"||d==="li")&&g.querySelector(wt))continue;try{c.selectNodeContents(g);let h=c.getClientRects();if(h.length>0){for(let k=0;k<h.length;k++){let b=h[k];b.height>0&&b.width>0&&e.push({top:b.top-l.top,bottom:b.bottom-l.top})}continue}}catch{}let v=g.getBoundingClientRect();v.height>0&&e.push({top:v.top-l.top,bottom:v.bottom-l.top})}try{c.collapse(!0)}catch{}return e}function Mt(t,e,n){let l=I(),c=Math.max(120,Math.floor(n)-W-D),a=e[t]??0,g=t+1<e.length?e[t+1]:a+c,d=Math.max(1,Math.min(c,g-a+2));y&&y.style.setProperty("height",`${d}px`,"important"),l.style.transform=`translate3d(0, -${a}px, 0)`}function U(t,e=!1,n=!1){let l=performance.now(),{vw:c,vh:a}=F(),g=I(),d=1,v=0,h=[];if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let B=Math.max(c,document.documentElement.scrollWidth,g.scrollWidth);d=Pt(B,c),h=[],v=z(t??r,d),i==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:v*c,top:0,behavior:"auto"})}else if(i==="PROTO_B_CONTROLLED_LAYOUT"){let B=Math.max(120,Math.floor(a)-W-D);g.style.transform="";let S=Math.max(B,g.scrollHeight),H=Yt(g);h=Rt(H,B,S),d=Math.max(1,h.length),v=z(t??r,d),Mt(v,h,a)}else{let B=Math.max(a,document.documentElement.scrollHeight,g.scrollHeight);if(h=[],d=Math.max(1,Math.ceil(B/a)),n){let S=Math.max(0,B-a);window.scrollTo({top:S,left:0,behavior:"auto"}),v=Math.max(0,d-1)}else if(typeof t=="number"&&t>0){let S=z(t,d),H=Math.max(0,B-a),_=S>=d-1?H:S*a;window.scrollTo({top:_,left:0,behavior:"auto"}),v=S}else v=z(Math.round((window.scrollY||0)/a),d)}let k=`${i}:${d}:${Math.round(c)}x${Math.round(a)}:${h.length}:${h[h.length-1]??0}`;if(e&&k===P&&!n)return;P=k,x+=1,s=d,r=v,M=h;let b=Math.round((performance.now()-l)*100)/100,R=g.querySelector("p")||g,E=window.getComputedStyle(R);A("layout",{mode:i,layoutVersion:x,pageCount:s,currentPage:r,viewportWidth:Math.round(c),viewportHeight:Math.round(a),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:M,measureMs:b,computedSample:{fontSizePx:Number.parseFloat(E.fontSize||"18")||18,lineHeightPx:Number.parseFloat(E.lineHeight||"27")||27,fontWeight:Number.parseInt(E.fontWeight||"400",10)||400}}),K()}function Tt(t){let e=[],n=t,l=I();for(;n&&n!==l&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let c=n,a=c.parentNode.children,g=0;for(let d=0;d<a.length;d++)if(a[d]===c){g=d;break}e.unshift(`${c.tagName.toLowerCase()}[${g}]`)}n=n.parentNode}return e.join("/")||"root"}function Ut(){let t=I(),{vw:e,vh:n}=F(),l=Math.min(e-24,48),c=Math.min(n-24,Q+28),a="",g="root",d,v=document.elementFromPoint(l,c);if(v&&t.contains(v))g=Tt(v),v.id&&(d=v.id),a=(v.textContent||"").trim();else{let E=t.querySelector("p, h1, h2, h3, li");E&&(g=Tt(E),E.id&&(d=E.id),a=(E.textContent||"").trim())}let h=a.replace(/\s+/g," ").trim(),k=h.slice(0,64),b=h.slice(64,96),R=s<=1?0:Math.min(1,Math.max(0,r/(s-1)));if(i==="VERTICAL_SCROLL"){let E=Math.max(0,document.documentElement.scrollHeight-n);R=E<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/E))}return{elementPath:g,elementId:d,textOffset:0,quotePrefix:"",quoteExact:k,quoteSuffix:b,chapterProgress:R}}function K(){w=Ut();let{vw:t,vh:e}=F();A("location",{anchor:w,progressInChapter:w.chapterProgress,pageHint:{index:r,pageCount:s,layoutVersion:x,viewportWidth:Math.round(t),viewportHeight:Math.round(e)}})}function et(t){let{vw:e,vh:n}=F();if(r=z(t,s),i==="PROTO_A_JS_SCROLL"||i==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:r*e,top:0,behavior:"auto"});else if(i==="PROTO_B_CONTROLLED_LAYOUT")Mt(r,M,n);else{let l=Math.max(0,document.documentElement.scrollHeight-n),c=r>=s-1?l:r*n;window.scrollTo({top:c,left:0,behavior:"auto"})}K()}function Jt(t){if(!t||t==="root")return null;let e=I(),n=t.split("/").filter(Boolean);for(let l of n){let c=l.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!c)return null;let a=Number.parseInt(c[2],10),g=e.children[a];if(!g)return null;e=g}return e}function Xt(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?Jt(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&s>1&&et(Math.round(t.chapterProgress*(s-1)));return}let{vw:n}=F();if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let c=e.getBoundingClientRect().left+(window.scrollX||0),a=z(Math.floor(c/n),s);et(a)}else if(i==="PROTO_B_CONTROLLED_LAYOUT"){let l=I();l.style.transform="";let c=l.getBoundingClientRect(),a=e.getBoundingClientRect().top-c.top,g=0;for(let d=0;d<M.length&&M[d]<=a+12;d++)g=d;et(g)}else e.scrollIntoView({behavior:"auto",block:"start"})}function ct(t){try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||At(u,e.sessionId))return;switch(e.type){case"applyStyle":O=!!e.payload?.scrollToEnd,N=!1,yt(e.payload||{}),U(e.payload?.targetPage,!1,O);break;case"measure":U(e.payload?.targetPage);break;case"goToPage":O=!1,et(Number(e.payload?.index??0));break;case"goToEnd":{O=!0,N=!1;let{vh:n}=F(),l=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:l,left:0,behavior:"auto"}),r=Math.max(0,s-1),K();break}case"goToAnchor":Xt(e.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),A("selection",{active:!1,text:""});break}case"chapterEnter":{let n=I(),l=Math.max(120,Math.min(650,Number(e.payload?.durationMs??240))),c=e.payload?.forward===!1?"bfChapterEnterPrev":"bfChapterEnterNext";n.style.animation="none",n.offsetWidth,n.style.animation=`${c} ${l}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{A("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",ct),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",ct):window.BookFlowBridge.onmessage=ct),document.addEventListener("click",t=>{let e=t.target;if(!e)return;let n=e.closest("[data-bf-ann]");if(n){let h=n.getAttribute("data-bf-ann");if(h){A("annotationTapped",{id:h});return}}let l=e.closest("a[href]");if(!l)return;let c=l.getAttribute("href")||"";if(!c.startsWith("#"))return;let a=c.slice(1);if(!a)return;let g=(l.getAttribute("epub:type")||l.getAttribute("role")||"").toLowerCase(),d=(l.textContent||"").trim();if(g.includes("noteref")||g.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(d)||/(?:fn|note|footnote|endnote)/i.test(a)){let h=document.getElementById(a);if(h){t.preventDefault(),t.stopPropagation();let b=((h.closest("aside, li, p, div")||h).textContent||"").trim().slice(0,1200);A("footnoteTapped",{href:c,label:d||"Footnote",inlineHtml:b})}}}),window.addEventListener("touchstart",()=>{N=!0,O=!1},{passive:!0});let nt=null;window.addEventListener("scroll",()=>{nt!==null&&window.clearTimeout(nt),nt=window.setTimeout(()=>{nt=null;let{vw:t,vh:e}=F();if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let n=z(Math.round((window.scrollX||0)/t),s);n!==r&&(r=n,K())}else if(i==="VERTICAL_SCROLL"){let n=z(Math.round((window.scrollY||0)/e),s);n!==r&&(r=n),K()}},120)},{passive:!0});let ot=null;window.addEventListener("resize",()=>{ot!==null&&window.clearTimeout(ot),ot=window.setTimeout(()=>{ot=null,V&&yt(V),U(r,!0)},80)},{passive:!0});let mt=null;document.addEventListener("selectionchange",()=>{mt!==null&&window.clearTimeout(mt),mt=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){A("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();A("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function vt(){I(),A("ready",{schema:m})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",vt,{once:!0}):vt()})();})();
