(()=>{function et(h,g,w){let o=Math.max(1,Math.floor(g)),P=Math.max(o,Math.ceil(w));if(h.length===0){let p=[0];for(let u=o;u<P;u+=o)p.push(u);return p}let v=!0,m=[],b=-1/0,C=-1/0;for(let p=0;p<h.length;p++){let u=h[p];if(!Number.isFinite(u.top)||!Number.isFinite(u.bottom))continue;let M=u.top<0?0:u.top,O=u.bottom;O<=M||((M<b||M===b&&O<C)&&(v=!1),b=M,C=O,m.push(M===u.top?u:{top:M,bottom:O}))}v||m.sort((p,u)=>p.top-u.top||p.bottom-u.bottom);let L=[0],y=0;for(let p=0;p<m.length;p++){let u=m[p];if(!(u.bottom<=y))for(;u.bottom>y+o;){let M=u.top>y+4?Math.floor(u.top):y+o;if(M<=y||M>=P)break;L.push(M),y=M}}for(;L[L.length-1]+o<P-2;)L.push(L[L.length-1]+o);return L}function nt(h){let g=Math.max(120,Math.floor(h.viewportWidthPx)),w=Math.max(0,Math.floor(h.marginLeftPx)),o=Math.max(0,Math.floor(h.marginRightPx));if(h.twoColumnOnWide&&g>=700){let v=Math.max(16,w+o),m=Math.max(120,Math.floor((g-w-o-v)/2));return{columnsPerViewport:2,columnWidthPx:m,columnGapPx:v,contentMaxWidthPx:m}}let P=Math.max(120,g-w-o);return{columnsPerViewport:1,columnWidthPx:P,columnGapPx:w+o,contentMaxWidthPx:P}}function ot(h,g){let w=Math.max(1,g),P=(Math.max(w,h)-2)/w;return Math.max(1,Math.ceil(P))}function S(h,g){if(!Number.isFinite(h))return 0;let w=Math.max(0,g-1);return Math.min(w,Math.max(0,Math.round(h)))}function rt(h,g){return!h||!g?!0:h!==g}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let g=1,w=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",o="PROTO_A_NATIVE_SCROLL",P=0,v=0,m=0,b=1,C=[0],L=null,y=null,p=null,u=null,M=null,O="",J=20,H=null;function T(){let t=window.visualViewport,e=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(e?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,s=(e?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,s)}}function B(t,e){try{let n=JSON.stringify({schema:g,sessionId:w,type:t,payload:e});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function E(){if(p&&document.body.contains(p))return y=document.getElementById("bf-page-frame"),p;let t=document.getElementById("bf-reader-content");if(t)return p=t,y=document.getElementById("bf-page-frame"),t;let e=document.createElement("div");e.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content";document.body.firstChild;)n.appendChild(document.body.firstChild);return e.appendChild(n),document.body.appendChild(e),y=e,p=n,n}function at(){if(L&&L.parentNode)return L;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),L=t,t}let I=20,F=20;function U(t){H={...t},v+=1,t.mode&&(o=t.mode);let e=document.documentElement,n=E(),s=at(),{vw:i,vh:r}=T(),a=Math.max(8,Number(t.marginHorizontalPx??20)),l=Math.max(8,Number(t.marginVerticalPx??20)),c=Math.max(4,Number(t.marginLeftPx??a)),f=Math.max(4,Number(t.marginRightPx??a)),x=Math.max(4,Number(t.marginTopPx??l)),d=Math.max(4,Number(t.marginBottomPx??l));J=Math.round((x+d)/2),I=x,F=d;let _=Math.max(10,Number(t.fontSizePx??18)),R=Math.max(.7,Math.min(2,Number(t.fontScale??1))),dt=Math.round(_*R*10)/10,pt=Math.max(300,Math.min(800,Number(t.fontWeight??400))),ft=!!(t.fontItalic??!1),ht=!!(t.fontUnderline??!1),gt=!!(t.textShadow??!1),bt=Math.max(1,Math.min(3,Number(t.lineHeight??1.55))),xt=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??.65))),wt=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Q=t.textAlign||"left",Z=Q!=="epub-default",yt=!!t.isEpubDefault&&!!(t.usePublisherStyles??!0),Mt=t.fontFamilyCss||"Literata, Georgia, serif",Pt=t.backgroundColor||"#F7F3EA",Lt=t.textColor||"#231F1A",vt=t.linkColor||"#1D4ED8",Rt=!!(t.overridePublisherColors??!0),Ct=!!(t.hyphenation??!0),Ot=!!(t.indentFirstLine??!1),Et=!!(t.trimBlankLines??!1),St=!!(t.twoColumnOnWide??!1),D=nt({viewportWidthPx:i,marginLeftPx:c,marginRightPx:f,twoColumnOnWide:St});e.style.setProperty("--bf-bg",Pt),e.style.setProperty("--bf-fg",Lt),e.style.setProperty("--bf-link",vt),e.style.setProperty("--bf-font-family",Mt),e.style.setProperty("--bf-font-size",`${dt}px`),e.style.setProperty("--bf-font-weight",String(pt)),e.style.setProperty("--bf-line-height",String(bt)),e.style.setProperty("--bf-para-gap",`${xt}em`),e.style.setProperty("--bf-letter-spacing",`${wt}em`),e.style.setProperty("--bf-margin-h",`${a}px`),e.style.setProperty("--bf-margin-v",`${l}px`),e.style.setProperty("--bf-text-align",Z?Q:"start");let q=o==="PROTO_A_NATIVE_SCROLL"||o==="PROTO_A_JS_SCROLL",Tt=o==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",y&&(y.style.height=""),O="";let Bt=Rt?`
      body, #bf-reader-content, #bf-reader-content p, #bf-reader-content div,
      #bf-reader-content span, #bf-reader-content li, #bf-reader-content blockquote,
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        color: var(--bf-fg) !important;
        background-color: transparent !important;
      }
      #bf-reader-content a {
        color: var(--bf-link) !important;
      }`:"",_t=q?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(i)}px !important;
        height: ${Math.round(r)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(r)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(r)}px !important;
        padding: ${x}px ${f}px ${d}px ${c}px !important;
        column-width: ${D.columnWidthPx}px !important;
        column-gap: ${D.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Tt?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(i)}px !important;
        height: ${Math.round(r)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${x}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(r)-x-d)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${f}px 0 ${c}px !important;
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
        padding: ${x}px ${f}px ${d}px ${c}px !important;
      }`,kt=Math.max(160,Math.floor(r)-x-d-24),Y=q?`${D.contentMaxWidthPx}px`:"100%",tt=yt?"":"font-family: var(--bf-font-family);",At=Z?"text-align: var(--bf-text-align);":"",$t=ft?"font-style: italic;":"",Nt=ht?"text-decoration: underline;":"",Wt=gt?"text-shadow: 0 1px 2px rgba(0, 0, 0, 0.35);":"",Ht=Ot?"#bf-reader-content p { text-indent: 1.6em; }":"",It=Et?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none; }":"";s.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        ${tt}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        -webkit-text-size-adjust: 100%;
        ${Ct?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${_t}
      #bf-reader-content p, #bf-reader-content li, #bf-reader-content blockquote {
        ${tt}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${At}
        ${$t}
        ${Nt}
        ${Wt}
        margin-bottom: var(--bf-para-gap);
      }
      ${Ht}
      ${It}
      #bf-reader-content figure {
        max-width: ${Y} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${kt}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace;
        max-width: ${Y} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Y} !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      ${Bt}
    `,q||window.scrollTo(0,0),it(v)}function it(t){let e=document.fonts;!e||!e.ready||e.status==="loaded"||e.ready.then(()=>{t===v&&k(m,!0)}).catch(()=>{})}let lt=new Set(["img","svg","table","figure","pre"]),G="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function st(t){let e=[],n=t.querySelectorAll(G),s=t.getBoundingClientRect(),i=M??(M=document.createRange());for(let r=0;r<n.length;r++){let a=n[r],l=a.tagName.toLowerCase();if(lt.has(l)){let f=a.getBoundingClientRect();f.height>0&&e.push({top:f.top-s.top,bottom:f.bottom-s.top});continue}if((l==="blockquote"||l==="li")&&a.querySelector(G))continue;try{i.selectNodeContents(a);let f=i.getClientRects();if(f.length>0){for(let x=0;x<f.length;x++){let d=f[x];d.height>0&&d.width>0&&e.push({top:d.top-s.top,bottom:d.bottom-s.top})}continue}}catch{}let c=a.getBoundingClientRect();c.height>0&&e.push({top:c.top-s.top,bottom:c.bottom-s.top})}try{i.collapse(!0)}catch{}return e}function j(t,e,n){let s=E(),i=Math.max(120,Math.floor(n)-I-F),r=e[t]??0,a=t+1<e.length?e[t+1]:r+i,l=Math.max(1,Math.min(i,a-r));y&&y.style.setProperty("height",`${l}px`,"important"),s.style.transform=`translate3d(0, -${r}px, 0)`}function k(t,e=!1){let n=performance.now(),{vw:s,vh:i}=T(),r=E(),a=1,l=0,c=[];if(o==="PROTO_A_NATIVE_SCROLL"||o==="PROTO_A_JS_SCROLL"){let d=Math.max(s,document.documentElement.scrollWidth,r.scrollWidth);a=ot(d,s),c=[],l=S(t??m,a),o==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:l*s,top:0,behavior:"auto"})}else if(o==="PROTO_B_CONTROLLED_LAYOUT"){let d=Math.max(120,Math.floor(i)-I-F);r.style.transform="";let _=Math.max(d,r.scrollHeight),R=st(r);c=et(R,d,_),a=Math.max(1,c.length),l=S(t??m,a),j(l,c,i)}else{let d=Math.max(i,document.documentElement.scrollHeight,r.scrollHeight);c=[],a=Math.max(1,Math.ceil(d/i)),l=S(Math.floor((window.scrollY||0)/i),a)}let f=`${o}:${a}:${Math.round(s)}x${Math.round(i)}:${c.length}:${c[c.length-1]??0}`;if(e&&f===O)return;O=f,P+=1,b=a,m=l,C=c;let x=Math.round((performance.now()-n)*100)/100;B("layout",{mode:o,layoutVersion:P,pageCount:b,currentPage:m,viewportWidth:Math.round(s),viewportHeight:Math.round(i),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:C,measureMs:x}),A()}function K(t){let e=[],n=t,s=E();for(;n&&n!==s&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let i=n,r=i.parentNode.children,a=0;for(let l=0;l<r.length;l++)if(r[l]===i){a=l;break}e.unshift(`${i.tagName.toLowerCase()}[${a}]`)}n=n.parentNode}return e.join("/")||"root"}function ct(){let t=E(),{vw:e,vh:n}=T(),s=Math.min(e-24,48),i=Math.min(n-24,J+28),r="",a="root",l,c=document.elementFromPoint(s,i);if(c&&t.contains(c))a=K(c),c.id&&(l=c.id),r=(c.textContent||"").trim();else{let R=t.querySelector("p, h1, h2, h3, li");R&&(a=K(R),R.id&&(l=R.id),r=(R.textContent||"").trim())}let f=r.replace(/\s+/g," ").trim(),x=f.slice(0,64),d=f.slice(64,96),_=b<=1?0:Math.min(1,Math.max(0,m/(b-1)));return{elementPath:a,elementId:l,textOffset:0,quotePrefix:"",quoteExact:x,quoteSuffix:d,chapterProgress:_}}function A(){u=ct();let{vw:t,vh:e}=T();B("location",{anchor:u,progressInChapter:u.chapterProgress,pageHint:{index:m,pageCount:b,layoutVersion:P,viewportWidth:Math.round(t),viewportHeight:Math.round(e)}})}function $(t){let{vw:e,vh:n}=T();m=S(t,b),o==="PROTO_A_JS_SCROLL"||o==="PROTO_A_NATIVE_SCROLL"?window.scrollTo({left:m*e,top:0,behavior:"auto"}):o==="PROTO_B_CONTROLLED_LAYOUT"&&j(m,C,n),A()}function mt(t){if(!t||t==="root")return null;let e=E(),n=t.split("/").filter(Boolean);for(let s of n){let i=s.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!i)return null;let r=Number.parseInt(i[2],10),a=e.children[r];if(!a)return null;e=a}return e}function ut(t){let e=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?mt(t.elementPath):null);if(!e){typeof t.chapterProgress=="number"&&b>1&&$(Math.round(t.chapterProgress*(b-1)));return}let{vw:n}=T();if(o==="PROTO_A_NATIVE_SCROLL"||o==="PROTO_A_JS_SCROLL"){let i=e.getBoundingClientRect().left+(window.scrollX||0),r=S(Math.floor(i/n),b);$(r)}else if(o==="PROTO_B_CONTROLLED_LAYOUT"){let s=E();s.style.transform="";let i=s.getBoundingClientRect(),r=e.getBoundingClientRect().top-i.top,a=0;for(let l=0;l<C.length&&C[l]<=r+12;l++)a=l;$(a)}else e.scrollIntoView({behavior:"auto",block:"start"})}function V(t){try{let e=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!e||typeof e!="object"||rt(w,e.sessionId))return;switch(e.type){case"applyStyle":U(e.payload||{}),k(e.payload?.targetPage);break;case"measure":k(e.payload?.targetPage);break;case"goToPage":$(Number(e.payload?.index??0));break;case"goToAnchor":ut(e.payload||{});break;default:break}}catch{B("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",V),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",V):window.BookFlowBridge.onmessage=V);let N=null;window.addEventListener("scroll",()=>{N!==null&&window.clearTimeout(N),N=window.setTimeout(()=>{N=null;let{vw:t,vh:e}=T();if(o==="PROTO_A_NATIVE_SCROLL"||o==="PROTO_A_JS_SCROLL"){let n=S(Math.round((window.scrollX||0)/t),b);n!==m&&(m=n,A())}else if(o==="VERTICAL_SCROLL"){let n=S(Math.floor((window.scrollY||0)/e),b);n!==m&&(m=n,A())}},150)},{passive:!0});let W=null;window.addEventListener("resize",()=>{W!==null&&window.clearTimeout(W),W=window.setTimeout(()=>{W=null,H&&U(H),k(m,!0)},80)},{passive:!0});let z=null;document.addEventListener("selectionchange",()=>{z!==null&&window.clearTimeout(z),z=window.setTimeout(()=>{let t=window.getSelection(),e=t?t.toString().trim():"";if(!e||!t||t.rangeCount===0){B("selection",{active:!1,text:""});return}let n=t.getRangeAt(0).getBoundingClientRect();B("selection",{active:!0,text:e.slice(0,1200),rect:{left:n.left,top:n.top,right:n.right,bottom:n.bottom}})},90)});function X(){E(),B("ready",{schema:g})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",X,{once:!0}):X()})();})();
