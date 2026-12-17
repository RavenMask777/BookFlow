(()=>{function ge(e,c,m){let a=Math.max(1,Math.floor(c)),g=Math.max(a,Math.ceil(m));if(e.length===0){let M=[0];for(let w=a;w<g;w+=a)M.push(w);return M}let f=!0,p=[],d=-1/0,E=-1/0;for(let M=0;M<e.length;M++){let w=e[M];if(!Number.isFinite(w.top)||!Number.isFinite(w.bottom))continue;let P=w.top<0?0:w.top,R=w.bottom;R<=P||((P<d||P===d&&R<E)&&(f=!1),d=P,E=R,p.push(P===w.top?w:{top:P,bottom:R}))}f||p.sort((M,w)=>M.top-w.top||M.bottom-w.bottom);let v=[0],C=0;for(let M=0;M<p.length;M++){let w=p[M];if(!(w.bottom<=C))for(;w.bottom>C+a;){let P=w.top>C+4?Math.floor(w.top):C+a;if(P<=C||P>=g)break;v.push(P),C=P}}for(;v[v.length-1]+a<g-2;)v.push(v[v.length-1]+a);return v}function pe(e){let c=Math.max(120,Math.floor(e.viewportWidthPx)),m=Math.max(0,Math.floor(e.marginLeftPx)),a=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&c>=700){let f=Math.max(16,m+a),p=Math.max(120,Math.floor((c-m-a-f)/2));return{columnsPerViewport:2,columnWidthPx:p,columnGapPx:f,contentMaxWidthPx:p}}let g=Math.max(120,c-m-a);return{columnsPerViewport:1,columnWidthPx:g,columnGapPx:m+a,contentMaxWidthPx:g}}function be(e,c){let m=Math.max(1,c),g=(Math.max(m,e)-2)/m;return Math.max(1,Math.ceil(g))}function Q(e,c){if(!Number.isFinite(e))return 0;let m=Math.max(0,c-1);return Math.min(m,Math.max(0,Math.round(e)))}function xe(e,c){return!e||!c?!0:e!==c}function ye(e,c,m){let a=Math.max(1,c),g=Math.max(1,m),f=C=>Number.isFinite(C)?Math.min(1,Math.max(0,C)):0,p=f(e.left/a),d=Math.max(p,f(e.right/a)),E=f(e.top/g),v=Math.max(E,f(e.bottom/g));return{left:p,top:E,right:d,bottom:v}}function Me(e){let c=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(c===0)return 0;let m=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(m===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let f=m+e.anchorDeltaPx;return Math.min(c,Math.max(0,Math.round(f)))}let a=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),g=Math.min(1,Math.max(0,m/a));return Math.min(c,Math.max(0,Math.round(g*c)))}function In(e,c,m){if(c<4||m<4||e.length<c*m*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let a=0,g=0,f=0,p=0,d=0,E=Math.max(1,Math.floor(c/64)),v=Math.max(1,Math.floor(m/64)),C=Math.max(2,Math.floor(c*.04)),M=Math.max(2,Math.floor(m*.04));for(let _=0;_<m;_+=v)for(let D=0;D<c;D+=E){let K=(_*c+D)*4,Z=e[K],H=e[K+1],z=e[K+2];if(e[K+3]<20)continue;let G=Math.max(Z,H,z),V=Math.min(Z,H,z),T=G===0?0:(G-V)/G,B=.2126*Z+.7152*H+.0722*z;d++,T>.22&&B>45&&B<225&&p++,(D<C||D>=c-C||_<M||_>=m-M)&&(a++,B>=218&&(T<=.16||G-V<=16)?g++:B<=36&&(T<=.25||G-V<=18)&&f++)}if(a===0||d===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let w=g/a,P=f/a,R=p/d,I=w>=.78&&R<.35,X=P>=.78&&R<.35;return{isTextLikeLightBg:I,isTextLikeDarkBg:X,borderWhiteRatio:w,borderDarkRatio:P}}function Bn(e,c){let m=new Uint8ClampedArray(e.length);for(let a=0;a<e.length;a+=4){let g=e[a],f=e[a+1],p=e[a+2],d=e[a+3];if(d===0){m[a]=0,m[a+1]=0,m[a+2]=0,m[a+3]=0;continue}let E=Math.max(g,f,p),v=Math.min(g,f,p),C=E-v,M=.2126*g+.7152*f+.0722*p;if(c.sourceBgMode==="light"){let w=Math.max(255-g,255-f,255-p),P=d;if(c.transparentBg){if(w<=22&&C<=22)P=0;else if(w<85&&C<40){let R=(w-22)/63;P=Math.round(d*Math.min(1,Math.max(0,R)))}}if(c.targetDarkBg&&P>0)if(C<32){let R=Math.min(1,Math.max(0,(235-M)/215)),I=Math.round(135+R*106);g=I,f=I+2,p=Math.min(255,I+6)}else M<90&&(g=Math.min(255,Math.round(g*1.28+18)),f=Math.min(255,Math.round(f*1.28)),p=Math.min(255,Math.round(p*1.28)));m[a]=g,m[a+1]=f,m[a+2]=p,m[a+3]=P}else{let w=Math.max(g,f,p),P=d;if(c.transparentBg){if(w<=24&&C<=22)P=0;else if(w<80&&C<38){let R=(w-24)/56;P=Math.round(d*Math.min(1,Math.max(0,R)))}}if(!c.targetDarkBg&&P>0&&C<32){let R=Math.min(1,Math.max(0,(M-20)/215)),I=Math.round(110-R*88);g=I,f=I,p=I}m[a]=g,m[a+1]=f,m[a+2]=p,m[a+3]=P}}return m}var Nn=24,we=12*1024*1024,J=new Map,it=0;function On(e,c){let m=J.get(e);if(m!==void 0&&(it=Math.max(0,it-m.length),J.delete(e)),!(c.length>we)){for(;J.size>=Nn||it+c.length>we&&J.size>0;){let a=J.keys().next().value;if(a===void 0)break;let g=J.get(a)||"";J.delete(a),it=Math.max(0,it-g.length)}J.set(e,c),it+=c.length}}function Fn(e){let c=2166136261;for(let m=0;m<e.length;m++)c^=e.charCodeAt(m),c=Math.imul(c,16777619);return(c>>>0).toString(36)}function _n(e,c){return`${c.isDarkTheme?"D":"L"}_${c.transparentImageBackground?"T":"0"}_${c.invertImageInDarkMode?"I":"0"}_${Fn(e)}_${e.length}`}function Ce(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}async function $n(e,c){if(!e||!c.transparentImageBackground&&!(c.isDarkTheme&&c.invertImageInDarkMode))return{src:e,mode:"original"};if(Ce(e))return{src:e,mode:"original"};let m=_n(e,c),a=J.get(m);if(a!==void 0)return J.delete(m),J.set(m,a),{src:a,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let g=await new Promise((M,w)=>{let P=new Image;/^https?:/i.test(e)&&(P.crossOrigin="anonymous"),P.onload=()=>M(P),P.onerror=()=>w(new Error("Image load error")),P.src=e}),f=g.naturalWidth,p=g.naturalHeight;if(f<8||p<8||f>2400||p>2400||f*p>4e6)return{src:e,mode:"original"};let d=document.createElement("canvas");d.width=f,d.height=p;let E=d.getContext("2d",{willReadFrequently:!0});if(!E)return{src:e,mode:"original"};E.drawImage(g,0,0);let v=E.getImageData(0,0,f,p),C=In(v.data,f,p);if(c.transparentImageBackground&&(C.isTextLikeLightBg||C.isTextLikeDarkBg)){let M=Bn(v.data,{targetDarkBg:c.isDarkTheme,transparentBg:!0,sourceBgMode:C.isTextLikeLightBg?"light":"dark"});v.data.set(M),E.putImageData(v,0,0);let w=d.toDataURL("image/png");return On(m,w),{src:w,mode:"transparent-text"}}return c.isDarkTheme&&c.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var wt=0;function Ee(e,c,m){wt+=1;let a=wt,g=Array.from(e.querySelectorAll("img"));if(g.length===0)return;let f=c.transparentImageBackground||c.isDarkTheme&&c.invertImageInDarkMode,p=0;for(let d of g){if(d.getAttribute("data-bf-cover")==="true"||d.closest(".bf-cover-page")){d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed");continue}let E=d.getAttribute("data-bf-orig-src")||d.getAttribute("src")||"";if(!E)continue;if(d.hasAttribute("data-bf-orig-src")||d.setAttribute("data-bf-orig-src",E),!f||Ce(E)){d.getAttribute("src")!==E&&d.setAttribute("src",E),d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed");continue}let v=d.dataset.bfResolvedUrl||d.currentSrc||d.src||E;v&&!v.startsWith("data:image/png")&&(d.dataset.bfResolvedUrl=v);let C=d.dataset.bfResolvedUrl||E;p+=1,$n(C,c).then(M=>{a!==wt||!e.contains(d)||(M.mode==="transparent-text"?(d.removeAttribute("data-bf-invert"),d.setAttribute("data-bf-processed","transparent"),d.setAttribute("src",M.src)):M.mode==="css-invert"?(d.removeAttribute("data-bf-processed"),d.getAttribute("src")!==E&&d.setAttribute("src",E),d.setAttribute("data-bf-invert","true")):(d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed"),d.getAttribute("src")!==E&&d.setAttribute("src",E)))}).finally(()=>{p-=1,p===0&&a===wt&&m&&m()})}}function Hn(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function Ct(e){return!!e&&/[\p{L}\p{N}_]/u.test(e)}function Se(e){return!Array.isArray(e)||e.length===0?[]:e.map((m,a)=>({rule:m,index:a})).filter(({rule:m})=>!!(m&&m.enabled!==!1&&m.originalTerm&&m.originalTerm.length>0)).sort((m,a)=>{let g=a.rule.originalTerm.length-m.rule.originalTerm.length;return g!==0?g:m.index-a.index}).map(({rule:m})=>({rule:m,wholeWord:m.wholeWord!==!1,startsWord:Ct(m.originalTerm[0]),endsWord:Ct(m.originalTerm[m.originalTerm.length-1]),regex:new RegExp(Hn(m.originalTerm),m.caseSensitive?"g":"gi")}))}function Pe(e,c){if(!e||c.length===0)return[{text:e,ruleId:null,originalText:null}];let m=new Array(c.length);for(let f=0;f<c.length;f++)m[f]={start:-1,end:-1,matchedText:""};let a=[],g=0;for(;g<e.length;){let f=-1,p=-1,d=null,E="";for(let v=0;v<c.length;v++){let C=m[v];if(C.start===-2)continue;let M=c[v];if(C.start<g){M.regex.lastIndex=g;let w=M.regex.exec(e),P=!1;for(;w;){let R=w.index,I=R+w[0].length;if(M.wholeWord){let X=!M.startsWord||R===0||!Ct(e[R-1]),_=!M.endsWord||I>=e.length||!Ct(e[I]);if(!X||!_){M.regex.lastIndex=R+1,w=M.regex.exec(e);continue}}C.start=R,C.end=I,C.matchedText=w[0],P=!0;break}if(!P){C.start=-2;continue}}(f===-1||C.start<f||C.start===f&&C.end-C.start>p-f)&&(f=C.start,p=C.end,d=M.rule,E=C.matchedText)}if(d===null||f===-1){if(g===0)return[{text:e,ruleId:null,originalText:null}];a.push({text:e.slice(g),ruleId:null,originalText:null});break}f>g&&a.push({text:e.slice(g,f),ruleId:null,originalText:null}),a.push({text:d.replacementTerm??"",ruleId:d.id,originalText:E}),g=Math.max(p,f+1)}return a.length>0?a:[{text:e,ruleId:null,originalText:null}]}function Wt(e,c,m=1,a=1){let g=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),f=Math.max(.7,Math.min(2,Number.isFinite(c)?c:1)),p=Math.max(.75,Math.min(1.35,Number.isFinite(m)?m:1)),d=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),E=Math.abs(p-d)>.03?p/d:1;return Math.round(g*f*E*10)/10}function Te(e,c){return e?`#bf-reader-content { text-shadow: ${c?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function ve(e){return e?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function Le(e){if(!e)return!1;let c=/text-shadow\s*:\s*([^;!}]+)/gi,m=c.exec(e);for(;m;){let a=m[1].trim().toLowerCase();if(a&&a!=="none"&&a!=="initial"&&a!=="inherit"&&a!=="unset")return!0;m=c.exec(e)}return!1}function Wn(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function ft(e){if(e.length===0)return 0;let c=[...e].sort((g,f)=>g.value-f.value),m=c.reduce((g,f)=>g+Math.max(1,f.weight),0),a=0;for(let g of c)if(a+=Math.max(1,g.weight),a>=m/2)return g.value;return c[c.length-1].value}function ke(e,c=1,m=!1){let a=Math.max(.5,Math.min(2,Number.isFinite(c)?c:1)),g=e.reduce((T,B)=>T+Math.max(0,B.chars),0);if(e.length===0||g<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:m,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let f=e.filter(T=>Number.isFinite(T.fontSizePx)&&T.fontSizePx>0).map(T=>({value:T.fontSizePx/a,weight:Math.max(1,T.chars)})),p=f.length>0?ft(f):18,d=Math.max(10,Math.min(36,Math.round(p))),E=e.filter(T=>Number.isFinite(T.fontWeight)&&T.fontWeight>0).map(T=>({value:T.fontWeight,weight:Math.max(1,T.chars)})),v=E.length>0?ft(E):400,C=Math.max(300,Math.min(800,Math.round(v/100)*100)),M=0,w=0,P=0,R={},I=[],X=[],_=[];for(let T of e){let B=Math.max(1,T.chars);T.isItalic&&(M+=B),T.isUnderline&&(w+=B),T.hyphenAuto&&(P+=B);let et=Wn(T.textAlign);R[et]=(R[et]??0)+B;let nt=Math.max(8,T.fontSizePx);T.lineHeightPx!==null&&Number.isFinite(T.lineHeightPx)&&T.lineHeightPx>0?I.push({value:T.lineHeightPx/nt,weight:B}):I.push({value:1.5,weight:B}),Number.isFinite(T.marginBottomPx)&&T.marginBottomPx>=0&&X.push({value:T.marginBottomPx/nt,weight:B}),Number.isFinite(T.letterSpacingPx)&&_.push({value:T.letterSpacingPx/nt,weight:B})}let D=I.length>0?ft(I):1.7,K=Math.max(1.1,Math.min(2.6,Math.round(D*20)/20)),Z=X.length>0?ft(X):1.15,H=Math.max(0,Math.min(2.2,Math.round(Z*20)/20)),z=_.length>0?ft(_):0,st=Math.max(-.04,Math.min(.24,Math.round(z*100)/100)),G="epub-default",V=0;for(let[T,B]of Object.entries(R))B>V&&(G=T,V=B);return{hasProse:!0,fontSizePx:d,fontWeight:C,fontItalic:M>g*.6,fontUnderline:w>g*.6,textShadow:m,lineHeight:K,paragraphSpacingEm:H,letterSpacingEm:st,textAlign:G,hyphenation:P>g*.5}}var Dt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Et=`:root #bf-page-frame #bf-reader-content div${Dt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Dn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,zn=new Set(["p","li","dd","dt","td","blockquote","div"]);function Re(e,c,m=1,a=1){let g=Math.max(10,Math.min(36,Number.isFinite(c)?c:18)),f=Wt(g,1,m,a),p=Number.isFinite(e)?e:f;return Math.round((p-f)*10)/10}function St(e,c,m=1,a=1,g=8,f=96){let p=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),d=Math.max(.75,Math.min(1.35,Number.isFinite(m)?m:1)),E=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),v=Math.abs(d-E)>.03?d/E:1,C=Number.isFinite(c)?c:0,M=Math.max(g,Math.min(f,p*v+C));return Math.round(M*10)/10}function Ae(e,c){let m=(e.tagName||"").toLowerCase();if(!zn.has(m)||m==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&Dn.test(e.semanticHints))return!1;let a=Math.max(10,Math.min(36,Number.isFinite(c)?c:18));return!(e.origCssPx>=a+1.25||e.origCssPx<=a-1.25&&e.textLength<240)}function Ie(e){return e?`
      :root #bf-page-frame #bf-reader-content p,
      ${Et},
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
      }`:""}function Be(e,c,m){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Et} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${e}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${c}
        ${m?"text-decoration: underline !important;":""}
      }`}function Ne(e,c){return e==="VERTICAL_SCROLL"?c?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":c?"bfChapterEnterNext":"bfChapterEnterPrev"}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let c=1,m=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",a="VERTICAL_SCROLL",g=0,f=0,p=0,d=1,E=[0],v=null,C=null,M=null,w=null,P=null,R=null,I="",X=24,_=24,D=24,K=24,Z=null,H=!1,z=!1,st="",G=null,V=null,T="",B="[]",et="[]",nt="false:false",Pt="false:false:false",zt=!1,Tt=!0,tt=18,Vt=null,qt=null,vt=[],ht=new WeakMap,gt=[];function q(){let t=window.visualViewport,r=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(r?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,s=(r?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,s)}}function j(t,r){try{let o=JSON.stringify({schema:c,sessionId:m,type:t,payload:r});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function Lt(){if(gt.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(r=>{let o=r;o.tagName.toLowerCase()==="style"&&gt.push({el:o,text:o.textContent||""})})}function Ut(){try{let t=document.body||document.documentElement;if(!t)return 1;let r=document.createElement("span");r.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),r.textContent="M",t.appendChild(r);let o=Number.parseFloat(window.getComputedStyle(r).fontSize||"100");t.removeChild(r);let s=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,s))}catch{return 1}}let Oe="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Fe=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),_e=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function $e(t,r){let o=[],s=t,n=0;for(;s&&s!==r&&n<3;){typeof s.className=="string"&&s.className&&o.push(s.className),s.id&&o.push(s.id);let i=s.getAttribute("role");i&&o.push(i);let l=s.getAttribute("epub:type");l&&o.push(l),s=s.parentElement,n+=1}return o.join(" ")}function He(){for(let t of vt)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function We(t,r,o,s){let n=Math.max(.5,Math.min(2,Number.isFinite(r)?r:1)),i=[],l=new WeakMap,h=t.querySelectorAll(Oe);for(let x=0;x<h.length;x++){let u=h[x];if(u.hasAttribute("data-bf-glossary")||u.hasAttribute("data-bf-ann")||u.hasAttribute("data-bf-bionic")||u.hasAttribute("data-bf-firstword")||u.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let b=u.tagName.toLowerCase(),S=window.getComputedStyle(u),A=Number.parseFloat(S.fontSize||"");if(!Number.isFinite(A)||A<1)continue;let y=Math.round(A/n*100)/100,k=u.style.getPropertyValue("font-size"),L=u.style.getPropertyPriority("font-size"),O=!!k;if(Fe.has(b)){let N=!u.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img"),F=(u.textContent||"").replace(/\s+/g," ").trim().length,U=$e(u,t),$=Ae({tagName:b,origCssPx:y,textLength:F,hasExplicitInlineFontSize:O,semanticHints:U,isLeafBlock:N},o),W=!$&&y<o?8:9;l.set(u,y),i.push({el:u,tagName:b,origCssPx:y,origInlineFontSize:k,origInlinePriority:L,isUnifiedProse:$,minPx:W})}else{let N=o,F=u.parentElement;for(;F&&F!==t;){let ct=l.get(F);if(ct!==void 0){N=ct;break}F=F.parentElement}let U=`${typeof u.className=="string"?u.className:""} ${u.id||""} ${u.getAttribute("role")||""} ${u.getAttribute("epub:type")||""}`,$=_e.test(U),W=b==="small"||b==="sub"||b==="sup";if(!W&&!O&&!$&&Math.abs(y-N)<.75)continue;let lt=y<o||W?8:9;l.set(u,y),i.push({el:u,tagName:b,origCssPx:y,origInlineFontSize:k,origInlinePriority:L,isUnifiedProse:!1,minPx:lt})}}vt=i,Vt=s}function De(t,r,o,s){let n=Re(t,tt,r,o),i=s&&Math.abs(n)<.05;for(let l of vt){if(!l.el.isConnected)continue;if(i){if(l.isUnifiedProse&&Math.abs(l.origCssPx-tt)>=.4){let u=St(tt,0,r,o,l.minPx,96);l.el.style.setProperty("font-size",`${u}px`,"important"),l.el.setAttribute("data-bf-fs-shifted","1")}else if(!l.isUnifiedProse&&Tt&&(l.tagName==="p"||l.tagName==="li"||l.tagName==="dd"||l.tagName==="dt"||l.tagName==="td"||l.tagName==="blockquote"||l.tagName==="div")&&Math.abs(l.origCssPx-tt)>=.5){let u=St(l.origCssPx,0,r,o,l.minPx,96);l.el.style.setProperty("font-size",`${u}px`,"important"),l.el.setAttribute("data-bf-fs-shifted","1")}else l.el.hasAttribute("data-bf-fs-shifted")&&(l.origInlineFontSize?l.el.style.setProperty("font-size",l.origInlineFontSize,l.origInlinePriority||""):l.el.style.removeProperty("font-size"),l.el.removeAttribute("data-bf-fs-shifted"));continue}let h=l.isUnifiedProse?tt:l.origCssPx,x=St(h,n,r,o,l.minPx,96);l.el.style.setProperty("font-size",`${x}px`,"important"),l.el.setAttribute("data-bf-fs-shifted","1")}}function Gt(t=!0,r=!0){let o=Y();Lt();let s=Ut(),n=gt.some(u=>Le(u.text));if(!n){let u=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),b=Math.min(40,u.length);for(let S=0;S<b;S++){let A=window.getComputedStyle(u[S]).textShadow;if(A&&A!=="none"){n=!0;break}}}let i=[],l=o.querySelectorAll("p, li, blockquote, dd");for(let u=0;u<l.length&&i.length<24;u++){let b=l[u];(b.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(b)}if(i.length<24){let u=o.querySelectorAll(`div${Dt}`);for(let b=0;b<u.length&&i.length<24;b++){let S=u[b];if(S.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(S.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(S)}}let h=i.map(u=>{let b=window.getComputedStyle(u),S=(u.textContent||"").replace(/\s+/g," ").trim().length,A=Number.parseFloat(b.fontSize||"18")||18,y=Number.parseInt(b.fontWeight||"400",10)||400,k=b.fontStyle==="italic"||b.fontStyle==="oblique",O=(b.textDecorationLine||b.textDecoration||"").toLowerCase().includes("underline"),N=Number.parseFloat(b.lineHeight||""),F=Number.isFinite(N)&&N>0?N:null,U=Number.parseFloat(b.marginBottom||"0")||0,$=Number.parseFloat(b.letterSpacing||"0"),W=Number.isFinite($)?$:0,lt=(b.hyphens||b.webkitHyphens||"").toLowerCase();return{chars:S,fontSizePx:A,fontWeight:y,isItalic:k,isUnderline:O,lineHeightPx:F,marginBottomPx:U,letterSpacingPx:W,textAlign:b.textAlign||"start",hyphenAuto:lt==="auto"}}),x=ke(h,s,n);Tt=x.hasProse,tt=x.fontSizePx,We(o,s,tt,r),t&&j("epubCss",{hasProse:x.hasProse,fontSizePx:x.fontSizePx,fontWeight:x.fontWeight,fontItalic:x.fontItalic,fontUnderline:x.fontUnderline,textShadow:x.textShadow,lineHeight:x.lineHeight,paragraphSpacingEm:x.paragraphSpacingEm,letterSpacingEm:x.letterSpacingEm,textAlign:x.textAlign,hyphenation:x.hyphenation,zoomScale:s})}function Y(){if(w&&document.body.contains(w))return M=document.getElementById("bf-page-frame"),w;let t=document.getElementById("bf-reader-content");if(t)return w=t,t.classList.add("bookflow-reader-prose"),M=document.getElementById("bf-page-frame"),t;let r=document.createElement("div");r.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return r.appendChild(o),document.body.appendChild(r),M=r,w=o,Lt(),o}function ze(){if(v&&v.parentNode)return v;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),v=t,t}function Ve(){if(C&&C.parentNode)return C;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),C=t,t}function pt(t,r){let o=t.querySelectorAll(`span[${r}]`);o.length!==0&&(o.forEach(s=>{let n=s.parentNode;if(n){if(r==="data-bf-glossary"){let i=s.getAttribute("data-bf-orig");if(i!==null){n.replaceChild(document.createTextNode(i),s);return}}for(;s.firstChild;)n.insertBefore(s.firstChild,s);n.removeChild(s)}}),t.normalize())}function Yt(t,r){let o=[],s=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),n=s.nextNode();for(;n;){let i=n.parentElement;i&&n.nodeValue&&n.nodeValue.trim().length>0&&!i.closest(r)&&o.push(n),n=s.nextNode()}return o}function qe(t,r){if(pt(t,"data-bf-glossary"),!r||r==="[]")return;let o=[];try{let i=JSON.parse(r);Array.isArray(i)&&(o=i)}catch{return}let s=Se(o);if(s.length===0)return;let n=Yt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let i of n){let l=i.nodeValue||"",h=Pe(l,s);if(h.length===1&&h[0].ruleId===null)continue;let x=i.parentNode;if(!x)continue;let u=document.createDocumentFragment();for(let b of h)if(b.ruleId===null)b.text&&u.appendChild(document.createTextNode(b.text));else{let S=document.createElement("span");S.setAttribute("data-bf-glossary",b.ruleId),S.setAttribute("data-bf-orig",b.originalText??""),S.className="bf-glossary-term",S.textContent=b.text,u.appendChild(S)}x.replaceChild(u,i)}}function Ue(t,r){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${r})`;let s=parseInt(o.slice(0,2),16),n=parseInt(o.slice(2,4),16),i=parseInt(o.slice(4,6),16);return`rgba(${s}, ${n}, ${i}, ${r})`}function Ge(t,r){if(pt(t,"data-bf-ann"),!r||r==="[]")return;let o=[];try{let n=JSON.parse(r);Array.isArray(n)&&(o=n)}catch{return}if(o.length===0)return;let s=Yt(t,"script, style, [data-bf-ann]");if(s.length!==0)for(let n of o){let i=(n.quoteExact||"").trim();if(i)for(let l=0;l<s.length;l++){let h=s[l],x=h.nodeValue||"",u=x.indexOf(i);if(u===-1)continue;let b=h.parentNode;if(!b)break;let S=document.createDocumentFragment(),A=u>0?document.createTextNode(x.slice(0,u)):null;A&&S.appendChild(A);let y=document.createElement("span");y.setAttribute("data-bf-ann",n.id),y.className=`bf-ann bf-ann-${n.style||"fill"}`,n.style==="underline"?(y.style.borderBottom=`2px solid ${n.colorHex||"#F59E0B"}`,y.style.paddingBottom="1px"):n.style==="strike"?(y.style.textDecoration="line-through",y.style.textDecorationColor=n.colorHex||"#F59E0B",y.style.textDecorationThickness="2px"):n.style==="wavy"?(y.style.textDecoration="underline wavy",y.style.textDecorationColor=n.colorHex||"#F59E0B"):(y.style.backgroundColor=Ue(n.colorHex||"#FACC15",.34),y.style.borderRadius="3px",y.style.padding="0 1px"),n.note&&n.note.trim().length>0&&y.setAttribute("data-bf-has-note","1"),y.textContent=x.slice(u,u+i.length),S.appendChild(y);let k=u+i.length<x.length?document.createTextNode(x.slice(u+i.length)):null;k&&S.appendChild(k),b.replaceChild(S,h);let L=[];A&&A.nodeValue&&A.nodeValue.trim().length>0&&L.push(A),k&&k.nodeValue&&k.nodeValue.trim().length>0&&L.push(k),s.splice(l,1,...L);break}}}function Ye(t,r,o){if(pt(t,"data-bf-bionic"),pt(t,"data-bf-firstword"),!r&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(n=>{let i=document.createTreeWalker(n,NodeFilter.SHOW_TEXT),l=[],h=i.nextNode();for(;h;){let u=h.parentElement;u&&h.nodeValue&&h.nodeValue.trim()&&!u.closest('pre, code, script, style, a[role="doc-noteref"]')&&l.push(h),h=i.nextNode()}let x=!1;for(let u of l){let b=u.nodeValue||"",S=u.parentNode;if(!S)continue;let A=b.split(/(\s+)/),y=document.createDocumentFragment(),k=!1;for(let L of A){if(!L||/^\s+$/.test(L)){y.appendChild(document.createTextNode(L));continue}let O=L.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!x&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(L)){x=!0,k=!0;let N=document.createElement("span");N.setAttribute("data-bf-firstword","1"),N.style.fontWeight="700",N.style.color="var(--bf-link)",N.textContent=L,y.appendChild(N);continue}if(r&&O){k=!0;let N=O[1],F=O[2],U=O[3],$=F.length<=3?1:Math.ceil(F.length*.48);N&&y.appendChild(document.createTextNode(N));let W=document.createElement("span");W.setAttribute("data-bf-bionic","1"),W.style.fontWeight="700",W.textContent=F.slice(0,$),y.appendChild(W),y.appendChild(document.createTextNode(F.slice($)+U));continue}y.appendChild(document.createTextNode(L))}k&&S.replaceChild(y,u)}})}function Je(t){Lt();for(let o of gt)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function Ke(t,r,o){t.querySelectorAll("[style]").forEach(n=>{let i=n;if(i.hasAttribute("data-bf-ann")||i.hasAttribute("data-bf-bionic")||i.hasAttribute("data-bf-firstword"))return;if(o)i.style.removeProperty("color"),i.style.removeProperty("background-color");else if(r){let h=(i.style.color||"").trim().toLowerCase();(h==="black"||h==="#000"||h==="#000000"||h.startsWith("rgb(0,"))&&i.style.removeProperty("color")}let l=(i.style.fontSize||"").trim().toLowerCase();(l==="0"||l==="0px"||l==="0pt"||l==="0em")&&i.style.removeProperty("font-size"),(i.style.position==="fixed"||i.style.position==="absolute")&&(i.style.position="static")})}function je(t,r){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(s=>{let n=s;if(!(n.hasAttribute("data-bf-ann")||n.hasAttribute("data-bf-bionic")||n.hasAttribute("data-bf-firstword"))&&!n.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(r){let i=ht.get(n);i&&(i.margin?n.style.setProperty("margin",i.margin):(i.marginTop&&n.style.setProperty("margin-top",i.marginTop),i.marginBottom&&n.style.setProperty("margin-bottom",i.marginBottom)),i.lineHeight&&n.style.setProperty("line-height",i.lineHeight),ht.delete(n))}else{if(ht.has(n)||ht.set(n,{lineHeight:n.style.getPropertyValue("line-height"),marginTop:n.style.getPropertyValue("margin-top"),marginBottom:n.style.getPropertyValue("margin-bottom"),marginLeft:n.style.getPropertyValue("margin-left"),marginRight:n.style.getPropertyValue("margin-right"),margin:n.style.getPropertyValue("margin")}),n.style.removeProperty("line-height"),n.style.getPropertyValue("margin")){let i=n.style.getPropertyValue("margin-left"),l=n.style.getPropertyValue("margin-right");n.style.removeProperty("margin"),i&&n.style.setProperty("margin-left",i),l&&n.style.setProperty("margin-right",l)}n.style.removeProperty("margin-top"),n.style.removeProperty("margin-bottom")}})}function Jt(t){let r={...t};delete r.targetPage,delete r.scrollToEnd,Z=r,f+=1;let o=a;t.mode&&(a=t.mode);let s=document.documentElement,n=Y(),i=ze(),l=Ve(),h=t.customFontsCss||"";h!==st&&(l.textContent=h,st=h);let x=!!(t.usePublisherStyles??!0);G!==x&&(Je(x),G=x,V=null),Vt!==x&&(He(),i.textContent="",V=null,Gt(!1,x));let{vw:u,vh:b}=q(),S=Math.max(4,Number(t.marginHorizontalPx??24)),A=Math.max(4,Number(t.marginVerticalPx??24)),y=Math.max(4,Number(t.marginLeftPx??S)),k=Math.max(4,Number(t.marginRightPx??S)),L=Math.max(4,Number(t.marginTopPx??A)),O=Math.max(4,Number(t.marginBottomPx??A));X=Math.round((L+O)/2),_=y,D=L,K=O;let N=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),F=Math.max(.7,Math.min(2,Number(t.fontScale??1))),U=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),$=V??(V=Ut()),W=Wt(N,F,U,$),lt=Math.max(300,Math.min(800,Number(t.fontWeight??400))),ct=!!(t.fontItalic??!1),te=!!(t.fontUnderline??!1),sn=!!(t.textShadow??!0),ln=!!(t.fontSmoothing??!0),cn=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),mn=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),un=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),ee=t.textAlign||"epub-default",ne=ee!=="epub-default",oe=!!t.isEpubDefault,mt=!!(t.preservePublisherTypography??(oe&&x)),dn=t.fontFamilyCss||"Literata, Georgia, serif",fn=t.backgroundColor||"#F7F3EA",hn=t.textColor||"#231F1A",gn=t.linkColor||"#1D4ED8",at=!!(t.isDarkTheme??!1),At=!!(t.overridePublisherColors??!0),re=!!(t.hyphenation??!1),pn=!!(t.indentFirstLine??!1),bn=!!(t.trimBlankLines??!1),xn=!!(t.twoColumnOnWide??!1),It=!!(t.invertImageInDarkMode??!1),Bt=!!(t.transparentImageBackground??!1),yn=!!(t.hasBackgroundTexture??!1),Nt=pe({viewportWidthPx:u,marginLeftPx:y,marginRightPx:k,twoColumnOnWide:xn});s.style.setProperty("--bf-bg",fn),s.style.setProperty("--bf-fg",hn),s.style.setProperty("--bf-link",gn),s.style.setProperty("--bf-font-family",dn),s.style.setProperty("--bf-font-size",`${W}px`),s.style.setProperty("--bf-font-weight",String(lt)),s.style.setProperty("--bf-line-height",String(cn)),s.style.setProperty("--bf-para-gap",`${mn}em`),s.style.setProperty("--bf-letter-spacing",`${un}em`),s.style.setProperty("--bf-margin-h",`${S}px`),s.style.setProperty("--bf-margin-v",`${A}px`),s.style.setProperty("--bf-text-align",ne?ee:"start");let Ot=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",Mn=a==="PROTO_B_CONTROLLED_LAYOUT";n.style.transform="",M&&(M.style.height=""),I="";let wn=At?`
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
      }`:"",ae=Ot?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(u)}px !important;
        height: ${Math.round(b)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(b)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(b)}px !important;
        padding: ${L}px ${k}px ${O}px ${y}px !important;
        column-width: ${Nt.columnWidthPx}px !important;
        column-gap: ${Nt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Mn?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(u)}px !important;
        height: ${Math.round(b)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${L}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(b)-L-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${k}px 0 ${y}px !important;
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
        padding: ${L}px ${k}px ${O}px ${y}px !important;
        overflow-x: hidden;
      }`,Cn=Math.max(160,Math.floor(b)-L-O-24),Ft=Ot?`${Nt.contentMaxWidthPx}px`:"100%",ie=yn?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",ut=oe?"":"font-family: var(--bf-font-family) !important;",dt=ne?"text-align: var(--bf-text-align) !important;":"",En=ct?"font-style: italic !important;":"font-style: normal !important;",se=ct?"font-style: italic !important;":"",le=te?"text-decoration: underline !important;":"text-decoration: none;",ce=Te(sn,at),Mt=ve(ln),Sn=pn?"#bf-reader-content p { text-indent: 1.6em !important; }":"",Pn=bn?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Tn=Math.abs(U-$)>.03?`font-size: ${(U/$*100).toFixed(2)}%;`:"",vn=Ie(Tt),Ln=Be(ut,se,te),kn=mt?`
      html {
        ${Tn}
      }
      html, body {
        ${ie}
        color: var(--bf-fg);
        ${Mt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${re?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${ae}
      #bf-reader-content {
        ${Mt}
        ${dt}
      }
      ${vn}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${dt}
        text-wrap: balance;
      }
      ${ce}
      `:`
      html, body {
        ${ie}
        color: var(--bf-fg);
        ${ut}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${Mt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${re?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${ae}
      #bf-reader-content {
        ${ut}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${Mt}
        ${dt}
        ${le}
      }
      #bf-reader-content p,
      ${Et},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${ut}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${dt}
        ${En}
        ${le}
      }
      ${Ln}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${ut}
        ${dt}
        ${se}
        text-wrap: balance;
      }
      ${x?"":`
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      `}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${ce}
      `;i.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${kn}
      ${Sn}
      ${Pn}
      #bf-reader-content figure {
        max-width: ${Ft} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Cn}px !important;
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
        ${x?"":"font-size: 0.88em;"}
        max-width: ${Ft} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Ft} !important;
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
      @keyframes bfChapterEnterVerticalNext {
        from { opacity: 0.25; transform: translate3d(0, 44px, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      @keyframes bfChapterEnterVerticalPrev {
        from { opacity: 0.25; transform: translate3d(0, -44px, 0); }
        to { opacity: 1; transform: translate3d(0, 0, 0); }
      }
      ${wn}
    `;let me=`${at}:${At}`;me!==T&&(Ke(n,at,At),T=me),qt!==mt&&(je(n,mt),qt=mt),De(W,U,$,mt);let _t=t.glossaryJson||"[]",$t=t.annotationsJson||"[]",ue=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,de=_t!==B,fe=de||$t!==et,Rn=fe||ue!==nt;de&&(qe(n,_t),B=_t),fe&&(Ge(n,$t),et=$t),Rn&&(Ye(n,!!t.bionicReading,!!t.highlightFirstWord),nt=ue);let Ht=`${at}:${Bt}:${It}`,he=Bt||at&&It;if(Ht!==Pt&&(he||zt)){Pt=Ht,zt=he;let An=f;Ee(n,{transparentImageBackground:Bt,invertImageInDarkMode:It,isDarkTheme:at},()=>{if(An!==f)return;ot(p,!1,H&&!z&&a==="VERTICAL_SCROLL")})}else Pt=Ht;!Ot&&!t.scrollToEnd&&(o!==a||t.targetPage===0)&&window.scrollTo(0,0),Xe(f),Ze(n,f)}function Xe(t){let r=document.fonts;!r||!r.ready||r.status==="loaded"||r.ready.then(()=>{if(t!==f)return;let o=H&&!z&&a==="VERTICAL_SCROLL";ot(p,!o,o)}).catch(()=>{})}function Ze(t,r){t.querySelectorAll("img").forEach(s=>{let n=s;if(n.complete||n.dataset.bfLoadBound==="1")return;n.dataset.bfLoadBound="1";let i=()=>{if(r!==f)return;ot(p,!1,H&&!z&&a==="VERTICAL_SCROLL")};n.addEventListener("load",i,{once:!0}),n.addEventListener("error",i,{once:!0})})}let Qe=new Set(["img","svg","table","figure","pre"]),Kt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function tn(t){let r=[],o=t.querySelectorAll(Kt),s=t.getBoundingClientRect(),n=R??(R=document.createRange());for(let i=0;i<o.length;i++){let l=o[i],h=l.tagName.toLowerCase();if(Qe.has(h)){let u=l.getBoundingClientRect();u.height>0&&r.push({top:u.top-s.top,bottom:u.bottom-s.top});continue}if((h==="blockquote"||h==="li")&&l.querySelector(Kt))continue;try{n.selectNodeContents(l);let u=n.getClientRects();if(u.length>0){for(let b=0;b<u.length;b++){let S=u[b];S.height>0&&S.width>0&&r.push({top:S.top-s.top,bottom:S.bottom-s.top})}continue}}catch{}let x=l.getBoundingClientRect();x.height>0&&r.push({top:x.top-s.top,bottom:x.bottom-s.top})}try{n.collapse(!0)}catch{}return r}function jt(t,r,o){let s=Y(),n=Math.max(120,Math.floor(o)-D-K),i=r[t]??0,l=t+1<r.length?r[t+1]:i+n,h=Math.max(1,Math.min(n,l-i+2));M&&M.style.setProperty("height",`${h}px`,"important"),s.style.transform=`translate3d(0, -${i}px, 0)`}function ot(t,r=!1,o=!1){let s=performance.now(),{vw:n,vh:i}=q(),l=Y(),h=1,x=0,u=[];if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let k=Math.max(n,document.documentElement.scrollWidth,l.scrollWidth);h=be(k,n),u=[],x=Q(t??p,h),a==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:x*n,top:0,behavior:"auto"})}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let k=Math.max(120,Math.floor(i)-D-K);l.style.transform="";let L=Math.max(k,l.scrollHeight),O=tn(l);u=ge(O,k,L),h=Math.max(1,u.length),x=Q(t??p,h),jt(x,u,i)}else{let k=Math.max(i,document.documentElement.scrollHeight,l.scrollHeight);if(u=[],h=Math.max(1,Math.ceil(k/i)),o){let L=Math.max(0,k-i);window.scrollTo({top:L,left:0,behavior:"auto"}),x=Math.max(0,h-1)}else if(typeof t=="number"&&t>0){let L=Q(t,h),O=Math.max(0,k-i),N=L>=h-1?O:L*i;window.scrollTo({top:N,left:0,behavior:"auto"}),x=L}else x=Q(Math.round((window.scrollY||0)/i),h)}let b=`${a}:${h}:${Math.round(n)}x${Math.round(i)}:${u.length}:${u[u.length-1]??0}`;if(r&&b===I&&!o)return;I=b,g+=1,d=h,p=x,E=u;let S=Math.round((performance.now()-s)*100)/100,A=l.querySelector("p")||l,y=window.getComputedStyle(A);j("layout",{mode:a,layoutVersion:g,pageCount:d,currentPage:p,viewportWidth:Math.round(n),viewportHeight:Math.round(i),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:S,computedSample:{fontSizePx:Number.parseFloat(y.fontSize||"18")||18,lineHeightPx:Number.parseFloat(y.lineHeight||"27")||27,fontWeight:Number.parseInt(y.fontWeight||"400",10)||400}}),rt()}function Xt(t){let r=[],o=t,s=Y();for(;o&&o!==s&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let n=o,i=n.parentNode.children,l=0;for(let h=0;h<i.length;h++)if(i[h]===n){l=h;break}r.unshift(`${n.tagName.toLowerCase()}[${l}]`)}o=o.parentNode}return r.join("/")||"root"}let en="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",nn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function Zt(t,r,o){let s=t.querySelectorAll(en),n=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",i=Math.max(4,Math.min(o*.4,D+4)),l=Math.max(4,Math.min(r*.4,_+4));for(let h=0;h<s.length;h++){let x=s[h],u=x.tagName.toLowerCase();if((u==="blockquote"||u==="li")&&x.querySelector(nn))continue;let b=x.getBoundingClientRect();if(!(b.width<=0||b.height<=0)){if(n){if(b.right>l&&b.left<r-4&&b.bottom>0&&b.top<o)return x}else if(b.bottom>i&&b.top<o-4)return x}}return null}function on(){let t=Y(),{vw:r,vh:o}=q(),s=Math.min(r-24,Math.max(48,_+16)),n=Math.min(o-24,D+28),i="",l="root",h,x=Zt(t,r,o);if(x)l=Xt(x),x.id&&(h=x.id),i=(x.textContent||"").trim();else{let y=document.elementFromPoint(s,n);y&&y!==t&&t.contains(y)&&(l=Xt(y),y.id&&(h=y.id),i=(y.textContent||"").trim())}let u=i.replace(/\s+/g," ").trim(),b=u.slice(0,64),S=u.slice(64,96),A=d<=1?0:Math.min(1,Math.max(0,p/(d-1)));if(a==="VERTICAL_SCROLL"){let y=Math.max(0,document.documentElement.scrollHeight-o);A=y<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/y))}return{elementPath:l,elementId:h,textOffset:0,quotePrefix:"",quoteExact:b,quoteSuffix:S,chapterProgress:A}}function rt(){P=on();let{vw:t,vh:r}=q();j("location",{anchor:P,progressInChapter:P.chapterProgress,pageHint:{index:p,pageCount:d,layoutVersion:g,viewportWidth:Math.round(t),viewportHeight:Math.round(r)}})}function bt(t){let{vw:r,vh:o}=q();if(p=Q(t,d),a==="PROTO_A_JS_SCROLL"||a==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:p*r,top:0,behavior:"auto"});else if(a==="PROTO_B_CONTROLLED_LAYOUT")jt(p,E,o);else{let s=Math.max(0,document.documentElement.scrollHeight-o),n=p>=d-1?s:p*o;window.scrollTo({top:n,left:0,behavior:"auto"})}rt()}function rn(t){if(!t||t==="root")return null;let r=Y(),o=t.split("/").filter(Boolean);for(let s of o){let n=s.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!n)return null;let i=Number.parseInt(n[2],10),l=r.children[i];if(!l)return null;r=l}return r}function an(t){let r=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?rn(t.elementPath):null);if(!r){if(typeof t.chapterProgress=="number")if(a==="VERTICAL_SCROLL"){let{vh:s}=q(),n=Math.max(0,document.documentElement.scrollHeight-s);window.scrollTo({top:Math.round(t.chapterProgress*n),left:0,behavior:"auto"}),rt()}else d>1&&bt(Math.round(t.chapterProgress*(d-1)));return}let{vw:o}=q();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let n=r.getBoundingClientRect().left+(window.scrollX||0),i=Q(Math.floor(n/o),d);bt(i)}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let s=Y();s.style.transform="";let n=s.getBoundingClientRect(),i=r.getBoundingClientRect().top-n.top,l=0;for(let h=0;h<E.length&&E[h]<=i+12;h++)l=h;bt(l)}else r.scrollIntoView({behavior:"auto",block:"start"})}function kt(t){try{let r=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!r||typeof r!="object"||xe(m,r.sessionId))return;switch(r.type){case"applyStyle":H=!!r.payload?.scrollToEnd,z=!1,Jt(r.payload||{}),ot(r.payload?.targetPage,!1,H);break;case"measure":ot(r.payload?.targetPage);break;case"goToPage":H=!1,bt(Number(r.payload?.index??0));break;case"goToEnd":{H=!0,z=!1;let{vh:o}=q(),s=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:s,left:0,behavior:"auto"}),p=Math.max(0,d-1),rt();break}case"goToAnchor":an(r.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),j("selection",{active:!1,text:""});break}case"chapterEnter":{let o=Y(),s=Math.max(150,Math.min(1200,Number(r.payload?.durationMs??320))),n=Ne(a,r.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${n} ${s}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{j("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",kt),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",kt):window.BookFlowBridge.onmessage=kt),document.addEventListener("click",t=>{let r=t.target;if(!r)return;let o=r.closest("[data-bf-ann]");if(o){let u=o.getAttribute("data-bf-ann");if(u){j("annotationTapped",{id:u});return}}let s=r.closest("a[href]");if(!s)return;let n=s.getAttribute("href")||"";if(!n.startsWith("#"))return;let i=n.slice(1);if(!i)return;let l=(s.getAttribute("epub:type")||s.getAttribute("role")||"").toLowerCase(),h=(s.textContent||"").trim();if(l.includes("noteref")||l.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(h)||/(?:fn|note|footnote|endnote)/i.test(i)){let u=document.getElementById(i);if(u){t.preventDefault(),t.stopPropagation();let S=((u.closest("aside, li, p, div")||u).textContent||"").trim().slice(0,1200);j("footnoteTapped",{href:n,label:h||"Footnote",inlineHtml:S})}}}),window.addEventListener("touchstart",()=>{z=!0,H=!1},{passive:!0});let xt=null;window.addEventListener("scroll",()=>{xt!==null&&window.clearTimeout(xt),xt=window.setTimeout(()=>{xt=null;let{vw:t,vh:r}=q();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let o=Q(Math.round((window.scrollX||0)/t),d);o!==p&&(p=o,rt())}else if(a==="VERTICAL_SCROLL"){let o=Q(Math.round((window.scrollY||0)/r),d);o!==p&&(p=o),rt()}},120)},{passive:!0});let yt=null;window.addEventListener("resize",()=>{yt!==null&&window.clearTimeout(yt),yt=window.setTimeout(()=>{yt=null,V=null;let{vw:t,vh:r}=q(),o=Y(),s=a==="VERTICAL_SCROLL",n=s&&window.scrollY||0,i=s?Math.max(0,document.documentElement.scrollHeight-r):0,l=s&&n>0?Zt(o,t,r):null,h=l?l.getBoundingClientRect().top:void 0;if(Z&&Jt(Z),s&&n>0){let{vh:x}=q(),u=Math.max(0,document.documentElement.scrollHeight-x),b=l&&l.isConnected&&h!==void 0?l.getBoundingClientRect().top-h:void 0,S=Me({oldScrollY:n,oldMaxScroll:i,newMaxScroll:u,anchorDeltaPx:b});window.scrollTo({top:S,left:0,behavior:"auto"})}ot(s?void 0:p,!0)},80)},{passive:!0});let Rt=null;document.addEventListener("selectionchange",()=>{Rt!==null&&window.clearTimeout(Rt),Rt=window.setTimeout(()=>{let t=window.getSelection(),r=t?t.toString().trim():"";if(!r||!t||t.rangeCount===0){j("selection",{active:!1,text:""});return}let s=t.getRangeAt(0).getBoundingClientRect(),{vw:n,vh:i}=q(),l=ye(s,n,i);j("selection",{active:!0,text:r.slice(0,1200),rect:l})},90)});function Qt(){Y(),Gt(),j("ready",{schema:c})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",Qt,{once:!0}):Qt()})();})();
