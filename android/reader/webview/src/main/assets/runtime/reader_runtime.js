(()=>{function tn(e,i,l){let s=Math.max(1,Math.floor(i)),f=Math.max(s,Math.ceil(l));if(e.length===0){let T=[0];for(let P=s;P<f;P+=s)T.push(P);return T}let x=!0,b=[],p=-1/0,E=-1/0;for(let T=0;T<e.length;T++){let P=e[T];if(!Number.isFinite(P.top)||!Number.isFinite(P.bottom))continue;let S=P.top<0?0:P.top,L=P.bottom;L<=S||((S<p||S===p&&L<E)&&(x=!1),p=S,E=L,b.push(S===P.top?P:{top:S,bottom:L}))}x||b.sort((T,P)=>T.top-P.top||T.bottom-P.bottom);let w=[0],C=0;for(let T=0;T<b.length;T++){let P=b[T];if(!(P.bottom<=C))for(;P.bottom>C+s;){let S=P.top>C+4?Math.floor(P.top):C+s;if(S<=C||S>=f)break;w.push(S),C=S}}for(;w[w.length-1]+s<f-2;)w.push(w[w.length-1]+s);return w}function nn(e){let i=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,l=Math.max(120,Math.round(i*1e3)/1e3),s=Math.max(0,Math.floor(e.marginLeftPx)),f=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&l>=700){let b=Math.max(16,s+f),p=Math.max(120,Math.round((l-s-f-b)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:p,columnGapPx:b,contentMaxWidthPx:p}}let x=Math.max(120,Math.round((l-s-f)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:s+f,contentMaxWidthPx:x}}function on(e,i){let l=Math.max(1,i),f=(Math.max(l,e)-2)/l;return Math.max(1,Math.ceil(f))}function rn(e,i){let l=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),s=Math.max(1,Number.isFinite(i)?i:360);return Math.max(0,Math.round((l*s-1)*1e3)/1e3)}function Ne(e,i){return!!(e&&!i)}function te(e,i){if(!Number.isFinite(e))return 0;let l=Math.max(0,i-1);return Math.min(l,Math.max(0,Math.round(e)))}function Fo(e,i=1){if(!Number.isFinite(e)||e===0)return 0;let l=Number.isFinite(i)&&i>0?Math.min(8,Math.max(.5,i)):1;return Math.round(Math.round(e*l)/l*1e4)/1e4}function an(e,i=1){if(!Number.isFinite(e)||e<=0)return"none";let l=Fo(e,i);return l<=0?"none":`translateY(-${l}px)`}function ln(e,i){return!e||!i?!0:e!==i}function ut(e,i,l){let s=Math.max(1,i),f=Math.max(1,l),x=C=>Number.isFinite(C)?Math.min(1,Math.max(0,C)):0,b=x(e.left/s),p=Math.max(b,x(e.right/s)),E=x(e.top/f),w=Math.max(E,x(e.bottom/f));return{left:b,top:E,right:p,bottom:w}}function dt(e){let i=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(i===0)return 0;let l=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(l===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let x=l+e.anchorDeltaPx;return Math.min(i,Math.max(0,Math.round(x)))}let s=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),f=Math.min(1,Math.max(0,l/s));return Math.min(i,Math.max(0,Math.round(f*i)))}function sn(e){let i=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(i===0)return 0;let l=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,s=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,f=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(i,Math.max(0,Math.round(l+(s-f))))}function mt(e,i,l=12){if(!Array.isArray(e)||e.length===0)return 0;let s=Number.isFinite(i)?i:0,f=Number.isFinite(l)?l:12,x=0;for(let b=0;b<e.length&&e[b]<=s+f;b++)x=b;return te(x,e.length)}function cn(e){return[e.mode,Math.round(e.viewportWidthPx*100),Math.round(e.viewportHeightPx*100),e.marginLeftPx,e.marginRightPx,e.marginTopPx,e.marginBottomPx,e.fontFamilyCss,Math.round(e.effectiveFontPx*100),e.fontWeight,e.fontItalic?1:0,Math.round(e.lineHeight*1e3),Math.round(e.paragraphSpacingEm*1e3),Math.round(e.letterSpacingEm*1e3),e.textAlign,e.hyphenation?1:0,Math.round(e.indentFirstLineEm*100),e.trimBlankLines?1:0,e.twoColumnOnWide?1:0,e.usePublisherStyles?1:0,e.preservePublisherTypography?1:0,e.contentEpoch].join("|")}function Oo(e,i,l){if(i<4||l<4||e.length<i*l*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let s=0,f=0,x=0,b=0,p=0,E=Math.max(1,Math.floor(i/64)),w=Math.max(1,Math.floor(l/64)),C=Math.max(2,Math.floor(i*.04)),T=Math.max(2,Math.floor(l*.04));for(let z=0;z<l;z+=w)for(let X=0;X<i;X+=E){let U=(z*i+X)*4,Y=e[U],Q=e[U+1],ne=e[U+2];if(e[U+3]<20)continue;let K=Math.max(Y,Q,ne),V=Math.min(Y,Q,ne),v=K===0?0:(K-V)/K,_=.2126*Y+.7152*Q+.0722*ne;p++,v>.22&&_>45&&_<225&&b++,(X<C||X>=i-C||z<T||z>=l-T)&&(s++,_>=218&&(v<=.16||K-V<=16)?f++:_<=36&&(v<=.25||K-V<=18)&&x++)}if(s===0||p===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let P=f/s,S=x/s,L=b/p,B=P>=.78&&L<.35,H=S>=.78&&L<.35;return{isTextLikeLightBg:B,isTextLikeDarkBg:H,borderWhiteRatio:P,borderDarkRatio:S}}function Io(e,i){let l=new Uint8ClampedArray(e.length);for(let s=0;s<e.length;s+=4){let f=e[s],x=e[s+1],b=e[s+2],p=e[s+3];if(p===0){l[s]=0,l[s+1]=0,l[s+2]=0,l[s+3]=0;continue}let E=Math.max(f,x,b),w=Math.min(f,x,b),C=E-w,T=.2126*f+.7152*x+.0722*b;if(i.sourceBgMode==="light"){let P=Math.max(255-f,255-x,255-b),S=p;if(i.transparentBg){if(P<=22&&C<=22)S=0;else if(P<85&&C<40){let L=(P-22)/63;S=Math.round(p*Math.min(1,Math.max(0,L)))}}if(i.targetDarkBg&&S>0)if(C<32){let L=Math.min(1,Math.max(0,(235-T)/215)),B=Math.round(135+L*106);f=B,x=B+2,b=Math.min(255,B+6)}else T<90&&(f=Math.min(255,Math.round(f*1.28+18)),x=Math.min(255,Math.round(x*1.28)),b=Math.min(255,Math.round(b*1.28)));l[s]=f,l[s+1]=x,l[s+2]=b,l[s+3]=S}else{let P=Math.max(f,x,b),S=p;if(i.transparentBg){if(P<=24&&C<=22)S=0;else if(P<80&&C<38){let L=(P-24)/56;S=Math.round(p*Math.min(1,Math.max(0,L)))}}if(!i.targetDarkBg&&S>0&&C<32){let L=Math.min(1,Math.max(0,(T-20)/215)),B=Math.round(110-L*88);f=B,x=B,b=B}l[s]=f,l[s+1]=x,l[s+2]=b,l[s+3]=S}}return l}var _o=24,un=12*1024*1024,Z=new Map,fe=0;function $o(e,i){let l=Z.get(e);if(l!==void 0&&(fe=Math.max(0,fe-l.length),Z.delete(e)),!(i.length>un)){for(;Z.size>=_o||fe+i.length>un&&Z.size>0;){let s=Z.keys().next().value;if(s===void 0)break;let f=Z.get(s)||"";Z.delete(s),fe=Math.max(0,fe-f.length)}Z.set(e,i),fe+=i.length}}function Ho(e){let i=2166136261;for(let l=0;l<e.length;l++)i^=e.charCodeAt(l),i=Math.imul(i,16777619);return(i>>>0).toString(36)}function Do(e,i){return`${i.isDarkTheme?"D":"L"}_${i.transparentImageBackground?"T":"0"}_${i.invertImageInDarkMode?"I":"0"}_${Ho(e)}_${e.length}`}function dn(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}async function Wo(e,i){if(!e||!i.transparentImageBackground&&!(i.isDarkTheme&&i.invertImageInDarkMode))return{src:e,mode:"original"};if(dn(e))return{src:e,mode:"original"};let l=Do(e,i),s=Z.get(l);if(s!==void 0)return Z.delete(l),Z.set(l,s),{src:s,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let f=await new Promise((T,P)=>{let S=new Image;/^https?:/i.test(e)&&(S.crossOrigin="anonymous"),S.onload=()=>T(S),S.onerror=()=>P(new Error("Image load error")),S.src=e}),x=f.naturalWidth,b=f.naturalHeight;if(x<8||b<8||x>2400||b>2400||x*b>4e6)return{src:e,mode:"original"};let p=document.createElement("canvas");p.width=x,p.height=b;let E=p.getContext("2d",{willReadFrequently:!0});if(!E)return{src:e,mode:"original"};E.drawImage(f,0,0);let w=E.getImageData(0,0,x,b),C=Oo(w.data,x,b);if(i.transparentImageBackground&&(C.isTextLikeLightBg||C.isTextLikeDarkBg)){let T=Io(w.data,{targetDarkBg:i.isDarkTheme,transparentBg:!0,sourceBgMode:C.isTextLikeLightBg?"light":"dark"});w.data.set(T),E.putImageData(w,0,0);let P=p.toDataURL("image/png");return $o(l,P),{src:P,mode:"transparent-text"}}return i.isDarkTheme&&i.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Be=0;function mn(e,i,l){Be+=1;let s=Be,f=Array.from(e.querySelectorAll("img"));if(f.length===0)return;let x=i.transparentImageBackground||i.isDarkTheme&&i.invertImageInDarkMode,b=0;for(let p of f){if(p.getAttribute("data-bf-cover")==="true"||p.closest(".bf-cover-page")){p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed");continue}let E=p.getAttribute("data-bf-orig-src")||p.getAttribute("src")||"";if(!E)continue;if(p.hasAttribute("data-bf-orig-src")||p.setAttribute("data-bf-orig-src",E),!x||dn(E)){p.getAttribute("src")!==E&&p.setAttribute("src",E),p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed");continue}let w=p.dataset.bfResolvedUrl||p.currentSrc||p.src||E;w&&!w.startsWith("data:image/png")&&(p.dataset.bfResolvedUrl=w);let C=p.dataset.bfResolvedUrl||E;b+=1,Wo(C,i).then(T=>{s!==Be||!e.contains(p)||(T.mode==="transparent-text"?(p.removeAttribute("data-bf-invert"),p.setAttribute("data-bf-processed","transparent"),p.setAttribute("src",T.src)):T.mode==="css-invert"?(p.removeAttribute("data-bf-processed"),p.getAttribute("src")!==E&&p.setAttribute("src",E),p.setAttribute("data-bf-invert","true")):(p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed"),p.getAttribute("src")!==E&&p.setAttribute("src",E)))}).finally(()=>{b-=1,b===0&&s===Be&&l&&l()})}}function zo(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Vo=/[\p{L}\p{N}_]/u;function Fe(e){return!!e&&Vo.test(e)}function fn(e){return!Array.isArray(e)||e.length===0?[]:e.map((l,s)=>({rule:l,index:s})).filter(({rule:l})=>!!(l&&l.enabled!==!1&&l.originalTerm&&l.originalTerm.length>0)).sort((l,s)=>{let f=s.rule.originalTerm.length-l.rule.originalTerm.length;return f!==0?f:l.index-s.index}).map(({rule:l})=>({rule:l,wholeWord:l.wholeWord!==!1,startsWord:Fe(l.originalTerm[0]),endsWord:Fe(l.originalTerm[l.originalTerm.length-1]),regex:new RegExp(zo(l.originalTerm),l.caseSensitive?"g":"gi")}))}function hn(e,i){if(!e||i.length===0)return[{text:e,ruleId:null,originalText:null}];let l=new Array(i.length);for(let x=0;x<i.length;x++)l[x]={start:-1,end:-1,matchedText:""};let s=[],f=0;for(;f<e.length;){let x=-1,b=-1,p=null,E="";for(let w=0;w<i.length;w++){let C=l[w];if(C.start===-2)continue;let T=i[w];if(C.start<f){T.regex.lastIndex=f;let P=T.regex.exec(e),S=!1;for(;P;){let L=P.index,B=L+P[0].length;if(T.wholeWord){let H=!T.startsWord||L===0||!Fe(e[L-1]),z=!T.endsWord||B>=e.length||!Fe(e[B]);if(!H||!z){T.regex.lastIndex=L+1,P=T.regex.exec(e);continue}}C.start=L,C.end=B,C.matchedText=P[0],S=!0;break}if(!S){C.start=-2;continue}}(x===-1||C.start<x||C.start===x&&C.end-C.start>b-x)&&(x=C.start,b=C.end,p=T.rule,E=C.matchedText)}if(p===null||x===-1){if(f===0)return[{text:e,ruleId:null,originalText:null}];s.push({text:e.slice(f),ruleId:null,originalText:null});break}x>f&&s.push({text:e.slice(f,x),ruleId:null,originalText:null}),s.push({text:p.replacementTerm??"",ruleId:p.id,originalText:E}),f=Math.max(b,x+1)}return s.length>0?s:[{text:e,ruleId:null,originalText:null}]}function gt(e,i,l=1,s=1){let f=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),x=Math.max(.7,Math.min(2,Number.isFinite(i)?i:1)),b=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),p=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),E=Math.abs(b-p)>.03?b/p:1;return Math.round(f*x*E*10)/10}function gn(e,i){return e?`#bf-reader-content { text-shadow: ${i?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function pn(e){return e?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var qo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function bn(e){if(!e)return null;let i=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let l of qo)if(l.pattern.test(i))return l.weights;return null}function xn(e,i){let l=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!i||i.length===0)return l;let s=i[0],f=Math.abs(l-s);for(let x=1;x<i.length;x++){let b=i[x],p=Math.abs(l-b);(p<f||p===f&&b<s)&&(s=b,f=p)}return s}function yn(e){if(!e)return!1;let i=/text-shadow\s*:\s*([^;!}]+)/gi,l=i.exec(e);for(;l;){let s=l[1].trim().toLowerCase();if(s&&s!=="none"&&s!=="initial"&&s!=="inherit"&&s!=="unset")return!0;l=i.exec(e)}return!1}function ht(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Go=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function En(e,i,l){if(l)return!1;let s=ht(e),f=ht(i);return s==="epub-default"?!0:f==="epub-default"?s==="left":s===f}function Mn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function ft(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function Uo(e){let i=String(e||"").replace(/\s+/g," ").trim();if(!i||/[{};<>]/.test(i)||i.startsWith("@"))return null;let l=i.toLowerCase();if(l==="html"||l===":root")return null;if(l==="body"||l==="html body")return"html body #bf-reader-content";if(i.includes("#bf-reader-content"))return i;let s=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(s){let[,b,p,E]=s;return E?`${b} ${p} #bf-reader-content ${E.trim()}`:`${b} ${p} #bf-reader-content`}let f=i.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(f){let[,b,p]=f;return p?`html ${b} #bf-reader-content ${p.trim()}`:`html ${b} #bf-reader-content`}let x=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(x){let[,b,p]=x;return p?`${b} body #bf-reader-content ${p.trim()}`:`${b} body #bf-reader-content`}return`html body #bf-reader-content ${i}`}function wn(e,i,l){if(!Array.isArray(e)||e.length===0)return"";let s=ft(l),f=[],x=new Set;for(let w of e){if(!w||!Array.isArray(w.selectors)||w.selectors.length===0)continue;let C="";if(w.mode==="keep"){if(i||w.isBodyRole)continue;C=ft(w.originalFontFamilyCss)}else w.mode==="body"?C=i?s:"var(--bf-font-family)":w.mode==="replace"&&(C=ft(w.fontFamilyCss));if(!C)continue;let T=new Set,P=[];for(let S of w.selectors){let L=Uo(S);L&&!T.has(L)&&(T.add(L),P.push(L),w.isBodyRole||x.add(L.toLowerCase()))}P.length!==0&&f.push({rule:w,scoped:P,targetValue:C})}let b=[],p=[];for(let w of f){let C=w.rule.isBodyRole?w.scoped.filter(P=>!x.has(P.toLowerCase())):w.scoped;if(C.length===0)continue;let T=`${C.join(`,
      `)} {
        font-family: ${w.targetValue} !important;
      }`;w.rule.isBodyRole?b.push(T):p.push(T)}let E=[...b,...p];return E.length===0?"":`
      ${E.join(`
      `)}`}function Cn(e){let i=e?"auto":"none",l=Go;return`
      html body #bf-reader-content p${l},
      html body #bf-reader-content li${l},
      html body #bf-reader-content dd${l},
      html body #bf-reader-content blockquote${l},
      html body #bf-reader-content [data-bf-align-body="1"]${l} {
        hyphens: ${i} !important;
        -webkit-hyphens: ${i} !important;
      }
      #bf-reader-content pre,
      #bf-reader-content code,
      #bf-reader-content .mono,
      #bf-reader-content .bx-terminal,
      #bf-reader-content .pl-mono,
      #bf-reader-content .chatlog,
      #bf-reader-content pre *,
      #bf-reader-content code * {
        hyphens: none !important;
        -webkit-hyphens: none !important;
      }`}function ye(e){if(e.length===0)return 0;let i=[...e].sort((f,x)=>f.value-x.value),l=i.reduce((f,x)=>f+Math.max(1,x.weight),0),s=0;for(let f of i)if(s+=Math.max(1,f.weight),s>=l/2)return f.value;return i[i.length-1].value}function Tn(e,i=1,l=!1){let s=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),f=e.reduce((v,_)=>v+Math.max(0,_.chars),0);if(e.length===0||f<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:l,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let x=e.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/s,weight:Math.max(1,v.chars)})),b=x.length>0?ye(x):18,p=Math.max(10,Math.min(36,Math.round(b))),E=e.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),w=E.length>0?ye(E):400,C=Math.max(300,Math.min(800,Math.round(w/100)*100)),T=0,P=0,S=0,L={},B=[],H=[],z=[];for(let v of e){let _=Math.max(1,v.chars);v.isItalic&&(T+=_),v.isUnderline&&(P+=_),v.hyphenAuto&&(S+=_);let q=ht(v.textAlign);L[q]=(L[q]??0)+_;let ee=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?B.push({value:v.lineHeightPx/ee,weight:_}):B.push({value:1.5,weight:_}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&H.push({value:v.marginBottomPx/ee,weight:_}),Number.isFinite(v.letterSpacingPx)&&z.push({value:v.letterSpacingPx/ee,weight:_})}let X=B.length>0?ye(B):1.7,U=Math.max(1.1,Math.min(2.6,Math.round(X*20)/20)),Y=H.length>0?ye(H):1.15,Q=Math.max(0,Math.min(2.2,Math.round(Y*20)/20)),ne=z.length>0?ye(z):0,Ee=Math.max(-.04,Math.min(.24,Math.round(ne*100)/100)),K="epub-default",V=0;for(let[v,_]of Object.entries(L))_>V&&(K=v,V=_);return{hasProse:!0,fontSizePx:p,fontWeight:C,fontItalic:T>f*.6,fontUnderline:P>f*.6,textShadow:l,lineHeight:U,paragraphSpacingEm:Q,letterSpacingEm:Ee,textAlign:K,hyphenation:S>f*.5}}var pt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${pt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Yo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,Ko=new Set(["p","li","dd","dt","td","blockquote","div"]);function Pn(e,i,l=1,s=1){let f=Math.max(10,Math.min(36,Number.isFinite(i)?i:18)),x=gt(f,1,l,s),b=Number.isFinite(e)?e:x;return Math.round((b-x)*10)/10}function _e(e,i,l=1,s=1,f=8,x=96){let b=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),p=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),E=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),w=Math.abs(p-E)>.03?p/E:1,C=Number.isFinite(i)?i:0,T=Math.max(f,Math.min(x,b*w+C));return Math.round(T*10)/10}function Sn(e,i){let l=(e.tagName||"").toLowerCase();if(!Ko.has(l)||l==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&Yo.test(e.semanticHints))return!1;let s=Math.max(10,Math.min(36,Number.isFinite(i)?i:18));return!(e.origCssPx>=s+1.25||e.origCssPx<=s-1.25&&e.textLength<240)}function vn(e){return e?`
      :root #bf-page-frame #bf-reader-content p,
      ${Ie},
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
      }`:""}function Ln(e,i,l){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Ie} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${e}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${i}
        ${l?"text-decoration: underline !important;":""}
      }`}function Rn(e,i){return e==="VERTICAL_SCROLL"?i?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":i?"bfChapterEnterNext":"bfChapterEnterPrev"}function Oe(e){return(e||"").replace(/\s+/g," ").trim()}function kn(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function An(e,i,l,s,f){let x=Oe(l);if(!x||!Array.isArray(e)||e.length===0)return null;let b=null,p=null;for(let E of e)if(!(!E||E.enabled===!1)&&!(s&&s.has(E.id))&&Oe(E.originalText)===x){if(E.elementPath&&E.elementPath!=="root"&&i&&E.elementPath===i)return E;!b&&typeof f=="number"&&typeof E.occurrenceIndex=="number"&&E.occurrenceIndex===f?b=E:!p&&typeof E.occurrenceIndex!="number"&&(p=E)}return b||p}var Xo=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,Nn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,Bn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Jo=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function Fn(e,i,l,s,f){if((e||"").toLowerCase().includes("backlink"))return!0;let b=(i||"").trim();return b.length>0&&Nn.test(b)||l&&Bn.test(l)?!0:!!(s&&f)}function On(e,i,l){let s=(e||"").toLowerCase();if(s.includes("backlink"))return!1;let f=(i||"").trim();return f.length>0&&Nn.test(f)||l&&Bn.test(l)?!1:s.includes("noteref")||s.includes("footnote")||f.length>0&&f.length<=6&&Xo.test(f)?!0:Jo.test(l||"")}function In(e,i=""){let l=(e||"").trim();if(!l)return null;let s=l.indexOf("#");if(s<0)return null;let f=l.slice(s+1).trim();if(!f)return null;let x=l.slice(0,s).trim();if(!x)return f;if(/^[a-z][a-z0-9+.-]*:/i.test(x))return null;let b=w=>{try{return decodeURIComponent(w)}catch{return w}},p=b(x).replace(/\\/g,"/").replace(/^\.\//,""),E=b(i).replace(/\\/g,"/");if(!E)return null;if(E.toLowerCase().endsWith("/"+p.toLowerCase())||E.toLowerCase()===p.toLowerCase())return f;if(!p.includes("/")){let w=E.split("/").pop()||"";if(w&&w.toLowerCase()===p.toLowerCase())return f}return null}var jo=new Set(["small","sup","sub","font"]);function _n(e,i,l,s){let f=(e||"").toLowerCase();return!jo.has(f)||s?!1:f==="sup"||f==="sub"?l>=60||i>=2&&l>=25:i>=3&&l>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let i=1,l=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",s="VERTICAL_SCROLL",f=0,x=0,b=0,p=1,E=[0],w=null,C=null,T=null,P=null,S=null,L=null,B=null,H=null,z=null,X="",U=0,Y="",Q="",ne=[],Ee=24,K=24,V=24,v=24,_=null,q=!1,ee=!1,bt="",xt=null,he=null,yt="",Et="[]",Mt="[]",wt="[]",Ct="false:false",$e="false:false:false",Tt=!1,He=!0,le=18,Pt=null,St=null,Me=new WeakMap,De=[],we=new WeakMap,Ce=[];function W(){let t=window.visualViewport,a=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(a?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function J(t,a){try{let n=JSON.stringify({schema:i,sessionId:l,type:t,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function We(){if(Ce.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&Ce.push({el:n,text:n.textContent||""})})}function vt(){try{let t=document.body||document.documentElement;if(!t)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",t.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");t.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let $n="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Hn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Dn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function Wn(t,a){let n=[],r=t,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let c=r.getAttribute("role");c&&n.push(c);let u=r.getAttribute("epub:type");u&&n.push(u),r=r.parentElement,o+=1}return n.join(" ")}function zn(){for(let t of De)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function Vn(t,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),c=[],u=new WeakMap,d=t.querySelectorAll($n),g=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let h=0;h<d.length;h++){let m=d[h];if(m.hasAttribute("data-bf-glossary")||m.hasAttribute("data-bf-ann")||m.hasAttribute("data-bf-bionic")||m.hasAttribute("data-bf-firstword")||m.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let y=m.tagName.toLowerCase(),R=window.getComputedStyle(m),M=Number.parseFloat(R.fontSize||"");if(!Number.isFinite(M)||M<1)continue;let k=Math.round(M/o*100)/100,A=m.style.getPropertyValue("font-size"),O=m.style.getPropertyPriority("font-size"),N=!!A;if(Hn.has(y)){let F=!m.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!m.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(y==="p"||y==="li"||y==="dd"||y==="blockquote"||y==="div"&&F)&&En(R.textAlign,g,!1)?m.setAttribute("data-bf-align-body","1"):m.removeAttribute("data-bf-align-body");let I=(m.textContent||"").replace(/\s+/g," ").trim().length,$=Wn(m,t),D=Sn({tagName:y,origCssPx:k,textLength:I,hasExplicitInlineFontSize:N,semanticHints:$,isLeafBlock:F},n),j=!D&&k<n?8:9;u.set(m,k),c.push({el:m,tagName:y,origCssPx:k,origInlineFontSize:A,origInlinePriority:O,isUnifiedProse:D,minPx:j})}else{let F=n,I=m.parentElement;for(;I&&I!==t;){let Re=u.get(I);if(Re!==void 0){F=Re;break}I=I.parentElement}let $=`${typeof m.className=="string"?m.className:""} ${m.id||""} ${m.getAttribute("role")||""} ${m.getAttribute("epub:type")||""}`,D=Dn.test($),j=y==="small"||y==="sub"||y==="sup";if(!j&&!N&&!D&&Math.abs(k-F)<.75)continue;let ae=k<n||j?8:9;u.set(m,k),c.push({el:m,tagName:y,origCssPx:k,origInlineFontSize:A,origInlinePriority:O,isUnifiedProse:!1,minPx:ae})}}De=c,Pt=r}function qn(t,a,n,r){let o=Pn(t,le,a,n),c=r&&Math.abs(o)<.05;for(let u of De){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-le)>=.4){let h=_e(le,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${h}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&He&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-le)>=.5){let h=_e(u.origCssPx,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${h}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let d=u.isUnifiedProse?le:u.origCssPx,g=_e(d,o,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${g}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function Lt(t=!0,a=!0){let n=G();We();let r=vt(),o=Ce.some(h=>yn(h.text));if(!o){let h=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),m=Math.min(40,h.length);for(let y=0;y<m;y++){let R=window.getComputedStyle(h[y]).textShadow;if(R&&R!=="none"){o=!0;break}}}let c=[],u=n.querySelectorAll("p, li, blockquote, dd");for(let h=0;h<u.length&&c.length<24;h++){let m=u[h];(m.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(m)}if(c.length<24){let h=n.querySelectorAll(`div${pt}`);for(let m=0;m<h.length&&c.length<24;m++){let y=h[m];if(y.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(y.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(y)}}let d=c.map(h=>{let m=window.getComputedStyle(h),y=(h.textContent||"").replace(/\s+/g," ").trim().length,R=Number.parseFloat(m.fontSize||"18")||18,M=Number.parseInt(m.fontWeight||"400",10)||400,k=m.fontStyle==="italic"||m.fontStyle==="oblique",O=(m.textDecorationLine||m.textDecoration||"").toLowerCase().includes("underline"),N=Number.parseFloat(m.lineHeight||""),F=Number.isFinite(N)&&N>0?N:null,I=Number.parseFloat(m.marginBottom||"0")||0,$=Number.parseFloat(m.letterSpacing||"0"),D=Number.isFinite($)?$:0,j=(m.hyphens||m.webkitHyphens||"").toLowerCase();return{chars:y,fontSizePx:R,fontWeight:M,isItalic:k,isUnderline:O,lineHeightPx:F,marginBottomPx:I,letterSpacingPx:D,textAlign:m.textAlign||"start",hyphenAuto:j==="auto"}}),g=Tn(d,r,o);He=g.hasProse,le=g.fontSizePx,Vn(n,r,le,a),t&&J("epubCss",{hasProse:g.hasProse,fontSizePx:g.fontSizePx,fontWeight:g.fontWeight,fontItalic:g.fontItalic,fontUnderline:g.fontUnderline,textShadow:g.textShadow,lineHeight:g.lineHeight,paragraphSpacingEm:g.paragraphSpacingEm,letterSpacingEm:g.letterSpacingEm,textAlign:g.textAlign,hyphenation:g.hyphenation,zoomScale:r})}function G(){if(P&&document.body.contains(P))return T=document.getElementById("bf-page-frame"),P;let t=document.getElementById("bf-reader-content");if(t)return P=t,t.classList.add("bookflow-reader-prose"),T=document.getElementById("bf-page-frame"),t;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),T=a,P=n,Gn(n),We(),n}function Gn(t){let a=t.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let c=a[o];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let d=c.children[0],g=d.tagName.toLowerCase();if(g!=="small"&&g!=="sup"&&g!=="sub"&&g!=="font")continue;let h=(d.textContent||"").replace(/\s+/g," ").trim().length;h<Math.floor(u*.92)||n.push({el:d,tag:g,len:h})}let r=0;for(;r<n.length;){let o=n[r].tag,c=r+1,u=n[r].len;for(;c<n.length&&n[c].tag===o;)n[c].len>u&&(u=n[c].len),c++;if(_n(o,c-r,u,!1))for(let d=r;d<c;d++){let g=n[d].el,h=g.parentNode;if(h){for(;g.firstChild;)h.insertBefore(g.firstChild,g);h.removeChild(g)}}r=c}}function Un(){if(S&&S.parentNode===document.body)return S;let t=document.getElementById("bf-end-spacer");if(t)return S=t,t;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),S=a,a}function Yn(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),w=t,t}function Kn(){if(C&&C.parentNode)return C;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),C=t,t}function oe(t,a){let n=t.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){o.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),t.normalize())}function Rt(t,a){let n=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let c=o.parentElement;c&&o.nodeValue&&o.nodeValue.trim().length>0&&!c.closest(a)&&n.push(o),o=r.nextNode()}return n}function Xn(t,a){if(oe(t,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let c=JSON.parse(a);Array.isArray(c)&&(n=c)}catch{return}let r=fn(n);if(r.length===0)return;let o=Rt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of o){let u=c.nodeValue||"",d=hn(u,r);if(d.length===1&&d[0].ruleId===null)continue;let g=c.parentNode;if(!g)continue;let h=document.createDocumentFragment();for(let m of d)if(m.ruleId===null)m.text&&h.appendChild(document.createTextNode(m.text));else{let y=document.createElement("span");y.setAttribute("data-bf-glossary",m.ruleId),y.setAttribute("data-bf-orig",m.originalText??""),y.className="bf-glossary-term",y.textContent=m.text,h.appendChild(y)}g.replaceChild(h,c)}}let Jn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",ze="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Te(t,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,c=o.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let u="";for(let d=0;d<o.childNodes.length;d++)u+=n(o.childNodes[d]);return u};return n(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function jn(t){let a=[],n=t.querySelectorAll(Jn);for(let r=0;r<n.length;r++){let o=n[r];o===t||o.closest("script, style, svg")||o.querySelector(ze)||a.push(o)}return a}function Zn(t,a){let n=a;for(;n&&n!==t&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector(ze)||o==="div"&&!r.querySelector(ze))return r}n=n.parentNode}return null}function Qn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=Me.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function eo(t,a){if(Qn(t),!a||a==="[]")return;let n=[];try{let d=JSON.parse(a);Array.isArray(d)&&(n=d)}catch{return}let r=n.filter(d=>!!(d&&d.enabled!==!1&&d.originalText));if(r.length===0)return;let o=jn(t),c=new Set,u=new Map;for(let d of o){let g=Me.get(d);if(!g){if(g={origHtml:d.innerHTML,origText:Te(d,!0),elementPath:Pe(d)},!g.origText)continue;Me.set(d,g)}let h=Oe(g.origText),m=u.get(h)??0;u.set(h,m+1);let y=An(r,g.elementPath,g.origText,c,m);if(!y)continue;c.add(y.id);let R=kn(y.editedText),M=document.createDocumentFragment();R.split(`
`).forEach((A,O)=>{O>0&&M.appendChild(document.createElement("br")),A.length>0&&M.appendChild(document.createTextNode(A))}),d.textContent="",d.appendChild(M),d.setAttribute("data-bf-para-edit",y.id),d.classList.add("bf-para-edited")}}function to(t,a){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),c=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${c}, ${a})`}function no(t,a){if(oe(t,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=Rt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let c=(o.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let d=r[u],g=d.nodeValue||"",h=g.indexOf(c);if(h===-1)continue;let m=d.parentNode;if(!m)break;let y=document.createDocumentFragment(),R=h>0?document.createTextNode(g.slice(0,h)):null;R&&y.appendChild(R);let M=document.createElement("span");M.setAttribute("data-bf-ann",o.id),M.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(M.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):o.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=o.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):o.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=o.colorHex||"#F59E0B"):(M.style.backgroundColor=to(o.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),o.note&&o.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=g.slice(h,h+c.length),y.appendChild(M);let k=h+c.length<g.length?document.createTextNode(g.slice(h+c.length)):null;k&&y.appendChild(k),m.replaceChild(y,d);let A=[];R&&R.nodeValue&&R.nodeValue.trim().length>0&&A.push(R),k&&k.nodeValue&&k.nodeValue.trim().length>0&&A.push(k),r.splice(u,1,...A);break}}}function oo(t,a,n){if(oe(t,"data-bf-bionic"),oe(t,"data-bf-firstword"),!a&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let c=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),u=[],d=c.nextNode();for(;d;){let h=d.parentElement;h&&d.nodeValue&&d.nodeValue.trim()&&!h.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(d),d=c.nextNode()}let g=!1;for(let h of u){let m=h.nodeValue||"",y=h.parentNode;if(!y)continue;let R=m.split(/(\s+)/),M=document.createDocumentFragment(),k=!1;for(let A of R){if(!A||/^\s+$/.test(A)){M.appendChild(document.createTextNode(A));continue}let O=A.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!g&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(A)){g=!0,k=!0;let N=document.createElement("span");N.setAttribute("data-bf-firstword","1"),N.style.fontWeight="700",N.style.color="var(--bf-link)",N.textContent=A,M.appendChild(N);continue}if(a&&O){k=!0;let N=O[1],F=O[2],I=O[3],$=F.length<=3?1:Math.ceil(F.length*.48);N&&M.appendChild(document.createTextNode(N));let D=document.createElement("span");D.setAttribute("data-bf-bionic","1"),D.style.fontWeight="700",D.textContent=F.slice(0,$),M.appendChild(D),M.appendChild(document.createTextNode(F.slice($)+I));continue}M.appendChild(document.createTextNode(A))}k&&y.replaceChild(M,h)}})}function ro(t){We();for(let n of Ce)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function ao(t,a,n){t.querySelectorAll("[style]").forEach(o=>{let c=o;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(n)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(a){let d=(c.style.color||"").trim().toLowerCase();(d==="black"||d==="#000"||d==="#000000"||d.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function io(t,a){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let c=we.get(o);c&&(c.margin?o.style.setProperty("margin",c.margin):(c.marginTop&&o.style.setProperty("margin-top",c.marginTop),c.marginBottom&&o.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&o.style.setProperty("line-height",c.lineHeight),we.delete(o))}else{if(we.has(o)||we.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let c=o.style.getPropertyValue("margin-left"),u=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),c&&o.style.setProperty("margin-left",c),u&&o.style.setProperty("margin-right",u)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function kt(t){let a={...t};delete a.targetPage,delete a.scrollToEnd,_=a,x+=1;let n=s;t.mode&&(s=t.mode);let r=document.documentElement,o=G(),c=Yn(),u=Kn(),d=t.customFontsCss||"";d!==bt&&(u.textContent=d,bt=d);let g=!!(t.usePublisherStyles??!0);xt!==g&&(ro(g),xt=g,he=null),Pt!==g&&(zn(),c.textContent="",he=null,Lt(!1,g));let{vw:h,vh:m}=W(),y=Math.max(4,Number(t.marginHorizontalPx??24)),R=Math.max(4,Number(t.marginVerticalPx??24)),M=Math.max(4,Number(t.marginLeftPx??y)),k=Math.max(4,Number(t.marginRightPx??y)),A=Math.max(4,Number(t.marginTopPx??R)),O=Math.max(4,Number(t.marginBottomPx??R));Ee=Math.round((A+O)/2),K=M,V=A,v=O;let N=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),F=Math.max(.7,Math.min(2,Number(t.fontScale??1))),I=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),$=he??(he=vt()),D=gt(N,F,I,$),j=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",ae=!!t.isEpubDefault,Re=Math.max(300,Math.min(800,Number(t.fontWeight??400))),bo=ae?null:bn(j),Ye=xn(Re,bo),ke=!!(t.fontItalic??!1),Ot=!!(t.fontUnderline??!1),xo=!!(t.textShadow??!1),yo=!!(t.fontSmoothing??!0),It=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),_t=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),$t=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Ke=t.textAlign||"epub-default",Ht=Ke!=="epub-default",ue=!!(t.preservePublisherTypography??(ae&&g)),Eo=t.backgroundColor||"#F7F3EA",Mo=t.textColor||"#231F1A",wo=t.linkColor||"#1D4ED8",de=!!(t.isDarkTheme??!1),Xe=!!(t.overridePublisherColors??!0),Dt=!!(t.hyphenation??!1),Je=typeof t.indentFirstLineEm=="number"&&Number.isFinite(t.indentFirstLineEm)?Math.max(0,Math.min(3,t.indentFirstLineEm)):t.indentFirstLine?1.5:0,Wt=!!(t.trimBlankLines??!1),zt=!!(t.twoColumnOnWide??!1),je=!!(t.invertImageInDarkMode??!1),Ze=!!(t.transparentImageBackground??!1),Co=!!(t.hasBackgroundTexture??!1),Qe=nn({viewportWidthPx:h,marginLeftPx:M,marginRightPx:k,twoColumnOnWide:zt});r.style.setProperty("--bf-bg",Eo),r.style.setProperty("--bf-fg",Mo),r.style.setProperty("--bf-link",wo),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${D}px`),r.style.setProperty("--bf-font-weight",String(Ye)),r.style.setProperty("--bf-line-height",String(It)),r.style.setProperty("--bf-para-gap",`${_t}em`),r.style.setProperty("--bf-letter-spacing",`${$t}em`),r.style.setProperty("--bf-margin-h",`${y}px`),r.style.setProperty("--bf-margin-v",`${R}px`),r.style.setProperty("--bf-text-align",Ht?Ke:"start");let et=s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL",To=s==="PROTO_B_CONTROLLED_LAYOUT";o.style.transform="",T&&(T.style.height=""),X="";let Po=Xe?`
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
      }`:"",Vt=et?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${h}px !important;
        height: ${m}px !important;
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
        height: ${m}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${m}px !important;
        padding: ${A}px ${k}px ${O}px ${M}px !important;
        column-width: ${Qe.columnWidthPx}px !important;
        column-gap: ${Qe.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
      }`:To?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(h)}px !important;
        height: ${Math.round(m)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${A}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(m)-A-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${k}px 0 ${M}px !important;
      }`:`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        min-height: 100% !important;
        height: auto !important;
        overflow-y: visible !important;
        overflow-x: clip !important;
        scrollbar-width: none;
        scrollbar-gutter: stable;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        min-height: 100% !important;
        height: auto !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${A}px ${k}px ${O}px ${M}px !important;
        overflow-x: hidden;
      }`,So=Math.max(160,Math.floor(m)-A-O-24),tt=et?`${Qe.contentMaxWidthPx}px`:"100%",qt=Co?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",be=ae?"":"font-family: var(--bf-font-family) !important;",Gt=Mn(ae),Ae="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let ie=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(ie)){let me=typeof ie[0]?.bodyFontFamilyCss=="string"?ie[0].bodyFontFamilyCss:"";Ae=wn(ie,ae,me)}}catch{Ae=""}let Ut=Ht?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Yt=Cn(Dt),vo=ke?"font-style: italic !important;":"font-style: normal !important;",Kt=ke?"font-style: italic !important;":"",Xt=Ot?"text-decoration: underline !important;":"text-decoration: none;",Jt=gn(xo,de),xe=pn(yo),Lo=Je>0?`#bf-reader-content p { text-indent: ${Number(Je.toFixed(2))}em !important; }`:"",Ro=Wt?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",ko=Math.abs(I-$)>.03?`font-size: ${(I/$*100).toFixed(2)}%;`:"",Ao=vn(He),No=Ln(be,Kt,Ot),Bo=ue?`
      html {
        ${ko}
      }
      html, body {
        ${qt}
        color: var(--bf-fg);
        ${xe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Vt}
      #bf-reader-content {
        ${xe}
      }
      ${Ao}
      ${Gt}
      ${Ut}
      ${Yt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Jt}
      ${Ae}
      `:`
      html, body {
        ${qt}
        color: var(--bf-fg);
        ${be}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${xe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Vt}
      #bf-reader-content {
        ${be}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${xe}
        ${Xt}
      }
      #bf-reader-content p,
      ${Ie},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${be}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${xe}
        ${vo}
        ${Xt}
      }
      ${No}
      ${Gt}
      ${Ut}
      ${Yt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${g?"":be}
        ${Kt}
        text-wrap: balance;
      }
      ${g?"":`
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      `}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${Jt}
      ${Ae}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Bo}
      ${Lo}
      ${Ro}
      #bf-reader-content a[epub\\:type~="backlink"],
      #bf-reader-content a[role="doc-backlink"],
      #bf-reader-content a[href*="#fnref"],
      #bf-reader-content a[href*="#fn_ref"],
      #bf-reader-content a[href*="#fn-ref"],
      #bf-reader-content a[href*="#ftnref"],
      #bf-reader-content a[href*="#note_ref"],
      #bf-reader-content a[href*="#note-ref"],
      #bf-reader-content a[href*="#noteref"],
      #bf-reader-content a[href*="#back"],
      #bf-reader-content a[class*="backlink"],
      #bf-reader-content a[class*="footnote-back"] {
        position: relative;
      }
      #bf-reader-content a[epub\\:type~="backlink"]::after,
      #bf-reader-content a[role="doc-backlink"]::after,
      #bf-reader-content a[href*="#fnref"]::after,
      #bf-reader-content a[href*="#fn_ref"]::after,
      #bf-reader-content a[href*="#fn-ref"]::after,
      #bf-reader-content a[href*="#ftnref"]::after,
      #bf-reader-content a[href*="#note_ref"]::after,
      #bf-reader-content a[href*="#note-ref"]::after,
      #bf-reader-content a[href*="#noteref"]::after,
      #bf-reader-content a[href*="#back"]::after,
      #bf-reader-content a[class*="backlink"]::after,
      #bf-reader-content a[class*="footnote-back"]::after {
        content: "";
        position: absolute;
        inset: -10px -12px;
      }
      #bf-reader-content figure {
        max-width: ${tt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${So}px !important;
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
        ${g?"":"font-size: 0.88em;"}
        max-width: ${tt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${tt} !important;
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
      ${Po}
    `;let jt=`${de}:${Xe}`;jt!==yt&&(ao(o,de,Xe),yt=jt),St!==ue&&(io(o,ue),St=ue),qn(D,I,$,ue);let nt=t.paragraphEditsJson||"[]",ot=t.glossaryJson||"[]",rt=t.annotationsJson||"[]",Zt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,at=nt!==Mt;at&&(oe(o,"data-bf-bionic"),oe(o,"data-bf-firstword"),oe(o,"data-bf-ann"),oe(o,"data-bf-glossary"),eo(o,nt),Mt=nt);let it=at||ot!==Et,lt=it||rt!==wt,Qt=lt||Zt!==Ct;it&&(Xn(o,ot),Et=ot),lt&&(no(o,rt),wt=rt),Qt&&(oo(o,!!t.bionicReading,!!t.highlightFirstWord),Ct=Zt),(at||it||lt||Qt)&&(U+=1,Y=""),Q=cn({mode:s,viewportWidthPx:h,viewportHeightPx:m,marginLeftPx:M,marginRightPx:k,marginTopPx:A,marginBottomPx:O,fontFamilyCss:j,effectiveFontPx:D,fontWeight:Ye,fontItalic:ke,lineHeight:It,paragraphSpacingEm:_t,letterSpacingEm:$t,textAlign:Ke,hyphenation:Dt,indentFirstLineEm:Je,trimBlankLines:Wt,twoColumnOnWide:zt,usePublisherStyles:g,preservePublisherTypography:ue,contentEpoch:U});let st=`${de}:${Ze}:${je}`,en=Ze||de&&je;if(st!==$e&&(en||Tt)){$e=st,Tt=en;let ie=x;mn(o,{transparentImageBackground:Ze,invertImageInDarkMode:je,isDarkTheme:de},()=>{if(ie!==x)return;U+=1,Y="";let me=Ne(q,ee);ce(me?Number.MAX_SAFE_INTEGER:b,!1,me)})}else $e=st;!et&&!t.scrollToEnd&&(n!==s||t.targetPage===0)&&window.scrollTo(0,0);let ct=document.fonts;if(!ae&&ct&&typeof ct.load=="function"){let ie=j.split(",")[0]?.trim()||"Literata",me=ke?"italic ":"";ct.load(`${me}${Ye} ${D}px ${ie}`).catch(()=>{})}lo(x),so(o,x)}function lo(t){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(t!==x)return;U+=1,Y="";let n=Ne(q,ee);ce(n?Number.MAX_SAFE_INTEGER:b,!n,n),J("fontsSettled",{epoch:t})}).catch(()=>{})}function so(t,a){t.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let c=()=>{if(a!==x)return;U+=1,Y="";let u=Ne(q,ee);ce(u?Number.MAX_SAFE_INTEGER:b,!1,u)};o.addEventListener("load",c,{once:!0}),o.addEventListener("error",c,{once:!0})})}let co=new Set(["img","svg","table","figure","pre"]),At="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function uo(t){let a=[],n=t.querySelectorAll(At),r=t.getBoundingClientRect(),o=z??(z=document.createRange());for(let c=0;c<n.length;c++){let u=n[c],d=u.tagName.toLowerCase();if(co.has(d)){let h=u.getBoundingClientRect();h.height>0&&a.push({top:h.top-r.top,bottom:h.bottom-r.top});continue}if((d==="blockquote"||d==="li")&&u.querySelector(At))continue;try{o.selectNodeContents(u);let h=o.getClientRects();if(h.length>0){for(let m=0;m<h.length;m++){let y=h[m];y.height>0&&y.width>0&&a.push({top:y.top-r.top,bottom:y.bottom-r.top})}continue}}catch{}let g=u.getBoundingClientRect();g.height>0&&a.push({top:g.top-r.top,bottom:g.bottom-r.top})}try{o.collapse(!0)}catch{}return a}function Nt(t,a,n){let r=G(),o=Math.max(120,Math.floor(n)-V-v),c=a[t]??0,u=t+1<a.length?a[t+1]:c+o,d=Math.max(1,Math.min(o,u-c+2));T&&T.style.setProperty("height",`${d}px`,"important"),r.style.transform=an(c,window.devicePixelRatio||1)}function ce(t,a=!1,n=!1,r){let o=performance.now(),{vw:c,vh:u}=W(),d=G(),g=Un();g.style.display="none";let h=1,m=0,y=[],R=!1;if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let N=Math.max(c,document.documentElement.scrollWidth,d.scrollWidth);h=on(N,c),y=[];let F=n?Math.max(0,h-1):t??b;if(t===void 0&&!n&&r&&r.isConnected){let I=ge(r),$=Math.max(0,I.left+(window.scrollX||0));F=Math.floor(($+2)/c)}m=te(F,h),g.style.display="block",g.style.left=`${rn(h,c)}px`,window.scrollTo({left:m*c,top:0,behavior:"auto"})}else if(s==="PROTO_B_CONTROLLED_LAYOUT"){let N=Math.max(120,Math.floor(u)-V-v);if(d.style.transform="",Q&&Q===Y&&ne.length>0)y=ne,R=!0;else{let I=Math.max(N,d.scrollHeight),$=uo(d);y=tn($,N,I),Y=Q,ne=y}h=Math.max(1,y.length);let F=n?Math.max(0,h-1):t??b;if(t===void 0&&!n&&r&&r.isConnected){let I=d.getBoundingClientRect(),$=ge(r).top-I.top;F=mt(y,$)}m=te(F,h),Nt(m,y,u)}else{let N=Math.max(u,document.documentElement.scrollHeight,d.scrollHeight);if(y=[],h=Math.max(1,Math.ceil(N/u)),n){let F=Math.max(0,N-u);window.scrollTo({top:F,left:0,behavior:"auto"}),m=Math.max(0,h-1)}else if(typeof t=="number"&&t>0){let F=te(t,h),I=Math.max(0,N-u),$=F>=h-1?I:F*u;window.scrollTo({top:$,left:0,behavior:"auto"}),m=F}else m=te(Math.round((window.scrollY||0)/u),h)}let M=`${s}:${h}:${Math.round(c*100)}x${Math.round(u*100)}:${y.length}:${y[y.length-1]??0}`;if(a&&M===X&&!n)return;X=M,f+=1,p=h,b=m,E=y;let k=Math.round((performance.now()-o)*100)/100,A=d.querySelector("p")||d,O=window.getComputedStyle(A);J("layout",{mode:s,layoutVersion:f,pageCount:p,currentPage:b,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:k,layoutCacheHit:R,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),re()}function Pe(t){let a=[],n=t,r=G();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,c=o.parentNode.children,u=0;for(let d=0;d<c.length;d++)if(c[d]===o){u=d;break}a.unshift(`${o.tagName.toLowerCase()}[${u}]`)}n=n.parentNode}return a.join("/")||"root"}let mo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",fo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function Ve(t,a,n){let r=t.querySelectorAll(mo),o=s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(n*.4,V+4)),u=Math.max(4,Math.min(a*.4,K+4));for(let d=0;d<r.length;d++){let g=r[d],h=g.tagName.toLowerCase();if((h==="blockquote"||h==="li")&&g.querySelector(fo))continue;let m=g.getBoundingClientRect();if(!(m.width<=0||m.height<=0)){if(o){if(m.right>u&&m.left<a-4&&m.bottom>0&&m.top<n)return g}else if(m.bottom>c&&m.top<n-4)return g}}return null}function ho(){let t=G(),{vw:a,vh:n}=W(),r=Math.min(a-24,Math.max(48,K+16)),o=Math.min(n-24,V+28),c="",u="root",d,g=Ve(t,a,n);if(g)u=Pe(g),g.id&&(d=g.id),c=(g.textContent||"").trim();else{let M=document.elementFromPoint(r,o);M&&M!==t&&t.contains(M)&&(u=Pe(M),M.id&&(d=M.id),c=(M.textContent||"").trim())}let h=c.replace(/\s+/g," ").trim(),m=h.slice(0,64),y=h.slice(64,96),R=p<=1?0:Math.min(1,Math.max(0,b/(p-1)));if(s==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-n);R=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:u,elementId:d,textOffset:0,quotePrefix:"",quoteExact:m,quoteSuffix:y,chapterProgress:R}}function re(){L=ho();let{vw:t,vh:a}=W();J("location",{anchor:L,progressInChapter:L.chapterProgress,pageHint:{index:b,pageCount:p,layoutVersion:f,viewportWidth:Math.round(t),viewportHeight:Math.round(a)}})}function Se(t){let{vw:a,vh:n}=W();if(b=te(t,p),s==="PROTO_A_JS_SCROLL"||s==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:b*a,top:0,behavior:"auto"});else if(s==="PROTO_B_CONTROLLED_LAYOUT")Nt(b,E,n);else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=b>=p-1?r:b*n;window.scrollTo({top:o,left:0,behavior:"auto"})}re()}function go(t){if(!t||t==="root")return null;let a=G(),n=t.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let c=Number.parseInt(o[2],10),u=a.children[c];if(!u)return null;a=u}return a}function qe(t){let a=(t||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let d=document.getElementById(r);if(d)return d}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let d=0;d<u.length;d++){let g=u[d],h=g.getAttribute("id");if(h&&h.toLowerCase()===c)return g;let m=g.getAttribute("name");if(m&&m.toLowerCase()===c)return g}return null}function ge(t){let a=t.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=t.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=t.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function pe(t,a="center",n){let{vw:r,vh:o}=W();if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let c=ge(t),u=Math.max(0,c.left+(window.scrollX||0)),d=te(Math.floor((u+2)/r),p);Se(d)}else if(s==="PROTO_B_CONTROLLED_LAYOUT"){let c=G();c.style.transform="";let u=c.getBoundingClientRect(),d=ge(t).top-u.top;Se(mt(E,d))}else if(a==="start"){let c=Math.max(0,document.documentElement.scrollHeight-o),u=ge(t).top,d=typeof n=="number"&&Number.isFinite(n)?n:Math.max(0,V),g=sn({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:d,maxScrollY:c});window.scrollTo({top:g,left:0,behavior:"auto"}),re()}else t.scrollIntoView({behavior:"auto",block:"center"}),re()}function po(t){let a=t.align==="start"?"start":"center",n=(t.fragment?qe(t.fragment):null)||(t.elementId?qe(t.elementId):null)||(t.elementPath?go(t.elementPath):null);if(!n){if(B=null,H=null,typeof t.chapterProgress=="number")if(s==="VERTICAL_SCROLL"){let{vh:o}=W(),c=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),re()}else p>1&&Se(Math.round(t.chapterProgress*(p-1)));return}let r=a==="start"&&B&&B===n&&typeof H=="number"&&Number.isFinite(H)?H:void 0;B=null,H=null,pe(n,a,r)}function Ge(t){try{let a=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!a||typeof a!="object"||ln(l,a.sessionId))return;switch(a.type){case"applyStyle":{q=!!a.payload?.scrollToEnd,ee=!1;let n=a.payload?.targetPage==null&&!q,{vw:r,vh:o}=W(),c=G(),u=s==="VERTICAL_SCROLL",d=u&&window.scrollY||0,g=u?Math.max(0,document.documentElement.scrollHeight-o):0,h=n?Ve(c,r,o):null,m=h&&u&&d>0?h.getBoundingClientRect().top:void 0;kt(a.payload||{});let y=s==="VERTICAL_SCROLL";if(n&&h&&h.isConnected&&y&&u&&d>0){let{vh:R}=W(),M=Math.max(0,document.documentElement.scrollHeight-R),k=m!==void 0?h.getBoundingClientRect().top-m:void 0,A=dt({oldScrollY:d,oldMaxScroll:g,newMaxScroll:M,anchorDeltaPx:k});window.scrollTo({top:A,left:0,behavior:"auto"}),B=h,H=m??null}else n&&h&&h.isConnected?(B=h,H=null):(B=null,H=null);ce(a.payload?.targetPage,!1,q,n?h:null);break}case"measure":ce(a.payload?.targetPage);break;case"goToPage":q=!1,Se(Number(a.payload?.index??0));break;case"goToEnd":{q=!0,ee=!1;let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),b=Math.max(0,p-1),re();break}case"goToAnchor":po(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),J("selection",{active:!1,text:""});break}case"chapterEnter":{let n=G(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=s==="PROTO_B_CONTROLLED_LAYOUT"?"bfChapterEnterOpacity":Rn(s,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{J("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ge),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ge):window.BookFlowBridge.onmessage=Ge);let Bt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',se=null;document.addEventListener("click",t=>{let a=t.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let M=n.getAttribute("data-bf-ann");if(M){J("annotationTapped",{id:M});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",c=In(o,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,d=(r.textContent||"").trim(),g=qe(c),h=!!r.closest(Bt),m=!!(g&&!g.closest(Bt));if(Fn(u,d,c,h,m)){t.preventDefault(),t.stopPropagation(),g?pe(g):se&&se.isConnected&&pe(se);return}if(On(u,d,c)&&g&&!h){t.preventDefault(),t.stopPropagation(),se=r;let M=g.closest("aside, li, p, div")||g,k=Te(M,!1).slice(0,1600)||(M.textContent||"").trim().slice(0,1600),{vw:A,vh:O}=W(),N=ut(r.getBoundingClientRect(),A,O);J("footnoteTapped",{href:o,label:d||"Footnote",inlineHtml:k,bounds:N});return}g?(t.preventDefault(),t.stopPropagation(),pe(g)):h&&se&&se.isConnected&&(t.preventDefault(),t.stopPropagation(),pe(se))}),window.addEventListener("touchstart",()=>{ee=!0,q=!1,B=null,H=null},{passive:!0});let ve=null;window.addEventListener("scroll",()=>{ve!==null&&window.clearTimeout(ve),ve=window.setTimeout(()=>{ve=null;let{vw:t,vh:a}=W();if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let n=te(Math.round((window.scrollX||0)/t),p),r=n*t;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==b&&(b=n,re())}else if(s==="VERTICAL_SCROLL"){let n=te(Math.round((window.scrollY||0)/a),p);n!==b&&(b=n),re()}},120)},{passive:!0});let Le=null;window.addEventListener("resize",()=>{Le!==null&&window.clearTimeout(Le),Le=window.setTimeout(()=>{Le=null,he=null;let{vw:t,vh:a}=W(),n=G(),r=s==="VERTICAL_SCROLL",o=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-a):0,u=r&&o>0?Ve(n,t,a):null,d=u?u.getBoundingClientRect().top:void 0;if(_&&kt(_),r&&o>0){let{vh:g}=W(),h=Math.max(0,document.documentElement.scrollHeight-g),m=u&&u.isConnected&&d!==void 0?u.getBoundingClientRect().top-d:void 0,y=dt({oldScrollY:o,oldMaxScroll:c,newMaxScroll:h,anchorDeltaPx:m});window.scrollTo({top:y,left:0,behavior:"auto"})}ce(r?void 0:b,!0)},80)},{passive:!0});let Ue=null;document.addEventListener("selectionchange",()=>{Ue!==null&&window.clearTimeout(Ue),Ue=window.setTimeout(()=>{let t=window.getSelection(),a=t?t.toString().trim():"";if(!a||!t||t.rangeCount===0){J("selection",{active:!1,text:""});return}let n=t.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:c}=W(),u=ut(r,o,c),d=G(),g=Zn(d,n.commonAncestorContainer),h=null;if(g){let m=Me.get(g),y=m?m.origText:Te(g,!0),R=Te(g,!1),M=m?m.elementPath:Pe(g);(y||R)&&(h={elementPath:M,originalText:y.slice(0,16e3),currentText:R.slice(0,16e3)})}J("selection",{active:!0,text:a.slice(0,1200),rect:u,paragraph:h})},90)});async function Ft(){G();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),Lt(),J("ready",{schema:i})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Ft()},{once:!0}):Ft()})();})();
