(()=>{function Te(n,c,m){let l=Math.max(1,Math.floor(c)),b=Math.max(l,Math.ceil(m));if(n.length===0){let M=[0];for(let E=l;E<b;E+=l)M.push(E);return M}let x=!0,g=[],h=-1/0,T=-1/0;for(let M=0;M<n.length;M++){let E=n[M];if(!Number.isFinite(E.top)||!Number.isFinite(E.bottom))continue;let C=E.top<0?0:E.top,k=E.bottom;k<=C||((C<h||C===h&&k<T)&&(x=!1),h=C,T=k,g.push(C===E.top?E:{top:C,bottom:k}))}x||g.sort((M,E)=>M.top-E.top||M.bottom-E.bottom);let v=[0],w=0;for(let M=0;M<g.length;M++){let E=g[M];if(!(E.bottom<=w))for(;E.bottom>w+l;){let C=E.top>w+4?Math.floor(E.top):w+l;if(C<=w||C>=b)break;v.push(C),w=C}}for(;v[v.length-1]+l<b-2;)v.push(v[v.length-1]+l);return v}function Ce(n){let c=Number.isFinite(n.viewportWidthPx)?n.viewportWidthPx:360,m=Math.max(120,Math.round(c*1e3)/1e3),l=Math.max(0,Math.floor(n.marginLeftPx)),b=Math.max(0,Math.floor(n.marginRightPx));if(n.twoColumnOnWide&&m>=700){let g=Math.max(16,l+b),h=Math.max(120,Math.round((m-l-b-g)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:h,columnGapPx:g,contentMaxWidthPx:h}}let x=Math.max(120,Math.round((m-l-b)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:l+b,contentMaxWidthPx:x}}function Se(n,c){let m=Math.max(1,c),b=(Math.max(m,n)-2)/m;return Math.max(1,Math.ceil(b))}function ve(n,c){let m=Math.max(1,Math.floor(Number.isFinite(n)?n:1)),l=Math.max(1,Number.isFinite(c)?c:360);return Math.max(0,Math.round((m*l-1)*1e3)/1e3)}function Pt(n,c){return!!(n&&!c)}function tt(n,c){if(!Number.isFinite(n))return 0;let m=Math.max(0,c-1);return Math.min(m,Math.max(0,Math.round(n)))}function Le(n,c){return!n||!c?!0:n!==c}function Ae(n,c,m){let l=Math.max(1,c),b=Math.max(1,m),x=w=>Number.isFinite(w)?Math.min(1,Math.max(0,w)):0,g=x(n.left/l),h=Math.max(g,x(n.right/l)),T=x(n.top/b),v=Math.max(T,x(n.bottom/b));return{left:g,top:T,right:h,bottom:v}}function ke(n){let c=Math.max(0,Number.isFinite(n.newMaxScroll)?n.newMaxScroll:0);if(c===0)return 0;let m=Math.max(0,Number.isFinite(n.oldScrollY)?n.oldScrollY:0);if(m===0)return 0;if(typeof n.anchorDeltaPx=="number"&&Number.isFinite(n.anchorDeltaPx)){let x=m+n.anchorDeltaPx;return Math.min(c,Math.max(0,Math.round(x)))}let l=Math.max(1,Number.isFinite(n.oldMaxScroll)?n.oldMaxScroll:1),b=Math.min(1,Math.max(0,m/l));return Math.min(c,Math.max(0,Math.round(b*c)))}function jn(n,c,m){if(c<4||m<4||n.length<c*m*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,b=0,x=0,g=0,h=0,T=Math.max(1,Math.floor(c/64)),v=Math.max(1,Math.floor(m/64)),w=Math.max(2,Math.floor(c*.04)),M=Math.max(2,Math.floor(m*.04));for(let D=0;D<m;D+=v)for(let U=0;U<c;U+=T){let W=(D*c+U)*4,X=n[W],j=n[W+1],F=n[W+2];if(n[W+3]<20)continue;let Y=Math.max(X,j,F),Q=Math.min(X,j,F),S=Y===0?0:(Y-Q)/Y,O=.2126*X+.7152*j+.0722*F;h++,S>.22&&O>45&&O<225&&g++,(U<w||U>=c-w||D<M||D>=m-M)&&(l++,O>=218&&(S<=.16||Y-Q<=16)?b++:O<=36&&(S<=.25||Y-Q<=18)&&x++)}if(l===0||h===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let E=b/l,C=x/l,k=g/h,I=E>=.78&&k<.35,G=C>=.78&&k<.35;return{isTextLikeLightBg:I,isTextLikeDarkBg:G,borderWhiteRatio:E,borderDarkRatio:C}}function Zn(n,c){let m=new Uint8ClampedArray(n.length);for(let l=0;l<n.length;l+=4){let b=n[l],x=n[l+1],g=n[l+2],h=n[l+3];if(h===0){m[l]=0,m[l+1]=0,m[l+2]=0,m[l+3]=0;continue}let T=Math.max(b,x,g),v=Math.min(b,x,g),w=T-v,M=.2126*b+.7152*x+.0722*g;if(c.sourceBgMode==="light"){let E=Math.max(255-b,255-x,255-g),C=h;if(c.transparentBg){if(E<=22&&w<=22)C=0;else if(E<85&&w<40){let k=(E-22)/63;C=Math.round(h*Math.min(1,Math.max(0,k)))}}if(c.targetDarkBg&&C>0)if(w<32){let k=Math.min(1,Math.max(0,(235-M)/215)),I=Math.round(135+k*106);b=I,x=I+2,g=Math.min(255,I+6)}else M<90&&(b=Math.min(255,Math.round(b*1.28+18)),x=Math.min(255,Math.round(x*1.28)),g=Math.min(255,Math.round(g*1.28)));m[l]=b,m[l+1]=x,m[l+2]=g,m[l+3]=C}else{let E=Math.max(b,x,g),C=h;if(c.transparentBg){if(E<=24&&w<=22)C=0;else if(E<80&&w<38){let k=(E-24)/56;C=Math.round(h*Math.min(1,Math.max(0,k)))}}if(!c.targetDarkBg&&C>0&&w<32){let k=Math.min(1,Math.max(0,(M-20)/215)),I=Math.round(110-k*88);b=I,x=I,g=I}m[l]=b,m[l+1]=x,m[l+2]=g,m[l+3]=C}}return m}var Qn=24,Re=12*1024*1024,J=new Map,lt=0;function to(n,c){let m=J.get(n);if(m!==void 0&&(lt=Math.max(0,lt-m.length),J.delete(n)),!(c.length>Re)){for(;J.size>=Qn||lt+c.length>Re&&J.size>0;){let l=J.keys().next().value;if(l===void 0)break;let b=J.get(l)||"";J.delete(l),lt=Math.max(0,lt-b.length)}J.set(n,c),lt+=c.length}}function eo(n){let c=2166136261;for(let m=0;m<n.length;m++)c^=n.charCodeAt(m),c=Math.imul(c,16777619);return(c>>>0).toString(36)}function no(n,c){return`${c.isDarkTheme?"D":"L"}_${c.transparentImageBackground?"T":"0"}_${c.invertImageInDarkMode?"I":"0"}_${eo(n)}_${n.length}`}function Ne(n){return n?/^data:image\/svg\+xml/i.test(n)||/\.svg(?:[?#].*)?$/i.test(n):!0}async function oo(n,c){if(!n||!c.transparentImageBackground&&!(c.isDarkTheme&&c.invertImageInDarkMode))return{src:n,mode:"original"};if(Ne(n))return{src:n,mode:"original"};let m=no(n,c),l=J.get(m);if(l!==void 0)return J.delete(m),J.set(m,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:n,mode:"original"};try{let b=await new Promise((M,E)=>{let C=new Image;/^https?:/i.test(n)&&(C.crossOrigin="anonymous"),C.onload=()=>M(C),C.onerror=()=>E(new Error("Image load error")),C.src=n}),x=b.naturalWidth,g=b.naturalHeight;if(x<8||g<8||x>2400||g>2400||x*g>4e6)return{src:n,mode:"original"};let h=document.createElement("canvas");h.width=x,h.height=g;let T=h.getContext("2d",{willReadFrequently:!0});if(!T)return{src:n,mode:"original"};T.drawImage(b,0,0);let v=T.getImageData(0,0,x,g),w=jn(v.data,x,g);if(c.transparentImageBackground&&(w.isTextLikeLightBg||w.isTextLikeDarkBg)){let M=Zn(v.data,{targetDarkBg:c.isDarkTheme,transparentBg:!0,sourceBgMode:w.isTextLikeLightBg?"light":"dark"});v.data.set(M),T.putImageData(v,0,0);let E=h.toDataURL("image/png");return to(m,E),{src:E,mode:"transparent-text"}}return c.isDarkTheme&&c.invertImageInDarkMode?{src:n,mode:"css-invert"}:{src:n,mode:"original"}}catch{return{src:n,mode:"original"}}}var Tt=0;function Be(n,c,m){Tt+=1;let l=Tt,b=Array.from(n.querySelectorAll("img"));if(b.length===0)return;let x=c.transparentImageBackground||c.isDarkTheme&&c.invertImageInDarkMode,g=0;for(let h of b){if(h.getAttribute("data-bf-cover")==="true"||h.closest(".bf-cover-page")){h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed");continue}let T=h.getAttribute("data-bf-orig-src")||h.getAttribute("src")||"";if(!T)continue;if(h.hasAttribute("data-bf-orig-src")||h.setAttribute("data-bf-orig-src",T),!x||Ne(T)){h.getAttribute("src")!==T&&h.setAttribute("src",T),h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed");continue}let v=h.dataset.bfResolvedUrl||h.currentSrc||h.src||T;v&&!v.startsWith("data:image/png")&&(h.dataset.bfResolvedUrl=v);let w=h.dataset.bfResolvedUrl||T;g+=1,oo(w,c).then(M=>{l!==Tt||!n.contains(h)||(M.mode==="transparent-text"?(h.removeAttribute("data-bf-invert"),h.setAttribute("data-bf-processed","transparent"),h.setAttribute("src",M.src)):M.mode==="css-invert"?(h.removeAttribute("data-bf-processed"),h.getAttribute("src")!==T&&h.setAttribute("src",T),h.setAttribute("data-bf-invert","true")):(h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed"),h.getAttribute("src")!==T&&h.setAttribute("src",T)))}).finally(()=>{g-=1,g===0&&l===Tt&&m&&m()})}}function ro(n){return n.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function Ct(n){return!!n&&/[\p{L}\p{N}_]/u.test(n)}function Oe(n){return!Array.isArray(n)||n.length===0?[]:n.map((m,l)=>({rule:m,index:l})).filter(({rule:m})=>!!(m&&m.enabled!==!1&&m.originalTerm&&m.originalTerm.length>0)).sort((m,l)=>{let b=l.rule.originalTerm.length-m.rule.originalTerm.length;return b!==0?b:m.index-l.index}).map(({rule:m})=>({rule:m,wholeWord:m.wholeWord!==!1,startsWord:Ct(m.originalTerm[0]),endsWord:Ct(m.originalTerm[m.originalTerm.length-1]),regex:new RegExp(ro(m.originalTerm),m.caseSensitive?"g":"gi")}))}function _e(n,c){if(!n||c.length===0)return[{text:n,ruleId:null,originalText:null}];let m=new Array(c.length);for(let x=0;x<c.length;x++)m[x]={start:-1,end:-1,matchedText:""};let l=[],b=0;for(;b<n.length;){let x=-1,g=-1,h=null,T="";for(let v=0;v<c.length;v++){let w=m[v];if(w.start===-2)continue;let M=c[v];if(w.start<b){M.regex.lastIndex=b;let E=M.regex.exec(n),C=!1;for(;E;){let k=E.index,I=k+E[0].length;if(M.wholeWord){let G=!M.startsWord||k===0||!Ct(n[k-1]),D=!M.endsWord||I>=n.length||!Ct(n[I]);if(!G||!D){M.regex.lastIndex=k+1,E=M.regex.exec(n);continue}}w.start=k,w.end=I,w.matchedText=E[0],C=!0;break}if(!C){w.start=-2;continue}}(x===-1||w.start<x||w.start===x&&w.end-w.start>g-x)&&(x=w.start,g=w.end,h=M.rule,T=w.matchedText)}if(h===null||x===-1){if(b===0)return[{text:n,ruleId:null,originalText:null}];l.push({text:n.slice(b),ruleId:null,originalText:null});break}x>b&&l.push({text:n.slice(b,x),ruleId:null,originalText:null}),l.push({text:h.replacementTerm??"",ruleId:h.id,originalText:T}),b=Math.max(g,x+1)}return l.length>0?l:[{text:n,ruleId:null,originalText:null}]}function Ut(n,c,m=1,l=1){let b=Math.max(10,Math.min(36,Number.isFinite(n)?n:18)),x=Math.max(.7,Math.min(2,Number.isFinite(c)?c:1)),g=Math.max(.75,Math.min(1.35,Number.isFinite(m)?m:1)),h=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),T=Math.abs(g-h)>.03?g/h:1;return Math.round(b*x*T*10)/10}function He(n,c){return n?`#bf-reader-content { text-shadow: ${c?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function Fe(n){return n?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function $e(n){if(!n)return!1;let c=/text-shadow\s*:\s*([^;!}]+)/gi,m=c.exec(n);for(;m;){let l=m[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;m=c.exec(n)}return!1}function ao(n){switch((n||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function ht(n){if(n.length===0)return 0;let c=[...n].sort((b,x)=>b.value-x.value),m=c.reduce((b,x)=>b+Math.max(1,x.weight),0),l=0;for(let b of c)if(l+=Math.max(1,b.weight),l>=m/2)return b.value;return c[c.length-1].value}function De(n,c=1,m=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(c)?c:1)),b=n.reduce((S,O)=>S+Math.max(0,O.chars),0);if(n.length===0||b<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:m,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let x=n.filter(S=>Number.isFinite(S.fontSizePx)&&S.fontSizePx>0).map(S=>({value:S.fontSizePx/l,weight:Math.max(1,S.chars)})),g=x.length>0?ht(x):18,h=Math.max(10,Math.min(36,Math.round(g))),T=n.filter(S=>Number.isFinite(S.fontWeight)&&S.fontWeight>0).map(S=>({value:S.fontWeight,weight:Math.max(1,S.chars)})),v=T.length>0?ht(T):400,w=Math.max(300,Math.min(800,Math.round(v/100)*100)),M=0,E=0,C=0,k={},I=[],G=[],D=[];for(let S of n){let O=Math.max(1,S.chars);S.isItalic&&(M+=O),S.isUnderline&&(E+=O),S.hyphenAuto&&(C+=O);let ot=ao(S.textAlign);k[ot]=(k[ot]??0)+O;let rt=Math.max(8,S.fontSizePx);S.lineHeightPx!==null&&Number.isFinite(S.lineHeightPx)&&S.lineHeightPx>0?I.push({value:S.lineHeightPx/rt,weight:O}):I.push({value:1.5,weight:O}),Number.isFinite(S.marginBottomPx)&&S.marginBottomPx>=0&&G.push({value:S.marginBottomPx/rt,weight:O}),Number.isFinite(S.letterSpacingPx)&&D.push({value:S.letterSpacingPx/rt,weight:O})}let U=I.length>0?ht(I):1.7,W=Math.max(1.1,Math.min(2.6,Math.round(U*20)/20)),X=G.length>0?ht(G):1.15,j=Math.max(0,Math.min(2.2,Math.round(X*20)/20)),F=D.length>0?ht(D):0,Z=Math.max(-.04,Math.min(.24,Math.round(F*100)/100)),Y="epub-default",Q=0;for(let[S,O]of Object.entries(k))O>Q&&(Y=S,Q=O);return{hasProse:!0,fontSizePx:h,fontWeight:w,fontItalic:M>b*.6,fontUnderline:E>b*.6,textShadow:m,lineHeight:W,paragraphSpacingEm:j,letterSpacingEm:Z,textAlign:Y,hyphenation:C>b*.5}}var Yt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',St=`:root #bf-page-frame #bf-reader-content div${Yt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,io=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,so=new Set(["p","li","dd","dt","td","blockquote","div"]);function We(n,c,m=1,l=1){let b=Math.max(10,Math.min(36,Number.isFinite(c)?c:18)),x=Ut(b,1,m,l),g=Number.isFinite(n)?n:x;return Math.round((g-x)*10)/10}function vt(n,c,m=1,l=1,b=8,x=96){let g=Math.max(4,Math.min(120,Number.isFinite(n)?n:18)),h=Math.max(.75,Math.min(1.35,Number.isFinite(m)?m:1)),T=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),v=Math.abs(h-T)>.03?h/T:1,w=Number.isFinite(c)?c:0,M=Math.max(b,Math.min(x,g*v+w));return Math.round(M*10)/10}function ze(n,c){let m=(n.tagName||"").toLowerCase();if(!so.has(m)||m==="div"&&!n.isLeafBlock||n.hasExplicitInlineFontSize||n.semanticHints&&io.test(n.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(c)?c:18));return!(n.origCssPx>=l+1.25||n.origCssPx<=l-1.25&&n.textLength<240)}function Ve(n){return n?`
      :root #bf-page-frame #bf-reader-content p,
      ${St},
      :root #bf-page-frame #bf-reader-content li,
      :root #bf-page-frame #bf-reader-content dd,
      :root #bf-page-frame #bf-reader-content dt,
      :root #bf-page-frame #bf-reader-content td,
      :root #bf-page-frame #bf-reader-content blockquote {
        font-size: var(--bf-font-size);
      }
      :root #bf-page-frame #bf-reader-content small,
      :root #bf-page-frame #bf-reader-content sub,
      :root #bf-page-frame #bf-reader-content sup {
        line-height: 1 !important;
      }`:""}function qe(n,c,m){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${St} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${n}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${c}
        ${m?"text-decoration: underline !important;":""}
      }`}function Ge(n,c){return n==="VERTICAL_SCROLL"?c?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":c?"bfChapterEnterNext":"bfChapterEnterPrev"}function Ie(n){return(n||"").replace(/\s+/g," ").trim()}function Ue(n){return(n||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function Ye(n,c,m,l){let b=Ie(m);if(!b||!Array.isArray(n)||n.length===0)return null;let x=null;for(let g of n)if(!(!g||g.enabled===!1)&&!(l&&l.has(g.id))&&Ie(g.originalText)===b){if(g.elementPath&&c&&g.elementPath===c)return g;x||(x=g)}return x}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let c=1,m=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",b=0,x=0,g=0,h=1,T=[0],v=null,w=null,M=null,E=null,C=null,k=null,I=null,G="",D=24,U=24,W=24,X=24,j=null,F=!1,Z=!1,Y="",Q=null,S=null,O="",ot="[]",rt="[]",Jt="[]",Kt="false:false",Lt="false:false:false",Xt=!1,At=!0,nt=18,jt=null,Zt=null,gt=new WeakMap,kt=[],pt=new WeakMap,bt=[];function z(){let t=window.visualViewport,r=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(r?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,a=(r?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,a)}}function K(t,r){try{let o=JSON.stringify({schema:c,sessionId:m,type:t,payload:r});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function Rt(){if(bt.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(r=>{let o=r;o.tagName.toLowerCase()==="style"&&bt.push({el:o,text:o.textContent||""})})}function Qt(){try{let t=document.body||document.documentElement;if(!t)return 1;let r=document.createElement("span");r.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),r.textContent="M",t.appendChild(r);let o=Number.parseFloat(window.getComputedStyle(r).fontSize||"100");t.removeChild(r);let a=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,a))}catch{return 1}}let Je="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Ke=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Xe=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function je(t,r){let o=[],a=t,e=0;for(;a&&a!==r&&e<3;){typeof a.className=="string"&&a.className&&o.push(a.className),a.id&&o.push(a.id);let s=a.getAttribute("role");s&&o.push(s);let i=a.getAttribute("epub:type");i&&o.push(i),a=a.parentElement,e+=1}return o.join(" ")}function Ze(){for(let t of kt)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function Qe(t,r,o,a){let e=Math.max(.5,Math.min(2,Number.isFinite(r)?r:1)),s=[],i=new WeakMap,p=t.querySelectorAll(Je);for(let d=0;d<p.length;d++){let u=p[d];if(u.hasAttribute("data-bf-glossary")||u.hasAttribute("data-bf-ann")||u.hasAttribute("data-bf-bionic")||u.hasAttribute("data-bf-firstword")||u.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let f=u.tagName.toLowerCase(),P=window.getComputedStyle(u),L=Number.parseFloat(P.fontSize||"");if(!Number.isFinite(L)||L<1)continue;let y=Math.round(L/e*100)/100,N=u.style.getPropertyValue("font-size"),A=u.style.getPropertyPriority("font-size"),R=!!N;if(Ke.has(f)){let B=!u.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img"),_=(u.textContent||"").replace(/\s+/g," ").trim().length,q=je(u,t),H=ze({tagName:f,origCssPx:y,textLength:_,hasExplicitInlineFontSize:R,semanticHints:q,isLeafBlock:B},o),$=!H&&y<o?8:9;i.set(u,y),s.push({el:u,tagName:f,origCssPx:y,origInlineFontSize:N,origInlinePriority:A,isUnifiedProse:H,minPx:$})}else{let B=o,_=u.parentElement;for(;_&&_!==t;){let mt=i.get(_);if(mt!==void 0){B=mt;break}_=_.parentElement}let q=`${typeof u.className=="string"?u.className:""} ${u.id||""} ${u.getAttribute("role")||""} ${u.getAttribute("epub:type")||""}`,H=Xe.test(q),$=f==="small"||f==="sub"||f==="sup";if(!$&&!R&&!H&&Math.abs(y-B)<.75)continue;let ct=y<o||$?8:9;i.set(u,y),s.push({el:u,tagName:f,origCssPx:y,origInlineFontSize:N,origInlinePriority:A,isUnifiedProse:!1,minPx:ct})}}kt=s,jt=a}function tn(t,r,o,a){let e=We(t,nt,r,o),s=a&&Math.abs(e)<.05;for(let i of kt){if(!i.el.isConnected)continue;if(s){if(i.isUnifiedProse&&Math.abs(i.origCssPx-nt)>=.4){let u=vt(nt,0,r,o,i.minPx,96);i.el.style.setProperty("font-size",`${u}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}else if(!i.isUnifiedProse&&At&&(i.tagName==="p"||i.tagName==="li"||i.tagName==="dd"||i.tagName==="dt"||i.tagName==="td"||i.tagName==="blockquote"||i.tagName==="div")&&Math.abs(i.origCssPx-nt)>=.5){let u=vt(i.origCssPx,0,r,o,i.minPx,96);i.el.style.setProperty("font-size",`${u}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}else i.el.hasAttribute("data-bf-fs-shifted")&&(i.origInlineFontSize?i.el.style.setProperty("font-size",i.origInlineFontSize,i.origInlinePriority||""):i.el.style.removeProperty("font-size"),i.el.removeAttribute("data-bf-fs-shifted"));continue}let p=i.isUnifiedProse?nt:i.origCssPx,d=vt(p,e,r,o,i.minPx,96);i.el.style.setProperty("font-size",`${d}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}}function te(t=!0,r=!0){let o=V();Rt();let a=Qt(),e=bt.some(u=>$e(u.text));if(!e){let u=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),f=Math.min(40,u.length);for(let P=0;P<f;P++){let L=window.getComputedStyle(u[P]).textShadow;if(L&&L!=="none"){e=!0;break}}}let s=[],i=o.querySelectorAll("p, li, blockquote, dd");for(let u=0;u<i.length&&s.length<24;u++){let f=i[u];(f.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(f)}if(s.length<24){let u=o.querySelectorAll(`div${Yt}`);for(let f=0;f<u.length&&s.length<24;f++){let P=u[f];if(P.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(P.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(P)}}let p=s.map(u=>{let f=window.getComputedStyle(u),P=(u.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(f.fontSize||"18")||18,y=Number.parseInt(f.fontWeight||"400",10)||400,N=f.fontStyle==="italic"||f.fontStyle==="oblique",R=(f.textDecorationLine||f.textDecoration||"").toLowerCase().includes("underline"),B=Number.parseFloat(f.lineHeight||""),_=Number.isFinite(B)&&B>0?B:null,q=Number.parseFloat(f.marginBottom||"0")||0,H=Number.parseFloat(f.letterSpacing||"0"),$=Number.isFinite(H)?H:0,ct=(f.hyphens||f.webkitHyphens||"").toLowerCase();return{chars:P,fontSizePx:L,fontWeight:y,isItalic:N,isUnderline:R,lineHeightPx:_,marginBottomPx:q,letterSpacingPx:$,textAlign:f.textAlign||"start",hyphenAuto:ct==="auto"}}),d=De(p,a,e);At=d.hasProse,nt=d.fontSizePx,Qe(o,a,nt,r),t&&K("epubCss",{hasProse:d.hasProse,fontSizePx:d.fontSizePx,fontWeight:d.fontWeight,fontItalic:d.fontItalic,fontUnderline:d.fontUnderline,textShadow:d.textShadow,lineHeight:d.lineHeight,paragraphSpacingEm:d.paragraphSpacingEm,letterSpacingEm:d.letterSpacingEm,textAlign:d.textAlign,hyphenation:d.hyphenation,zoomScale:a})}function V(){if(E&&document.body.contains(E))return M=document.getElementById("bf-page-frame"),E;let t=document.getElementById("bf-reader-content");if(t)return E=t,t.classList.add("bookflow-reader-prose"),M=document.getElementById("bf-page-frame"),t;let r=document.createElement("div");r.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return r.appendChild(o),document.body.appendChild(r),M=r,E=o,Rt(),o}function en(){if(C&&C.parentNode===document.body)return C;let t=document.getElementById("bf-end-spacer");if(t)return C=t,t;let r=document.createElement("div");return r.id="bf-end-spacer",r.setAttribute("aria-hidden","true"),r.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(r),C=r,r}function nn(){if(v&&v.parentNode)return v;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),v=t,t}function on(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function et(t,r){let o=t.querySelectorAll(`span[${r}]`);o.length!==0&&(o.forEach(a=>{let e=a.parentNode;if(e){if(r==="data-bf-glossary"){let s=a.getAttribute("data-bf-orig");if(s!==null){e.replaceChild(document.createTextNode(s),a);return}}for(;a.firstChild;)e.insertBefore(a.firstChild,a);e.removeChild(a)}}),t.normalize())}function ee(t,r){let o=[],a=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),e=a.nextNode();for(;e;){let s=e.parentElement;s&&e.nodeValue&&e.nodeValue.trim().length>0&&!s.closest(r)&&o.push(e),e=a.nextNode()}return o}function rn(t,r){if(et(t,"data-bf-glossary"),!r||r==="[]")return;let o=[];try{let s=JSON.parse(r);Array.isArray(s)&&(o=s)}catch{return}let a=Oe(o);if(a.length===0)return;let e=ee(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let s of e){let i=s.nodeValue||"",p=_e(i,a);if(p.length===1&&p[0].ruleId===null)continue;let d=s.parentNode;if(!d)continue;let u=document.createDocumentFragment();for(let f of p)if(f.ruleId===null)f.text&&u.appendChild(document.createTextNode(f.text));else{let P=document.createElement("span");P.setAttribute("data-bf-glossary",f.ruleId),P.setAttribute("data-bf-orig",f.originalText??""),P.className="bf-glossary-term",P.textContent=f.text,u.appendChild(P)}d.replaceChild(u,s)}}let an="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",Nt="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Bt(t,r){let o=a=>{if(a.nodeType===Node.TEXT_NODE)return(a.nodeValue||"").replace(/\s+/g," ");if(a.nodeType!==Node.ELEMENT_NODE)return"";let e=a,s=e.tagName.toLowerCase();if(s==="script"||s==="style")return"";if(s==="br")return`
`;if(r&&e.hasAttribute("data-bf-glossary"))return e.getAttribute("data-bf-orig")??(e.textContent||"");let i="";for(let p=0;p<e.childNodes.length;p++)i+=o(e.childNodes[p]);return i};return o(t).split(`
`).map(a=>a.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function sn(t){let r=[],o=t.querySelectorAll(an);for(let a=0;a<o.length;a++){let e=o[a];e===t||e.closest("script, style, svg")||e.querySelector(Nt)||r.push(e)}return r}function ln(t,r){let o=r;for(;o&&o!==t&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE){let a=o,e=a.tagName.toLowerCase();if((e==="p"||e==="blockquote"||e==="li"||e==="dd"||e==="dt"||/^h[1-6]$/.test(e))&&!a.querySelector(Nt)||e==="div"&&!a.querySelector(Nt))return a}o=o.parentNode}return null}function cn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(o=>{let a=o,e=gt.get(a);e&&(a.innerHTML=e.origHtml),a.removeAttribute("data-bf-para-edit"),a.classList.remove("bf-para-edited")})}function mn(t,r){if(cn(t),!r||r==="[]")return;let o=[];try{let i=JSON.parse(r);Array.isArray(i)&&(o=i)}catch{return}let a=o.filter(i=>!!(i&&i.enabled!==!1&&i.originalText));if(a.length===0)return;let e=sn(t),s=new Set;for(let i of e){let p=gt.get(i);if(!p){if(p={origHtml:i.innerHTML,origText:Bt(i,!0),elementPath:xt(i)},!p.origText)continue;gt.set(i,p)}let d=Ye(a,p.elementPath,p.origText,s);if(!d)continue;s.add(d.id);let u=Ue(d.editedText),f=document.createDocumentFragment();u.split(`
`).forEach((L,y)=>{y>0&&f.appendChild(document.createElement("br")),L.length>0&&f.appendChild(document.createTextNode(L))}),i.textContent="",i.appendChild(f),i.setAttribute("data-bf-para-edit",d.id),i.classList.add("bf-para-edited")}}function un(t,r){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${r})`;let a=parseInt(o.slice(0,2),16),e=parseInt(o.slice(2,4),16),s=parseInt(o.slice(4,6),16);return`rgba(${a}, ${e}, ${s}, ${r})`}function dn(t,r){if(et(t,"data-bf-ann"),!r||r==="[]")return;let o=[];try{let e=JSON.parse(r);Array.isArray(e)&&(o=e)}catch{return}if(o.length===0)return;let a=ee(t,"script, style, [data-bf-ann]");if(a.length!==0)for(let e of o){let s=(e.quoteExact||"").trim();if(s)for(let i=0;i<a.length;i++){let p=a[i],d=p.nodeValue||"",u=d.indexOf(s);if(u===-1)continue;let f=p.parentNode;if(!f)break;let P=document.createDocumentFragment(),L=u>0?document.createTextNode(d.slice(0,u)):null;L&&P.appendChild(L);let y=document.createElement("span");y.setAttribute("data-bf-ann",e.id),y.className=`bf-ann bf-ann-${e.style||"fill"}`,e.style==="underline"?(y.style.borderBottom=`2px solid ${e.colorHex||"#F59E0B"}`,y.style.paddingBottom="1px"):e.style==="strike"?(y.style.textDecoration="line-through",y.style.textDecorationColor=e.colorHex||"#F59E0B",y.style.textDecorationThickness="2px"):e.style==="wavy"?(y.style.textDecoration="underline wavy",y.style.textDecorationColor=e.colorHex||"#F59E0B"):(y.style.backgroundColor=un(e.colorHex||"#FACC15",.34),y.style.borderRadius="3px",y.style.padding="0 1px"),e.note&&e.note.trim().length>0&&y.setAttribute("data-bf-has-note","1"),y.textContent=d.slice(u,u+s.length),P.appendChild(y);let N=u+s.length<d.length?document.createTextNode(d.slice(u+s.length)):null;N&&P.appendChild(N),f.replaceChild(P,p);let A=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&A.push(L),N&&N.nodeValue&&N.nodeValue.trim().length>0&&A.push(N),a.splice(i,1,...A);break}}}function fn(t,r,o){if(et(t,"data-bf-bionic"),et(t,"data-bf-firstword"),!r&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(e=>{let s=document.createTreeWalker(e,NodeFilter.SHOW_TEXT),i=[],p=s.nextNode();for(;p;){let u=p.parentElement;u&&p.nodeValue&&p.nodeValue.trim()&&!u.closest('pre, code, script, style, a[role="doc-noteref"]')&&i.push(p),p=s.nextNode()}let d=!1;for(let u of i){let f=u.nodeValue||"",P=u.parentNode;if(!P)continue;let L=f.split(/(\s+)/),y=document.createDocumentFragment(),N=!1;for(let A of L){if(!A||/^\s+$/.test(A)){y.appendChild(document.createTextNode(A));continue}let R=A.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!d&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(A)){d=!0,N=!0;let B=document.createElement("span");B.setAttribute("data-bf-firstword","1"),B.style.fontWeight="700",B.style.color="var(--bf-link)",B.textContent=A,y.appendChild(B);continue}if(r&&R){N=!0;let B=R[1],_=R[2],q=R[3],H=_.length<=3?1:Math.ceil(_.length*.48);B&&y.appendChild(document.createTextNode(B));let $=document.createElement("span");$.setAttribute("data-bf-bionic","1"),$.style.fontWeight="700",$.textContent=_.slice(0,H),y.appendChild($),y.appendChild(document.createTextNode(_.slice(H)+q));continue}y.appendChild(document.createTextNode(A))}N&&P.replaceChild(y,u)}})}function hn(t){Rt();for(let o of bt)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function gn(t,r,o){t.querySelectorAll("[style]").forEach(e=>{let s=e;if(s.hasAttribute("data-bf-ann")||s.hasAttribute("data-bf-bionic")||s.hasAttribute("data-bf-firstword"))return;if(o)s.style.removeProperty("color"),s.style.removeProperty("background-color");else if(r){let p=(s.style.color||"").trim().toLowerCase();(p==="black"||p==="#000"||p==="#000000"||p.startsWith("rgb(0,"))&&s.style.removeProperty("color")}let i=(s.style.fontSize||"").trim().toLowerCase();(i==="0"||i==="0px"||i==="0pt"||i==="0em")&&s.style.removeProperty("font-size"),(s.style.position==="fixed"||s.style.position==="absolute")&&(s.style.position="static")})}function pn(t,r){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(a=>{let e=a;if(!(e.hasAttribute("data-bf-ann")||e.hasAttribute("data-bf-bionic")||e.hasAttribute("data-bf-firstword"))&&!e.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(r){let s=pt.get(e);s&&(s.margin?e.style.setProperty("margin",s.margin):(s.marginTop&&e.style.setProperty("margin-top",s.marginTop),s.marginBottom&&e.style.setProperty("margin-bottom",s.marginBottom)),s.lineHeight&&e.style.setProperty("line-height",s.lineHeight),pt.delete(e))}else{if(pt.has(e)||pt.set(e,{lineHeight:e.style.getPropertyValue("line-height"),marginTop:e.style.getPropertyValue("margin-top"),marginBottom:e.style.getPropertyValue("margin-bottom"),marginLeft:e.style.getPropertyValue("margin-left"),marginRight:e.style.getPropertyValue("margin-right"),margin:e.style.getPropertyValue("margin")}),e.style.removeProperty("line-height"),e.style.getPropertyValue("margin")){let s=e.style.getPropertyValue("margin-left"),i=e.style.getPropertyValue("margin-right");e.style.removeProperty("margin"),s&&e.style.setProperty("margin-left",s),i&&e.style.setProperty("margin-right",i)}e.style.removeProperty("margin-top"),e.style.removeProperty("margin-bottom")}})}function ne(t){let r={...t};delete r.targetPage,delete r.scrollToEnd,j=r,x+=1;let o=l;t.mode&&(l=t.mode);let a=document.documentElement,e=V(),s=nn(),i=on(),p=t.customFontsCss||"";p!==Y&&(i.textContent=p,Y=p);let d=!!(t.usePublisherStyles??!0);Q!==d&&(hn(d),Q=d,S=null),jt!==d&&(Ze(),s.textContent="",S=null,te(!1,d));let{vw:u,vh:f}=z(),P=Math.max(4,Number(t.marginHorizontalPx??24)),L=Math.max(4,Number(t.marginVerticalPx??24)),y=Math.max(4,Number(t.marginLeftPx??P)),N=Math.max(4,Number(t.marginRightPx??P)),A=Math.max(4,Number(t.marginTopPx??L)),R=Math.max(4,Number(t.marginBottomPx??L));D=Math.round((A+R)/2),U=y,W=A,X=R;let B=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),_=Math.max(.7,Math.min(2,Number(t.fontScale??1))),q=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),H=S??(S=Qt()),$=Ut(B,_,q,H),ct=Math.max(300,Math.min(800,Number(t.fontWeight??400))),mt=!!(t.fontItalic??!1),se=!!(t.fontUnderline??!1),Sn=!!(t.textShadow??!0),vn=!!(t.fontSmoothing??!0),Ln=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),An=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),kn=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),le=t.textAlign||"epub-default",ce=le!=="epub-default",me=!!t.isEpubDefault,ut=!!(t.preservePublisherTypography??(me&&d)),Rn=t.fontFamilyCss||"Literata, Georgia, serif",Nn=t.backgroundColor||"#F7F3EA",Bn=t.textColor||"#231F1A",In=t.linkColor||"#1D4ED8",st=!!(t.isDarkTheme??!1),_t=!!(t.overridePublisherColors??!0),ue=!!(t.hyphenation??!1),On=!!(t.indentFirstLine??!1),_n=!!(t.trimBlankLines??!1),Hn=!!(t.twoColumnOnWide??!1),Ht=!!(t.invertImageInDarkMode??!1),Ft=!!(t.transparentImageBackground??!1),Fn=!!(t.hasBackgroundTexture??!1),$t=Ce({viewportWidthPx:u,marginLeftPx:y,marginRightPx:N,twoColumnOnWide:Hn});a.style.setProperty("--bf-bg",Nn),a.style.setProperty("--bf-fg",Bn),a.style.setProperty("--bf-link",In),a.style.setProperty("--bf-font-family",Rn),a.style.setProperty("--bf-font-size",`${$}px`),a.style.setProperty("--bf-font-weight",String(ct)),a.style.setProperty("--bf-line-height",String(Ln)),a.style.setProperty("--bf-para-gap",`${An}em`),a.style.setProperty("--bf-letter-spacing",`${kn}em`),a.style.setProperty("--bf-margin-h",`${P}px`),a.style.setProperty("--bf-margin-v",`${L}px`),a.style.setProperty("--bf-text-align",ce?le:"start");let Dt=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",$n=l==="PROTO_B_CONTROLLED_LAYOUT";e.style.transform="",M&&(M.style.height=""),G="";let Dn=_t?`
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
      }`:"",de=Dt?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${u}px !important;
        height: ${f}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        position: relative !important;
        transform: none !important;
        max-width: none !important;
        min-width: 0 !important;
        width: auto !important;
        height: ${f}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${f}px !important;
        padding: ${A}px ${N}px ${R}px ${y}px !important;
        column-width: ${$t.columnWidthPx}px !important;
        column-gap: ${$t.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
      }`:$n?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(u)}px !important;
        height: ${Math.round(f)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${A}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(f)-A-R)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${N}px 0 ${y}px !important;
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
        padding: ${A}px ${N}px ${R}px ${y}px !important;
        overflow-x: hidden;
      }`,Wn=Math.max(160,Math.floor(f)-A-R-24),Wt=Dt?`${$t.contentMaxWidthPx}px`:"100%",fe=Fn?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",dt=me?"":"font-family: var(--bf-font-family) !important;",ft=ce?"text-align: var(--bf-text-align) !important;":"",zn=mt?"font-style: italic !important;":"font-style: normal !important;",he=mt?"font-style: italic !important;":"",ge=se?"text-decoration: underline !important;":"text-decoration: none;",pe=He(Sn,st),wt=Fe(vn),Vn=On?"#bf-reader-content p { text-indent: 1.6em !important; }":"",qn=_n?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Gn=Math.abs(q-H)>.03?`font-size: ${(q/H*100).toFixed(2)}%;`:"",Un=Ve(At),Yn=qe(dt,he,se),Jn=ut?`
      html {
        ${Gn}
      }
      html, body {
        ${fe}
        color: var(--bf-fg);
        ${wt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${ue?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${de}
      #bf-reader-content {
        ${wt}
        ${ft}
      }
      ${Un}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${ft}
        text-wrap: balance;
      }
      ${pe}
      `:`
      html, body {
        ${fe}
        color: var(--bf-fg);
        ${dt}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${wt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${ue?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${de}
      #bf-reader-content {
        ${dt}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${wt}
        ${ft}
        ${ge}
      }
      #bf-reader-content p,
      ${St},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${dt}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${ft}
        ${zn}
        ${ge}
      }
      ${Yn}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${dt}
        ${ft}
        ${he}
        text-wrap: balance;
      }
      ${d?"":`
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      `}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${pe}
      `;s.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Jn}
      ${Vn}
      ${qn}
      #bf-reader-content figure {
        max-width: ${Wt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Wn}px !important;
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
        ${d?"":"font-size: 0.88em;"}
        max-width: ${Wt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Wt} !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      .bf-glossary-term {
        border-bottom: 1px dashed var(--bf-link);
      }
      .bf-para-edited {
        border-left: 2px solid var(--bf-link);
        padding-left: 8px;
      }
      @keyframes bfChapterEnterNext {
        from { opacity: 0; transform: translate3d(20px, 0, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterPrev {
        from { opacity: 0; transform: translate3d(-20px, 0, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterVerticalNext {
        from { opacity: 0.25; transform: translate3d(0, 44px, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterVerticalPrev {
        from { opacity: 0.25; transform: translate3d(0, -44px, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterOpacity {
        from { opacity: 0; }
        to { opacity: 1; }
      }
      ${Dn}
    `;let be=`${st}:${_t}`;be!==O&&(gn(e,st,_t),O=be),Zt!==ut&&(pn(e,ut),Zt=ut),tn($,q,H,ut);let zt=t.paragraphEditsJson||"[]",Vt=t.glossaryJson||"[]",qt=t.annotationsJson||"[]",xe=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,ye=zt!==rt;ye&&(et(e,"data-bf-bionic"),et(e,"data-bf-firstword"),et(e,"data-bf-ann"),et(e,"data-bf-glossary"),mn(e,zt),rt=zt);let Me=ye||Vt!==ot,Ee=Me||qt!==Jt,Kn=Ee||xe!==Kt;Me&&(rn(e,Vt),ot=Vt),Ee&&(dn(e,qt),Jt=qt),Kn&&(fn(e,!!t.bionicReading,!!t.highlightFirstWord),Kt=xe);let Gt=`${st}:${Ft}:${Ht}`,we=Ft||st&&Ht;if(Gt!==Lt&&(we||Xt)){Lt=Gt,Xt=we;let Xn=x;Be(e,{transparentImageBackground:Ft,invertImageInDarkMode:Ht,isDarkTheme:st},()=>{if(Xn!==x)return;let Pe=Pt(F,Z);at(Pe?Number.MAX_SAFE_INTEGER:g,!1,Pe)})}else Lt=Gt;!Dt&&!t.scrollToEnd&&(o!==l||t.targetPage===0)&&window.scrollTo(0,0),bn(x),xn(e,x)}function bn(t){let r=document.fonts;!r||!r.ready||r.status==="loaded"||r.ready.then(()=>{if(t!==x)return;let o=Pt(F,Z);at(o?Number.MAX_SAFE_INTEGER:g,!o,o)}).catch(()=>{})}function xn(t,r){t.querySelectorAll("img").forEach(a=>{let e=a;if(e.complete||e.dataset.bfLoadBound==="1")return;e.dataset.bfLoadBound="1";let s=()=>{if(r!==x)return;let i=Pt(F,Z);at(i?Number.MAX_SAFE_INTEGER:g,!1,i)};e.addEventListener("load",s,{once:!0}),e.addEventListener("error",s,{once:!0})})}let yn=new Set(["img","svg","table","figure","pre"]),oe="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Mn(t){let r=[],o=t.querySelectorAll(oe),a=t.getBoundingClientRect(),e=I??(I=document.createRange());for(let s=0;s<o.length;s++){let i=o[s],p=i.tagName.toLowerCase();if(yn.has(p)){let u=i.getBoundingClientRect();u.height>0&&r.push({top:u.top-a.top,bottom:u.bottom-a.top});continue}if((p==="blockquote"||p==="li")&&i.querySelector(oe))continue;try{e.selectNodeContents(i);let u=e.getClientRects();if(u.length>0){for(let f=0;f<u.length;f++){let P=u[f];P.height>0&&P.width>0&&r.push({top:P.top-a.top,bottom:P.bottom-a.top})}continue}}catch{}let d=i.getBoundingClientRect();d.height>0&&r.push({top:d.top-a.top,bottom:d.bottom-a.top})}try{e.collapse(!0)}catch{}return r}function re(t,r,o){let a=V(),e=Math.max(120,Math.floor(o)-W-X),s=r[t]??0,i=t+1<r.length?r[t+1]:s+e,p=Math.max(1,Math.min(e,i-s+2));M&&M.style.setProperty("height",`${p}px`,"important"),a.style.transform=`translate3d(0, -${s}px, 0)`}function at(t,r=!1,o=!1){let a=performance.now(),{vw:e,vh:s}=z(),i=V(),p=en();p.style.display="none";let d=1,u=0,f=[];if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let A=Math.max(e,document.documentElement.scrollWidth,i.scrollWidth);d=Se(A,e),f=[];let R=o?Math.max(0,d-1):t??g;u=tt(R,d),p.style.display="block",p.style.left=`${ve(d,e)}px`,window.scrollTo({left:u*e,top:0,behavior:"auto"})}else if(l==="PROTO_B_CONTROLLED_LAYOUT"){let A=Math.max(120,Math.floor(s)-W-X);i.style.transform="";let R=Math.max(A,i.scrollHeight),B=Mn(i);f=Te(B,A,R),d=Math.max(1,f.length);let _=o?Math.max(0,d-1):t??g;u=tt(_,d),re(u,f,s)}else{let A=Math.max(s,document.documentElement.scrollHeight,i.scrollHeight);if(f=[],d=Math.max(1,Math.ceil(A/s)),o){let R=Math.max(0,A-s);window.scrollTo({top:R,left:0,behavior:"auto"}),u=Math.max(0,d-1)}else if(typeof t=="number"&&t>0){let R=tt(t,d),B=Math.max(0,A-s),_=R>=d-1?B:R*s;window.scrollTo({top:_,left:0,behavior:"auto"}),u=R}else u=tt(Math.round((window.scrollY||0)/s),d)}let P=`${l}:${d}:${Math.round(e*100)}x${Math.round(s*100)}:${f.length}:${f[f.length-1]??0}`;if(r&&P===G&&!o)return;G=P,b+=1,h=d,g=u,T=f;let L=Math.round((performance.now()-a)*100)/100,y=i.querySelector("p")||i,N=window.getComputedStyle(y);K("layout",{mode:l,layoutVersion:b,pageCount:h,currentPage:g,viewportWidth:Math.round(e),viewportHeight:Math.round(s),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:T,measureMs:L,computedSample:{fontSizePx:Number.parseFloat(N.fontSize||"18")||18,lineHeightPx:Number.parseFloat(N.lineHeight||"27")||27,fontWeight:Number.parseInt(N.fontWeight||"400",10)||400}}),it()}function xt(t){let r=[],o=t,a=V();for(;o&&o!==a&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let e=o,s=e.parentNode.children,i=0;for(let p=0;p<s.length;p++)if(s[p]===e){i=p;break}r.unshift(`${e.tagName.toLowerCase()}[${i}]`)}o=o.parentNode}return r.join("/")||"root"}let En="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",wn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function ae(t,r,o){let a=t.querySelectorAll(En),e=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",s=Math.max(4,Math.min(o*.4,W+4)),i=Math.max(4,Math.min(r*.4,U+4));for(let p=0;p<a.length;p++){let d=a[p],u=d.tagName.toLowerCase();if((u==="blockquote"||u==="li")&&d.querySelector(wn))continue;let f=d.getBoundingClientRect();if(!(f.width<=0||f.height<=0)){if(e){if(f.right>i&&f.left<r-4&&f.bottom>0&&f.top<o)return d}else if(f.bottom>s&&f.top<o-4)return d}}return null}function Pn(){let t=V(),{vw:r,vh:o}=z(),a=Math.min(r-24,Math.max(48,U+16)),e=Math.min(o-24,W+28),s="",i="root",p,d=ae(t,r,o);if(d)i=xt(d),d.id&&(p=d.id),s=(d.textContent||"").trim();else{let y=document.elementFromPoint(a,e);y&&y!==t&&t.contains(y)&&(i=xt(y),y.id&&(p=y.id),s=(y.textContent||"").trim())}let u=s.replace(/\s+/g," ").trim(),f=u.slice(0,64),P=u.slice(64,96),L=h<=1?0:Math.min(1,Math.max(0,g/(h-1)));if(l==="VERTICAL_SCROLL"){let y=Math.max(0,document.documentElement.scrollHeight-o);L=y<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/y))}return{elementPath:i,elementId:p,textOffset:0,quotePrefix:"",quoteExact:f,quoteSuffix:P,chapterProgress:L}}function it(){k=Pn();let{vw:t,vh:r}=z();K("location",{anchor:k,progressInChapter:k.chapterProgress,pageHint:{index:g,pageCount:h,layoutVersion:b,viewportWidth:Math.round(t),viewportHeight:Math.round(r)}})}function yt(t){let{vw:r,vh:o}=z();if(g=tt(t,h),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:g*r,top:0,behavior:"auto"});else if(l==="PROTO_B_CONTROLLED_LAYOUT")re(g,T,o);else{let a=Math.max(0,document.documentElement.scrollHeight-o),e=g>=h-1?a:g*o;window.scrollTo({top:e,left:0,behavior:"auto"})}it()}function Tn(t){if(!t||t==="root")return null;let r=V(),o=t.split("/").filter(Boolean);for(let a of o){let e=a.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!e)return null;let s=Number.parseInt(e[2],10),i=r.children[s];if(!i)return null;r=i}return r}function Cn(t){let r=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?Tn(t.elementPath):null);if(!r){if(typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:a}=z(),e=Math.max(0,document.documentElement.scrollHeight-a);window.scrollTo({top:Math.round(t.chapterProgress*e),left:0,behavior:"auto"}),it()}else h>1&&yt(Math.round(t.chapterProgress*(h-1)));return}let{vw:o}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let e=r.getBoundingClientRect().left+(window.scrollX||0),s=tt(Math.floor(e/o),h);yt(s)}else if(l==="PROTO_B_CONTROLLED_LAYOUT"){let a=V();a.style.transform="";let e=a.getBoundingClientRect(),s=r.getBoundingClientRect().top-e.top,i=0;for(let p=0;p<T.length&&T[p]<=s+12;p++)i=p;yt(i)}else r.scrollIntoView({behavior:"auto",block:"start"})}function It(t){try{let r=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!r||typeof r!="object"||Le(m,r.sessionId))return;switch(r.type){case"applyStyle":F=!!r.payload?.scrollToEnd,Z=!1,ne(r.payload||{}),at(r.payload?.targetPage,!1,F);break;case"measure":at(r.payload?.targetPage);break;case"goToPage":F=!1,yt(Number(r.payload?.index??0));break;case"goToEnd":{F=!0,Z=!1;let{vh:o}=z(),a=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:a,left:0,behavior:"auto"}),g=Math.max(0,h-1),it();break}case"goToAnchor":Cn(r.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),K("selection",{active:!1,text:""});break}case"chapterEnter":{let o=V(),a=Math.max(150,Math.min(1200,Number(r.payload?.durationMs??320))),e=l==="PROTO_B_CONTROLLED_LAYOUT"?"bfChapterEnterOpacity":Ge(l,r.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${e} ${a}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{K("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",It),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",It):window.BookFlowBridge.onmessage=It),document.addEventListener("click",t=>{let r=t.target;if(!r)return;let o=r.closest("[data-bf-ann]");if(o){let u=o.getAttribute("data-bf-ann");if(u){K("annotationTapped",{id:u});return}}let a=r.closest("a[href]");if(!a)return;let e=a.getAttribute("href")||"";if(!e.startsWith("#"))return;let s=e.slice(1);if(!s)return;let i=(a.getAttribute("epub:type")||a.getAttribute("role")||"").toLowerCase(),p=(a.textContent||"").trim();if(i.includes("noteref")||i.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(p)||/(?:fn|note|footnote|endnote)/i.test(s)){let u=document.getElementById(s);if(u){t.preventDefault(),t.stopPropagation();let P=((u.closest("aside, li, p, div")||u).textContent||"").trim().slice(0,1200);K("footnoteTapped",{href:e,label:p||"Footnote",inlineHtml:P})}}}),window.addEventListener("touchstart",()=>{Z=!0,F=!1},{passive:!0});let Mt=null;window.addEventListener("scroll",()=>{Mt!==null&&window.clearTimeout(Mt),Mt=window.setTimeout(()=>{Mt=null;let{vw:t,vh:r}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let o=tt(Math.round((window.scrollX||0)/t),h),a=o*t;Math.abs((window.scrollX||0)-a)>2&&window.scrollTo({left:a,top:0,behavior:"auto"}),o!==g&&(g=o,it())}else if(l==="VERTICAL_SCROLL"){let o=tt(Math.round((window.scrollY||0)/r),h);o!==g&&(g=o),it()}},120)},{passive:!0});let Et=null;window.addEventListener("resize",()=>{Et!==null&&window.clearTimeout(Et),Et=window.setTimeout(()=>{Et=null,S=null;let{vw:t,vh:r}=z(),o=V(),a=l==="VERTICAL_SCROLL",e=a&&window.scrollY||0,s=a?Math.max(0,document.documentElement.scrollHeight-r):0,i=a&&e>0?ae(o,t,r):null,p=i?i.getBoundingClientRect().top:void 0;if(j&&ne(j),a&&e>0){let{vh:d}=z(),u=Math.max(0,document.documentElement.scrollHeight-d),f=i&&i.isConnected&&p!==void 0?i.getBoundingClientRect().top-p:void 0,P=ke({oldScrollY:e,oldMaxScroll:s,newMaxScroll:u,anchorDeltaPx:f});window.scrollTo({top:P,left:0,behavior:"auto"})}at(a?void 0:g,!0)},80)},{passive:!0});let Ot=null;document.addEventListener("selectionchange",()=>{Ot!==null&&window.clearTimeout(Ot),Ot=window.setTimeout(()=>{let t=window.getSelection(),r=t?t.toString().trim():"";if(!r||!t||t.rangeCount===0){K("selection",{active:!1,text:""});return}let o=t.getRangeAt(0),a=o.getBoundingClientRect(),{vw:e,vh:s}=z(),i=Ae(a,e,s),p=V(),d=ln(p,o.commonAncestorContainer),u=null;if(d){let f=gt.get(d),P=f?f.origText:Bt(d,!0),L=Bt(d,!1),y=f?f.elementPath:xt(d);(P||L)&&(u={elementPath:y,originalText:P.slice(0,16e3),currentText:L.slice(0,16e3)})}K("selection",{active:!0,text:r.slice(0,1200),rect:i,paragraph:u})},90)});function ie(){V(),te(),K("ready",{schema:c})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",ie,{once:!0}):ie()})();})();
