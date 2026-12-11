(()=>{function J(w,x,v){let a=Math.max(1,Math.floor(x)),M=Math.max(a,Math.ceil(v));if(w.length===0){let u=[0];for(let c=a;c<M;c+=a)u.push(c);return u}let _=!0,d=[],f=-1/0,L=-1/0;for(let u=0;u<w.length;u++){let c=w[u];if(!Number.isFinite(c.top)||!Number.isFinite(c.bottom))continue;let b=c.top<0?0:c.top,O=c.bottom;O<=b||((b<f||b===f&&O<L)&&(_=!1),f=b,L=O,d.push(b===c.top?c:{top:b,bottom:O}))}_||d.sort((u,c)=>u.top-c.top||u.bottom-c.bottom);let y=[0],g=0;for(let u=0;u<d.length;u++){let c=d[u];if(!(c.bottom<=g))for(;c.bottom>g+a;){let b=c.top>g+4?Math.floor(c.top):g+a;if(b<=g||b>=M)break;y.push(b),g=b}}for(;y[y.length-1]+a<M-2;)y.push(y[y.length-1]+a);return y}function U(w,x){let v=Math.max(1,x),M=(Math.max(v,w)-2)/v;return Math.max(1,Math.ceil(M))}function E(w,x){if(!Number.isFinite(w))return 0;let v=Math.max(0,x-1);return Math.min(v,Math.max(0,Math.round(w)))}function j(w,x){return!w||!x?!0:w!==x}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let x=1,v=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",a="PROTO_A_NATIVE_SCROLL",M=0,_=0,d=0,f=1,L=[0],y=null,g=null,u=null,c=null,b=null,O="",k=20;function T(){let t=window.visualViewport,e=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(e?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,l=(e?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,l)}}function S(t,e){try{let n=JSON.stringify({schema:x,sessionId:v,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function R(){if(u&&document.body.contains(u))return g=document.getElementById("bf-page-frame"),u;let t=document.getElementById("bf-reader-content");if(t)return u=t,g=document.getElementById("bf-page-frame"),t;let e=document.createElement("div");e.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content";document.body.firstChild;)n.appendChild(document.body.firstChild);return e.appendChild(n),document.body.appendChild(e),g=e,u=n,n}function G(){if(y&&y.parentNode)return y;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),y=t,t}function K(t){_+=1,t.mode&&(a=t.mode);let e=document.documentElement,n=R(),l=G(),{vh:i}=T(),r=Math.max(8,Number(t.marginHorizontalPx??20)),o=Math.max(8,Number(t.marginVerticalPx??20));k=o;let s=Math.max(11,Number(t.fontSizePx??18)),m=Math.max(300,Math.min(800,Number(t.fontWeight??400))),p=Math.max(1.1,Math.min(2.6,Number(t.lineHeight??1.55))),P=Math.max(0,Math.min(2.5,Number(t.paragraphSpacingEm??.65))),h=t.textAlign||"left",B=t.fontFamilyCss||"Literata, Georgia, serif",C=t.backgroundColor||"#F7F3EA",ot=t.textColor||"#231F1A",rt=t.linkColor||"#1D4ED8",it=!!(t.overridePublisherColors??!0),at=!!(t.hyphenation??!0);e.style.setProperty("--bf-bg",C),e.style.setProperty("--bf-fg",ot),e.style.setProperty("--bf-link",rt),e.style.setProperty("--bf-font-family",B),e.style.setProperty("--bf-font-size",`${s}px`),e.style.setProperty("--bf-font-weight",String(m)),e.style.setProperty("--bf-line-height",String(p)),e.style.setProperty("--bf-para-gap",`${P}em`),e.style.setProperty("--bf-margin-h",`${r}px`),e.style.setProperty("--bf-margin-v",`${o}px`),e.style.setProperty("--bf-text-align",h);let Y=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",lt=a==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",g&&(g.style.height=""),O="";let st=it?`
      body, #bf-reader-content, #bf-reader-content p, #bf-reader-content div,
      #bf-reader-content span, #bf-reader-content li, #bf-reader-content blockquote,
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        color: var(--bf-fg) !important;
        background-color: transparent !important;
      }
      #bf-reader-content a {
        color: var(--bf-link) !important;
      }`:"",ct=Y?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: 100vw !important;
        height: 100vh !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: 100vh !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: 100vh !important;
        padding: ${o}px ${r}px !important;
        column-width: calc(100vw - ${r*2}px) !important;
        column-gap: ${r*2}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:lt?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: 100vw !important;
        height: 100vh !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${o}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(i)-o*2)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${r}px !important;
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
        padding: ${o}px ${r}px !important;
      }`;l.textContent=`
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        font-family: var(--bf-font-family);
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        -webkit-text-size-adjust: 100%;
        ${at?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${ct}
      #bf-reader-content p, #bf-reader-content li, #bf-reader-content blockquote {
        font-family: var(--bf-font-family);
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        text-align: var(--bf-text-align);
        margin-bottom: var(--bf-para-gap);
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Math.max(160,Math.floor(i)-o*2-24)}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace;
        white-space: pre-wrap;
        word-break: break-word;
      }
      #bf-reader-content table {
        max-width: 100% !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      ${st}
    `,Y||window.scrollTo(0,0),X(_)}function X(t){let e=document.fonts;!e||!e.ready||e.status==="loaded"||e.ready.then(()=>{t===_&&A(d,!0)}).catch(()=>{})}let Q=new Set(["img","svg","table","figure","pre"]),z="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Z(t){let e=[],n=t.querySelectorAll(z),l=t.getBoundingClientRect(),i=b??(b=document.createRange());for(let r=0;r<n.length;r++){let o=n[r],s=o.tagName.toLowerCase();if(Q.has(s)){let p=o.getBoundingClientRect();p.height>0&&e.push({top:p.top-l.top,bottom:p.bottom-l.top});continue}if((s==="blockquote"||s==="li")&&o.querySelector(z))continue;try{i.selectNodeContents(o);let p=i.getClientRects();if(p.length>0){for(let P=0;P<p.length;P++){let h=p[P];h.height>0&&h.width>0&&e.push({top:h.top-l.top,bottom:h.bottom-l.top})}continue}}catch{}let m=o.getBoundingClientRect();m.height>0&&e.push({top:m.top-l.top,bottom:m.bottom-l.top})}try{i.collapse(!0)}catch{}return e}function W(t,e,n){let l=R(),i=Math.max(120,Math.floor(n)-k*2),r=e[t]??0,o=t+1<e.length?e[t+1]:r+i,s=Math.max(1,Math.min(i,o-r));g&&g.style.setProperty("height",`${s}px`,"important"),l.style.transform=`translate3d(0, -${r}px, 0)`}function A(t,e=!1){let n=performance.now(),{vw:l,vh:i}=T(),r=R(),o=1,s=0,m=[];if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let h=Math.max(l,document.documentElement.scrollWidth,r.scrollWidth);o=U(h,l),m=[],s=E(t??d,o),a==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:s*l,top:0,behavior:"auto"})}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let h=Math.max(120,Math.floor(i)-k*2);r.style.transform="";let B=Math.max(h,r.scrollHeight),C=Z(r);m=J(C,h,B),o=Math.max(1,m.length),s=E(t??d,o),W(s,m,i)}else{let h=Math.max(i,document.documentElement.scrollHeight,r.scrollHeight);m=[],o=Math.max(1,Math.ceil(h/i)),s=E(Math.floor((window.scrollY||0)/i),o)}let p=`${a}:${o}:${Math.round(l)}x${Math.round(i)}:${m.length}:${m[m.length-1]??0}`;if(e&&p===O)return;O=p,M+=1,f=o,d=s,L=m;let P=Math.round((performance.now()-n)*100)/100;S("layout",{mode:a,layoutVersion:M,pageCount:f,currentPage:d,viewportWidth:Math.round(l),viewportHeight:Math.round(i),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:L,measureMs:P}),N()}function D(t){let e=[],n=t,l=R();for(;n&&n!==l&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let i=n,r=i.parentNode.children,o=0;for(let s=0;s<r.length;s++)if(r[s]===i){o=s;break}e.unshift(`${i.tagName.toLowerCase()}[${o}]`)}n=n.parentNode}return e.join("/")||"root"}function tt(){let t=R(),{vw:e,vh:n}=T(),l=Math.min(e-24,48),i=Math.min(n-24,k+28),r="",o="root",s,m=document.elementFromPoint(l,i);if(m&&t.contains(m))o=D(m),m.id&&(s=m.id),r=(m.textContent||"").trim();else{let C=t.querySelector("p, h1, h2, h3, li");C&&(o=D(C),C.id&&(s=C.id),r=(C.textContent||"").trim())}let p=r.replace(/\s+/g," ").trim(),P=p.slice(0,64),h=p.slice(64,96),B=f<=1?0:Math.min(1,Math.max(0,d/(f-1)));return{elementPath:o,elementId:s,textOffset:0,quotePrefix:"",quoteExact:P,quoteSuffix:h,chapterProgress:B}}function N(){c=tt();let{vw:t,vh:e}=T();S("location",{anchor:c,progressInChapter:c.chapterProgress,pageHint:{index:d,pageCount:f,layoutVersion:M,viewportWidth:Math.round(t),viewportHeight:Math.round(e)}})}function H(t){let{vw:e,vh:n}=T();d=E(t,f),a==="PROTO_A_JS_SCROLL"||a==="PROTO_A_NATIVE_SCROLL"?window.scrollTo({left:d*e,top:0,behavior:"auto"}):a==="PROTO_B_CONTROLLED_LAYOUT"&&W(d,L,n),N()}function et(t){if(!t||t==="root")return null;let e=R(),n=t.split("/").filter(Boolean);for(let l of n){let i=l.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!i)return null;let r=Number.parseInt(i[2],10),o=e.children[r];if(!o)return null;e=o}return e}function nt(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?et(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&f>1&&H(Math.round(t.chapterProgress*(f-1)));return}let{vw:n}=T();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let i=e.getBoundingClientRect().left+(window.scrollX||0),r=E(Math.floor(i/n),f);H(r)}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let l=R();l.style.transform="";let i=l.getBoundingClientRect(),r=e.getBoundingClientRect().top-i.top,o=0;for(let s=0;s<L.length&&L[s]<=r+12;s++)o=s;H(o)}else e.scrollIntoView({behavior:"auto",block:"start"})}function V(t){try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||j(v,e.sessionId))return;switch(e.type){case"applyStyle":K(e.payload||{}),A(e.payload?.targetPage);break;case"measure":A(e.payload?.targetPage);break;case"goToPage":H(Number(e.payload?.index??0));break;case"goToAnchor":nt(e.payload||{});break;default:break}}catch{S("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",V),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",V):window.BookFlowBridge.onmessage=V);let I=null;window.addEventListener("scroll",()=>{I!==null&&window.clearTimeout(I),I=window.setTimeout(()=>{I=null;let{vw:t,vh:e}=T();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let n=E(Math.round((window.scrollX||0)/t),f);n!==d&&(d=n,N())}else if(a==="VERTICAL_SCROLL"){let n=E(Math.floor((window.scrollY||0)/e),f);n!==d&&(d=n,N())}},150)},{passive:!0});let $=null;window.addEventListener("resize",()=>{$!==null&&window.clearTimeout($),$=window.setTimeout(()=>{$=null,A(d,!0)},80)},{passive:!0});let F=null;document.addEventListener("selectionchange",()=>{F!==null&&window.clearTimeout(F),F=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){S("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();S("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function q(){R(),S("ready",{schema:x})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",q,{once:!0}):q()})();})();
