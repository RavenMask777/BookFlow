(()=>{function N(g,h,w){let a=Math.max(1,Math.floor(h)),b=Math.max(a,Math.ceil(w));if(g.length===0){let m=[0];for(let p=a;p<b;p+=a)m.push(p);return m}let u=[...g].filter(m=>Number.isFinite(m.top)&&Number.isFinite(m.bottom)&&m.bottom>m.top).sort((m,p)=>m.top-p.top||m.bottom-p.bottom),c=[0],d=0;for(let m of u){if(m.bottom<=d)continue;let p=d+a;if(m.bottom<=p)continue;let x=m.top>d+4?Math.floor(m.top):d+a;if(x>d&&x<b)c.push(x),d=x;else if(x>=b)break}for(;c[c.length-1]+a<b-2;)c.push(c[c.length-1]+a);return c}function H(g,h){let w=Math.max(1,h),b=(Math.max(w,g)-2)/w;return Math.max(1,Math.ceil(b))}function R(g,h){if(!Number.isFinite(g))return 0;let w=Math.max(0,h-1);return Math.min(w,Math.max(0,Math.round(g)))}function $(g,h){return!g||!h?!0:g!==h}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let h=1,w=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",a="PROTO_A_NATIVE_SCROLL",b=0,u=0,c=1,d=[0],m=null,p=null,x=null;function M(t,e){try{let n=JSON.stringify({schema:h,sessionId:w,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function y(){if(p&&document.body.contains(p))return p;let t=document.getElementById("bf-reader-content");if(t)return p=t,t;let e=document.createElement("div");for(e.id="bf-reader-content";document.body.firstChild;)e.appendChild(document.body.firstChild);return document.body.appendChild(e),p=e,e}function I(){if(m&&m.parentNode)return m;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),m=t,t}function W(t){t.mode&&(a=t.mode);let e=document.documentElement,n=y(),i=I(),o=Math.max(240,window.innerWidth||e.clientWidth||360),l=Math.max(240,window.innerHeight||e.clientHeight||640),r=Math.max(8,Number(t.marginHorizontalPx??20)),s=Math.max(8,Number(t.marginVerticalPx??20)),f=Math.max(11,Number(t.fontSizePx??18)),P=Math.max(300,Math.min(800,Number(t.fontWeight??400))),O=Math.max(1.1,Math.min(2.6,Number(t.lineHeight??1.55))),E=Math.max(0,Math.min(2.5,Number(t.paragraphSpacingEm??.65))),T=t.textAlign||"left",C=t.fontFamilyCss||"Literata, Georgia, serif",q=t.backgroundColor||"#F7F3EA",Y=t.textColor||"#231F1A",J=t.linkColor||"#1D4ED8",U=!!(t.overridePublisherColors??!0),j=!!(t.hyphenation??!0);e.style.setProperty("--bf-bg",q),e.style.setProperty("--bf-fg",Y),e.style.setProperty("--bf-link",J),e.style.setProperty("--bf-font-family",C),e.style.setProperty("--bf-font-size",`${f}px`),e.style.setProperty("--bf-font-weight",String(P)),e.style.setProperty("--bf-line-height",String(O)),e.style.setProperty("--bf-para-gap",`${E}em`),e.style.setProperty("--bf-margin-h",`${r}px`),e.style.setProperty("--bf-margin-v",`${s}px`),e.style.setProperty("--bf-text-align",T);let B=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",G=a==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="";let X=U?`
      body, #bf-reader-content, #bf-reader-content p, #bf-reader-content div,
      #bf-reader-content span, #bf-reader-content li, #bf-reader-content blockquote,
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        color: var(--bf-fg) !important;
        background-color: transparent !important;
      }
      #bf-reader-content a {
        color: var(--bf-link) !important;
      }`:"",K=B?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${o}px !important;
        height: ${l}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${l}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${l}px !important;
        padding: ${s}px ${r}px !important;
        column-width: ${Math.max(100,o-r*2)}px !important;
        column-gap: ${r*2}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:G?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${o}px !important;
        height: ${l}px !important;
        overflow: hidden !important;
      }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${s}px ${r}px !important;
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
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${s}px ${r}px !important;
      }`;i.textContent=`
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        font-family: var(--bf-font-family);
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        -webkit-text-size-adjust: 100%;
        ${j?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${K}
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
        max-height: ${Math.max(160,l-s*2-24)}px !important;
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
      ${X}
    `,B||window.scrollTo(0,0)}function V(t){let e=[],n=t.querySelectorAll("p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure"),i=t.getBoundingClientRect();return n.forEach(o=>{let l=o.tagName.toLowerCase();if(l==="img"||l==="svg"||l==="table"||l==="figure"||l==="pre"){let s=o.getBoundingClientRect();s.height>0&&e.push({top:s.top-i.top,bottom:s.bottom-i.top});return}try{let s=document.createRange();s.selectNodeContents(o);let f=s.getClientRects();if(f.length>0){for(let P=0;P<f.length;P++){let O=f[P];O.height>0&&O.width>0&&e.push({top:O.top-i.top,bottom:O.bottom-i.top})}return}}catch{}let r=o.getBoundingClientRect();r.height>0&&e.push({top:r.top-i.top,bottom:r.bottom-i.top})}),e}function v(t){let e=performance.now(),n=Math.max(1,window.innerWidth||document.documentElement.clientWidth||360),i=Math.max(1,window.innerHeight||document.documentElement.clientHeight||640),o=y();if(b+=1,a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let r=Math.max(n,document.documentElement.scrollWidth,o.scrollWidth);c=H(r,n),d=[],u=R(t??u,c),a==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:u*n,top:0,behavior:"auto"})}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){o.style.transform="";let r=Math.max(i,o.scrollHeight),s=V(o);d=N(s,i,r),c=Math.max(1,d.length),u=R(t??u,c);let f=d[u]??0;o.style.transform=`translate3d(0, -${f}px, 0)`}else{let r=Math.max(i,document.documentElement.scrollHeight,o.scrollHeight);d=[],c=Math.max(1,Math.ceil(r/i)),u=R(Math.floor((window.scrollY||0)/i),c)}let l=Math.round((performance.now()-e)*100)/100;M("layout",{mode:a,layoutVersion:b,pageCount:c,currentPage:u,viewportWidth:n,viewportHeight:i,scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:d,measureMs:l}),A()}function S(t){let e=[],n=t,i=y();for(;n&&n!==i&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,r=Array.from(o.parentNode.children).indexOf(o);e.unshift(`${o.tagName.toLowerCase()}[${Math.max(0,r)}]`)}n=n.parentNode}return e.join("/")||"root"}function z(){let t=y(),e=window.innerHeight||640,n=window.innerWidth||360,i=Math.min(n-24,48),o=Math.min(e-24,48),l="",r="root",s,f=document.elementFromPoint(i,o);if(f&&t.contains(f))r=S(f),f.id&&(s=f.id),l=(f.textContent||"").trim();else{let C=t.querySelector("p, h1, h2, h3, li");C&&(r=S(C),C.id&&(s=C.id),l=(C.textContent||"").trim())}let P=l.replace(/\s+/g," ").trim(),O=P.slice(0,64),E=P.slice(64,96),T=c<=1?0:Math.min(1,Math.max(0,u/(c-1)));return{elementPath:r,elementId:s,textOffset:0,quotePrefix:"",quoteExact:O,quoteSuffix:E,chapterProgress:T}}function A(){x=z(),M("location",{anchor:x,progressInChapter:x.chapterProgress,pageHint:{index:u,pageCount:c,layoutVersion:b,viewportWidth:window.innerWidth,viewportHeight:window.innerHeight}})}function L(t){let e=Math.max(1,window.innerWidth||360);if(u=R(t,c),a==="PROTO_A_JS_SCROLL"||a==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:u*e,top:0,behavior:"auto"});else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let n=y(),i=d[u]??0;n.style.transform=`translate3d(0, -${i}px, 0)`}A()}function D(t){if(!t||t==="root")return null;let e=y(),n=t.split("/").filter(Boolean);for(let i of n){let o=i.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let l=Number.parseInt(o[2],10),r=e.children[l];if(!r)return null;e=r}return e}function F(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?D(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&c>1&&L(Math.round(t.chapterProgress*(c-1)));return}let n=Math.max(1,window.innerWidth||360);if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let o=e.getBoundingClientRect().left+(window.scrollX||0),l=R(Math.floor(o/n),c);L(l)}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let i=y();i.style.transform="";let o=i.getBoundingClientRect(),l=e.getBoundingClientRect().top-o.top,r=0;for(let s=0;s<d.length&&d[s]<=l+12;s++)r=s;L(r)}else e.scrollIntoView({behavior:"auto",block:"start"})}window.addEventListener("message",t=>{try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||$(w,e.sessionId))return;switch(e.type){case"applyStyle":W(e.payload||{}),v(e.payload?.targetPage);break;case"measure":v(e.payload?.targetPage);break;case"goToPage":L(Number(e.payload?.index??0));break;case"goToAnchor":F(e.payload||{});break;default:break}}catch{M("error",{code:"BRIDGE_PARSE_ERROR"})}});let _=null;document.addEventListener("selectionchange",()=>{_!==null&&window.clearTimeout(_),_=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){M("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();M("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function k(){y(),M("ready",{schema:h})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",k,{once:!0}):k()})();})();
