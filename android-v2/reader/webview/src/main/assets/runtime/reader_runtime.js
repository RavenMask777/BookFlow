(()=>{function gt(x,w,C){let u=Math.max(1,Math.floor(w)),E=Math.max(u,Math.ceil(C));if(x.length===0){let b=[0];for(let h=u;h<E;h+=u)b.push(h);return b}let k=!0,p=[],y=-1/0,N=-1/0;for(let b=0;b<x.length;b++){let h=x[b];if(!Number.isFinite(h.top)||!Number.isFinite(h.bottom))continue;let M=h.top<0?0:h.top,$=h.bottom;$<=M||((M<y||M===y&&$<N)&&(k=!1),y=M,N=$,p.push(M===h.top?h:{top:M,bottom:$}))}k||p.sort((b,h)=>b.top-h.top||b.bottom-h.bottom);let T=[0],P=0;for(let b=0;b<p.length;b++){let h=p[b];if(!(h.bottom<=P))for(;h.bottom>P+u;){let M=h.top>P+4?Math.floor(h.top):P+u;if(M<=P||M>=E)break;T.push(M),P=M}}for(;T[T.length-1]+u<E-2;)T.push(T[T.length-1]+u);return T}function bt(x){let w=Math.max(120,Math.floor(x.viewportWidthPx)),C=Math.max(0,Math.floor(x.marginLeftPx)),u=Math.max(0,Math.floor(x.marginRightPx));if(x.twoColumnOnWide&&w>=700){let k=Math.max(16,C+u),p=Math.max(120,Math.floor((w-C-u-k)/2));return{columnsPerViewport:2,columnWidthPx:p,columnGapPx:k,contentMaxWidthPx:p}}let E=Math.max(120,w-C-u);return{columnsPerViewport:1,columnWidthPx:E,columnGapPx:C+u,contentMaxWidthPx:E}}function xt(x,w){let C=Math.max(1,w),E=(Math.max(C,x)-2)/C;return Math.max(1,Math.ceil(E))}function A(x,w){if(!Number.isFinite(x))return 0;let C=Math.max(0,w-1);return Math.min(C,Math.max(0,Math.round(x)))}function yt(x,w){return!x||!w?!0:x!==w}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let w=1,C=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",u="VERTICAL_SCROLL",E=0,k=0,p=0,y=1,N=[0],T=null,P=null,b=null,h=null,M=null,$=null,G="",at=24,U=24,j=24,X=null,K=[];function _(){let t=window.visualViewport,e=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(e?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(e?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function B(t,e){try{let n=JSON.stringify({schema:w,sessionId:C,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function it(){if(K.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(e=>{let n=e;n.tagName.toLowerCase()==="style"&&K.push({el:n,text:n.textContent||""})})}function O(){if(h&&document.body.contains(h))return b=document.getElementById("bf-page-frame"),h;let t=document.getElementById("bf-reader-content");if(t)return h=t,t.classList.add("bookflow-reader-prose"),b=document.getElementById("bf-page-frame"),t;let e=document.createElement("div");e.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return e.appendChild(n),document.body.appendChild(e),b=e,h=n,it(),n}function wt(){if(T&&T.parentNode)return T;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),T=t,t}function Mt(){if(P&&P.parentNode)return P;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),P=t,t}function z(t,e){t.querySelectorAll(`span[${e}]`).forEach(r=>{let a=r.parentNode;if(a){if(e==="data-bf-glossary"){let o=r.getAttribute("data-bf-orig");if(o!==null){a.replaceChild(document.createTextNode(o),r);return}}for(;r.firstChild;)a.insertBefore(r.firstChild,r);a.removeChild(r)}}),t.normalize()}function lt(t,e){let n=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),a=r.nextNode();for(;a;){let o=a.parentElement;o&&a.nodeValue&&a.nodeValue.trim().length>0&&!o.closest(e)&&n.push(a),a=r.nextNode()}return n}function Ct(t){return t.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function Et(t,e){if(z(t,"data-bf-glossary"),!e||e==="[]")return;let n=[];try{let o=JSON.parse(e);Array.isArray(o)&&(n=o)}catch{return}let r=n.filter(o=>o&&o.enabled!==!1&&o.originalTerm&&o.replacementTerm);if(r.length===0)return;let a=lt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let o of a){let l=o.nodeValue||"",i=null,s=-1,c=0;for(let d of r){let L=d.caseSensitive?"":"i",S=new RegExp(`\\b${Ct(d.originalTerm)}\\b`,L).exec(l);S&&(s===-1||S.index<s)&&(i=d,s=S.index,c=S[0].length)}if(!i||s<0)continue;let g=o.parentNode;if(!g)continue;let m=document.createDocumentFragment();s>0&&m.appendChild(document.createTextNode(l.slice(0,s)));let f=document.createElement("span");f.setAttribute("data-bf-glossary",i.id),f.setAttribute("data-bf-orig",l.slice(s,s+c)),f.className="bf-glossary-term",f.textContent=i.replacementTerm,m.appendChild(f),s+c<l.length&&m.appendChild(document.createTextNode(l.slice(s+c))),g.replaceChild(m,o)}}function Tt(t,e){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${e})`;let r=parseInt(n.slice(0,2),16),a=parseInt(n.slice(2,4),16),o=parseInt(n.slice(4,6),16);return`rgba(${r}, ${a}, ${o}, ${e})`}function vt(t,e){if(z(t,"data-bf-ann"),!e||e==="[]")return;let n=[];try{let r=JSON.parse(e);Array.isArray(r)&&(n=r)}catch{return}if(n.length!==0)for(let r of n){let a=(r.quoteExact||"").trim();if(!a)continue;let o=lt(t,"script, style, [data-bf-ann]");for(let l of o){let i=l.nodeValue||"",s=i.indexOf(a);if(s===-1)continue;let c=l.parentNode;if(!c)break;let g=document.createDocumentFragment();s>0&&g.appendChild(document.createTextNode(i.slice(0,s)));let m=document.createElement("span");m.setAttribute("data-bf-ann",r.id),m.className=`bf-ann bf-ann-${r.style||"fill"}`,r.style==="underline"?(m.style.borderBottom=`2px solid ${r.colorHex||"#F59E0B"}`,m.style.paddingBottom="1px"):r.style==="strike"?(m.style.textDecoration="line-through",m.style.textDecorationColor=r.colorHex||"#F59E0B",m.style.textDecorationThickness="2px"):r.style==="wavy"?(m.style.textDecoration="underline wavy",m.style.textDecorationColor=r.colorHex||"#F59E0B"):(m.style.backgroundColor=Tt(r.colorHex||"#FACC15",.34),m.style.borderRadius="3px",m.style.padding="0 1px"),r.note&&r.note.trim().length>0&&m.setAttribute("data-bf-has-note","1"),m.textContent=i.slice(s,s+a.length),g.appendChild(m),s+a.length<i.length&&g.appendChild(document.createTextNode(i.slice(s+a.length))),c.replaceChild(g,l);break}}}function Pt(t,e,n){if(z(t,"data-bf-bionic"),z(t,"data-bf-firstword"),!e&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(a=>{let o=document.createTreeWalker(a,NodeFilter.SHOW_TEXT),l=[],i=o.nextNode();for(;i;){let c=i.parentElement;c&&i.nodeValue&&i.nodeValue.trim()&&!c.closest('pre, code, script, style, a[role="doc-noteref"]')&&l.push(i),i=o.nextNode()}let s=!1;for(let c of l){let g=c.nodeValue||"",m=c.parentNode;if(!m)continue;let f=g.split(/(\s+)/),d=document.createDocumentFragment(),L=!1;for(let v of f){if(!v||/^\s+$/.test(v)){d.appendChild(document.createTextNode(v));continue}let S=v.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!s&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(v)){s=!0,L=!0;let R=document.createElement("span");R.setAttribute("data-bf-firstword","1"),R.style.fontWeight="700",R.style.color="var(--bf-link)",R.textContent=v,d.appendChild(R);continue}if(e&&S){L=!0;let R=S[1],H=S[2],tt=S[3],J=H.length<=3?1:Math.ceil(H.length*.48);R&&d.appendChild(document.createTextNode(R));let F=document.createElement("span");F.setAttribute("data-bf-bionic","1"),F.style.fontWeight="700",F.textContent=H.slice(0,J),d.appendChild(F),d.appendChild(document.createTextNode(H.slice(J)+tt));continue}d.appendChild(document.createTextNode(v))}L&&m.replaceChild(d,c)}})}function Lt(t){it();for(let n of K)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function St(t,e,n){t.querySelectorAll("[style]").forEach(a=>{let o=a;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))){if(n)o.style.removeProperty("color"),o.style.removeProperty("background-color"),o.style.removeProperty("font-size");else if(e){let l=(o.style.color||"").trim().toLowerCase();(l==="black"||l==="#000"||l==="#000000"||l.startsWith("rgb(0,"))&&o.style.removeProperty("color")}(o.style.position==="fixed"||o.style.position==="absolute")&&(o.style.position="static")}})}function st(t){X={...t},k+=1,t.mode&&(u=t.mode);let e=document.documentElement,n=O(),r=wt(),a=Mt();a.textContent=t.customFontsCss||"";let o=!!(t.usePublisherStyles??!0);Lt(o);let{vw:l,vh:i}=_(),s=Math.max(4,Number(t.marginHorizontalPx??24)),c=Math.max(4,Number(t.marginVerticalPx??24)),g=Math.max(4,Number(t.marginLeftPx??s)),m=Math.max(4,Number(t.marginRightPx??s)),f=Math.max(4,Number(t.marginTopPx??c)),d=Math.max(4,Number(t.marginBottomPx??c));at=Math.round((f+d)/2),U=f,j=d;let L=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),v=Math.max(.7,Math.min(2,Number(t.fontScale??1))),S=Math.round(L*v*10)/10,R=Math.max(300,Math.min(800,Number(t.fontWeight??400))),H=!!(t.fontItalic??!1),tt=!!(t.fontUnderline??!1),J=!!(t.textShadow??!1),F=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),_t=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),$t=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),ft=t.textAlign||"epub-default",pt=ft!=="epub-default",Ht=!!t.isEpubDefault,Ft=t.fontFamilyCss||"Literata, Georgia, serif",It=t.backgroundColor||"#F7F3EA",Wt=t.textColor||"#231F1A",zt=t.linkColor||"#1D4ED8",et=!!(t.isDarkTheme??!1),ht=!!(t.overridePublisherColors??!0),Vt=!!(t.hyphenation??!1),Dt=!!(t.indentFirstLine??!1),qt=!!(t.trimBlankLines??!1),Yt=!!(t.twoColumnOnWide??!1),Jt=!!(t.invertImageInDarkMode??!1)&&et,Gt=!!(t.transparentImageBackground??!1)&&!et,nt=bt({viewportWidthPx:l,marginLeftPx:g,marginRightPx:m,twoColumnOnWide:Yt});e.style.setProperty("--bf-bg",It),e.style.setProperty("--bf-fg",Wt),e.style.setProperty("--bf-link",zt),e.style.setProperty("--bf-font-family",Ft),e.style.setProperty("--bf-font-size",`${S}px`),e.style.setProperty("--bf-font-weight",String(R)),e.style.setProperty("--bf-line-height",String(F)),e.style.setProperty("--bf-para-gap",`${_t}em`),e.style.setProperty("--bf-letter-spacing",`${$t}em`),e.style.setProperty("--bf-margin-h",`${s}px`),e.style.setProperty("--bf-margin-v",`${c}px`),e.style.setProperty("--bf-text-align",pt?ft:"start");let ot=u==="PROTO_A_NATIVE_SCROLL"||u==="PROTO_A_JS_SCROLL",Ut=u==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",b&&(b.style.height=""),G="";let jt=ht?`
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
      }`:"",Xt=ot?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(l)}px !important;
        height: ${Math.round(i)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(i)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(i)}px !important;
        padding: ${f}px ${m}px ${d}px ${g}px !important;
        column-width: ${nt.columnWidthPx}px !important;
        column-gap: ${nt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Ut?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(l)}px !important;
        height: ${Math.round(i)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${f}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(i)-f-d)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${m}px 0 ${g}px !important;
        will-change: transform;
      }`:`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        height: auto !important;
        overflow-y: auto !important;
        overflow-x: hidden !important;
      }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${f}px ${m}px ${d}px ${g}px !important;
      }`,Kt=Math.max(160,Math.floor(i)-f-d-24),rt=ot?`${nt.contentMaxWidthPx}px`:"100%",I=Ht?"":"font-family: var(--bf-font-family) !important;",Zt=pt?"text-align: var(--bf-text-align) !important;":"",Qt=H?"font-style: italic !important;":"",te=tt?"text-decoration: underline !important;":"",ee=J?"text-shadow: 0 1px 2px rgba(0, 0, 0, 0.35) !important;":"",ne=Dt?"#bf-reader-content p { text-indent: 1.6em !important; }":"",oe=qt?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",re=Jt?"filter: invert(0.88) hue-rotate(180deg);":"",ae=Gt?"mix-blend-mode: multiply;":"";r.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        ${I}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Vt?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${Xt}
      #bf-reader-content,
      #bf-reader-content p,
      #bf-reader-content div:not(.bf-cover-page),
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]),
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${I}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${Zt}
        ${Qt}
        ${te}
        ${ee}
      }
      #bf-reader-content p, #bf-reader-content blockquote {
        margin-bottom: var(--bf-para-gap) !important;
      }
      #bf-reader-content h1 {
        ${I}
        font-size: calc(var(--bf-font-size) * 1.55) !important;
        line-height: 1.24 !important;
        font-weight: 700 !important;
        margin: 0.55em 0 0.4em !important;
      }
      #bf-reader-content h2 {
        ${I}
        font-size: calc(var(--bf-font-size) * 1.32) !important;
        line-height: 1.28 !important;
        font-weight: 700 !important;
        margin: 0.5em 0 0.35em !important;
      }
      #bf-reader-content h3 {
        ${I}
        font-size: calc(var(--bf-font-size) * 1.16) !important;
        line-height: 1.34 !important;
        font-weight: 600 !important;
        margin: 0.45em 0 0.3em !important;
      }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${I}
        font-size: calc(var(--bf-font-size) * 1.05) !important;
        line-height: 1.38 !important;
        font-weight: 600 !important;
        margin: 0.35em 0 0.25em !important;
      }
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        font-size: calc(var(--bf-font-size) * 0.78) !important;
        line-height: 1 !important;
      }
      ${ne}
      ${oe}
      #bf-reader-content figure {
        max-width: ${rt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Kt}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
        ${re}
        ${ae}
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace !important;
        font-size: calc(var(--bf-font-size) * 0.88) !important;
        max-width: ${rt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${rt} !important;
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
      ${jt}
    `,St(n,et,ht),Et(n,t.glossaryJson),vt(n,t.annotationsJson),Pt(n,!!t.bionicReading,!!t.highlightFirstWord),ot||window.scrollTo(0,0),Rt(k)}function Rt(t){let e=document.fonts;!e||!e.ready||e.status==="loaded"||e.ready.then(()=>{t===k&&V(p,!0)}).catch(()=>{})}let kt=new Set(["img","svg","table","figure","pre"]),ct="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Bt(t){let e=[],n=t.querySelectorAll(ct),r=t.getBoundingClientRect(),a=$??($=document.createRange());for(let o=0;o<n.length;o++){let l=n[o],i=l.tagName.toLowerCase();if(kt.has(i)){let c=l.getBoundingClientRect();c.height>0&&e.push({top:c.top-r.top,bottom:c.bottom-r.top});continue}if((i==="blockquote"||i==="li")&&l.querySelector(ct))continue;try{a.selectNodeContents(l);let c=a.getClientRects();if(c.length>0){for(let g=0;g<c.length;g++){let m=c[g];m.height>0&&m.width>0&&e.push({top:m.top-r.top,bottom:m.bottom-r.top})}continue}}catch{}let s=l.getBoundingClientRect();s.height>0&&e.push({top:s.top-r.top,bottom:s.bottom-r.top})}try{a.collapse(!0)}catch{}return e}function mt(t,e,n){let r=O(),a=Math.max(120,Math.floor(n)-U-j),o=e[t]??0,l=t+1<e.length?e[t+1]:o+a,i=Math.max(1,Math.min(a,l-o));b&&b.style.setProperty("height",`${i}px`,"important"),r.style.transform=`translate3d(0, -${o}px, 0)`}function V(t,e=!1,n=!1){let r=performance.now(),{vw:a,vh:o}=_(),l=O(),i=1,s=0,c=[];if(u==="PROTO_A_NATIVE_SCROLL"||u==="PROTO_A_JS_SCROLL"){let f=Math.max(a,document.documentElement.scrollWidth,l.scrollWidth);i=xt(f,a),c=[],s=A(t??p,i),u==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:s*a,top:0,behavior:"auto"})}else if(u==="PROTO_B_CONTROLLED_LAYOUT"){let f=Math.max(120,Math.floor(o)-U-j);l.style.transform="";let d=Math.max(f,l.scrollHeight),L=Bt(l);c=gt(L,f,d),i=Math.max(1,c.length),s=A(t??p,i),mt(s,c,o)}else{let f=Math.max(o,document.documentElement.scrollHeight,l.scrollHeight);if(c=[],i=Math.max(1,Math.ceil(f/o)),n){let d=Math.max(0,f-o);window.scrollTo({top:d,left:0,behavior:"auto"}),s=Math.max(0,i-1)}else if(typeof t=="number"&&t>0){let d=A(t,i),L=Math.max(0,f-o),v=d>=i-1?L:d*o;window.scrollTo({top:v,left:0,behavior:"auto"}),s=d}else s=A(Math.round((window.scrollY||0)/o),i)}let g=`${u}:${i}:${Math.round(a)}x${Math.round(o)}:${c.length}:${c[c.length-1]??0}`;if(e&&g===G&&!n)return;G=g,E+=1,y=i,p=s,N=c;let m=Math.round((performance.now()-r)*100)/100;B("layout",{mode:u,layoutVersion:E,pageCount:y,currentPage:p,viewportWidth:Math.round(a),viewportHeight:Math.round(o),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:N,measureMs:m}),W()}function dt(t){let e=[],n=t,r=O();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let a=n,o=a.parentNode.children,l=0;for(let i=0;i<o.length;i++)if(o[i]===a){l=i;break}e.unshift(`${a.tagName.toLowerCase()}[${l}]`)}n=n.parentNode}return e.join("/")||"root"}function Ot(){let t=O(),{vw:e,vh:n}=_(),r=Math.min(e-24,48),a=Math.min(n-24,at+28),o="",l="root",i,s=document.elementFromPoint(r,a);if(s&&t.contains(s))l=dt(s),s.id&&(i=s.id),o=(s.textContent||"").trim();else{let d=t.querySelector("p, h1, h2, h3, li");d&&(l=dt(d),d.id&&(i=d.id),o=(d.textContent||"").trim())}let c=o.replace(/\s+/g," ").trim(),g=c.slice(0,64),m=c.slice(64,96),f=y<=1?0:Math.min(1,Math.max(0,p/(y-1)));if(u==="VERTICAL_SCROLL"){let d=Math.max(0,document.documentElement.scrollHeight-n);f=d<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/d))}return{elementPath:l,elementId:i,textOffset:0,quotePrefix:"",quoteExact:g,quoteSuffix:m,chapterProgress:f}}function W(){M=Ot();let{vw:t,vh:e}=_();B("location",{anchor:M,progressInChapter:M.chapterProgress,pageHint:{index:p,pageCount:y,layoutVersion:E,viewportWidth:Math.round(t),viewportHeight:Math.round(e)}})}function D(t){let{vw:e,vh:n}=_();if(p=A(t,y),u==="PROTO_A_JS_SCROLL"||u==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:p*e,top:0,behavior:"auto"});else if(u==="PROTO_B_CONTROLLED_LAYOUT")mt(p,N,n);else{let r=Math.max(0,document.documentElement.scrollHeight-n),a=p>=y-1?r:p*n;window.scrollTo({top:a,left:0,behavior:"auto"})}W()}function At(t){if(!t||t==="root")return null;let e=O(),n=t.split("/").filter(Boolean);for(let r of n){let a=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!a)return null;let o=Number.parseInt(a[2],10),l=e.children[o];if(!l)return null;e=l}return e}function Nt(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?At(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&y>1&&D(Math.round(t.chapterProgress*(y-1)));return}let{vw:n}=_();if(u==="PROTO_A_NATIVE_SCROLL"||u==="PROTO_A_JS_SCROLL"){let a=e.getBoundingClientRect().left+(window.scrollX||0),o=A(Math.floor(a/n),y);D(o)}else if(u==="PROTO_B_CONTROLLED_LAYOUT"){let r=O();r.style.transform="";let a=r.getBoundingClientRect(),o=e.getBoundingClientRect().top-a.top,l=0;for(let i=0;i<N.length&&N[i]<=o+12;i++)l=i;D(l)}else e.scrollIntoView({behavior:"auto",block:"start"})}function Z(t){try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||yt(C,e.sessionId))return;switch(e.type){case"applyStyle":st(e.payload||{}),V(e.payload?.targetPage,!1,!!e.payload?.scrollToEnd);break;case"measure":V(e.payload?.targetPage);break;case"goToPage":D(Number(e.payload?.index??0));break;case"goToEnd":{let{vh:n}=_(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),p=Math.max(0,y-1),W();break}case"goToAnchor":Nt(e.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),B("selection",{active:!1,text:""});break}case"chapterEnter":{let n=O(),r=Math.max(120,Math.min(650,Number(e.payload?.durationMs??240))),a=e.payload?.forward===!1?"bfChapterEnterPrev":"bfChapterEnterNext";n.style.animation="none",n.offsetWidth,n.style.animation=`${a} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{B("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Z),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Z):window.BookFlowBridge.onmessage=Z),document.addEventListener("click",t=>{let e=t.target;if(!e)return;let n=e.closest("[data-bf-ann]");if(n){let c=n.getAttribute("data-bf-ann");if(c){B("annotationTapped",{id:c});return}}let r=e.closest("a[href]");if(!r)return;let a=r.getAttribute("href")||"";if(!a.startsWith("#"))return;let o=a.slice(1);if(!o)return;let l=(r.getAttribute("epub:type")||r.getAttribute("role")||"").toLowerCase(),i=(r.textContent||"").trim();if(l.includes("noteref")||l.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(i)||/(?:fn|note|footnote|endnote)/i.test(o)){let c=document.getElementById(o);if(c){t.preventDefault(),t.stopPropagation();let m=((c.closest("aside, li, p, div")||c).textContent||"").trim().slice(0,1200);B("footnoteTapped",{href:a,label:i||"Footnote",inlineHtml:m})}}});let q=null;window.addEventListener("scroll",()=>{q!==null&&window.clearTimeout(q),q=window.setTimeout(()=>{q=null;let{vw:t,vh:e}=_();if(u==="PROTO_A_NATIVE_SCROLL"||u==="PROTO_A_JS_SCROLL"){let n=A(Math.round((window.scrollX||0)/t),y);n!==p&&(p=n,W())}else if(u==="VERTICAL_SCROLL"){let n=A(Math.round((window.scrollY||0)/e),y);n!==p&&(p=n),W()}},120)},{passive:!0});let Y=null;window.addEventListener("resize",()=>{Y!==null&&window.clearTimeout(Y),Y=window.setTimeout(()=>{Y=null,X&&st(X),V(p,!0)},80)},{passive:!0});let Q=null;document.addEventListener("selectionchange",()=>{Q!==null&&window.clearTimeout(Q),Q=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){B("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();B("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function ut(){O(),B("ready",{schema:w})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",ut,{once:!0}):ut()})();})();
