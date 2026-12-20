(()=>{function tn(e,i,l){let s=Math.max(1,Math.floor(i)),h=Math.max(s,Math.ceil(l));if(e.length===0){let C=[0];for(let T=s;T<h;T+=s)C.push(T);return C}let p=!0,x=[],b=-1/0,E=-1/0;for(let C=0;C<e.length;C++){let T=e[C];if(!Number.isFinite(T.top)||!Number.isFinite(T.bottom))continue;let S=T.top<0?0:T.top,A=T.bottom;A<=S||((S<b||S===b&&A<E)&&(p=!1),b=S,E=A,x.push(S===T.top?T:{top:S,bottom:A}))}p||x.sort((C,T)=>C.top-T.top||C.bottom-T.bottom);let P=[0],w=0;for(let C=0;C<x.length;C++){let T=x[C];if(!(T.bottom<=w))for(;T.bottom>w+s;){let S=T.top>w+4?Math.floor(T.top):w+s;if(S<=w||S>=h)break;P.push(S),w=S}}for(;P[P.length-1]+s<h-2;)P.push(P[P.length-1]+s);return P}function nn(e){let i=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,l=Math.max(120,Math.round(i*1e3)/1e3),s=Math.max(0,Math.floor(e.marginLeftPx)),h=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&l>=700){let x=Math.max(16,s+h),b=Math.max(120,Math.round((l-s-h-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:b,columnGapPx:x,contentMaxWidthPx:b}}let p=Math.max(120,Math.round((l-s-h)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:p,columnGapPx:s+h,contentMaxWidthPx:p}}function on(e,i){let l=Math.max(1,i),h=(Math.max(l,e)-2)/l;return Math.max(1,Math.ceil(h))}function rn(e,i){let l=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),s=Math.max(1,Number.isFinite(i)?i:360);return Math.max(0,Math.round((l*s-1)*1e3)/1e3)}function Ne(e,i){return!!(e&&!i)}function te(e,i){if(!Number.isFinite(e))return 0;let l=Math.max(0,i-1);return Math.min(l,Math.max(0,Math.round(e)))}function Fo(e,i=1){if(!Number.isFinite(e)||e===0)return 0;let l=Number.isFinite(i)&&i>0?Math.min(8,Math.max(.5,i)):1;return Math.round(Math.round(e*l)/l*1e4)/1e4}function an(e,i=1){if(!Number.isFinite(e)||e<=0)return"none";let l=Fo(e,i);return l<=0?"none":`translateY(-${l}px)`}function ln(e,i){return!e||!i?!0:e!==i}function ct(e,i,l){let s=Math.max(1,i),h=Math.max(1,l),p=w=>Number.isFinite(w)?Math.min(1,Math.max(0,w)):0,x=p(e.left/s),b=Math.max(x,p(e.right/s)),E=p(e.top/h),P=Math.max(E,p(e.bottom/h));return{left:x,top:E,right:b,bottom:P}}function ut(e){let i=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(i===0)return 0;let l=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(l===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let p=l+e.anchorDeltaPx;return Math.min(i,Math.max(0,Math.round(p)))}let s=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),h=Math.min(1,Math.max(0,l/s));return Math.min(i,Math.max(0,Math.round(h*i)))}function sn(e){let i=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(i===0)return 0;let l=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,s=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,h=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(i,Math.max(0,Math.round(l+(s-h))))}function dt(e,i,l=12){if(!Array.isArray(e)||e.length===0)return 0;let s=Number.isFinite(i)?i:0,h=Number.isFinite(l)?l:12,p=0;for(let x=0;x<e.length&&e[x]<=s+h;x++)p=x;return te(p,e.length)}function cn(e){return[e.mode,Math.round(e.viewportWidthPx*100),Math.round(e.viewportHeightPx*100),e.marginLeftPx,e.marginRightPx,e.marginTopPx,e.marginBottomPx,e.fontFamilyCss,Math.round(e.effectiveFontPx*100),e.fontWeight,e.fontItalic?1:0,Math.round(e.lineHeight*1e3),Math.round(e.paragraphSpacingEm*1e3),Math.round(e.letterSpacingEm*1e3),e.textAlign,e.hyphenation?1:0,e.indentFirstLine?1:0,e.trimBlankLines?1:0,e.twoColumnOnWide?1:0,e.usePublisherStyles?1:0,e.preservePublisherTypography?1:0,e.contentEpoch].join("|")}function Oo(e,i,l){if(i<4||l<4||e.length<i*l*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let s=0,h=0,p=0,x=0,b=0,E=Math.max(1,Math.floor(i/64)),P=Math.max(1,Math.floor(l/64)),w=Math.max(2,Math.floor(i*.04)),C=Math.max(2,Math.floor(l*.04));for(let z=0;z<l;z+=P)for(let X=0;X<i;X+=E){let U=(z*i+X)*4,Y=e[U],Q=e[U+1],ne=e[U+2];if(e[U+3]<20)continue;let K=Math.max(Y,Q,ne),V=Math.min(Y,Q,ne),v=K===0?0:(K-V)/K,_=.2126*Y+.7152*Q+.0722*ne;b++,v>.22&&_>45&&_<225&&x++,(X<w||X>=i-w||z<C||z>=l-C)&&(s++,_>=218&&(v<=.16||K-V<=16)?h++:_<=36&&(v<=.25||K-V<=18)&&p++)}if(s===0||b===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let T=h/s,S=p/s,A=x/b,B=T>=.78&&A<.35,$=S>=.78&&A<.35;return{isTextLikeLightBg:B,isTextLikeDarkBg:$,borderWhiteRatio:T,borderDarkRatio:S}}function Io(e,i){let l=new Uint8ClampedArray(e.length);for(let s=0;s<e.length;s+=4){let h=e[s],p=e[s+1],x=e[s+2],b=e[s+3];if(b===0){l[s]=0,l[s+1]=0,l[s+2]=0,l[s+3]=0;continue}let E=Math.max(h,p,x),P=Math.min(h,p,x),w=E-P,C=.2126*h+.7152*p+.0722*x;if(i.sourceBgMode==="light"){let T=Math.max(255-h,255-p,255-x),S=b;if(i.transparentBg){if(T<=22&&w<=22)S=0;else if(T<85&&w<40){let A=(T-22)/63;S=Math.round(b*Math.min(1,Math.max(0,A)))}}if(i.targetDarkBg&&S>0)if(w<32){let A=Math.min(1,Math.max(0,(235-C)/215)),B=Math.round(135+A*106);h=B,p=B+2,x=Math.min(255,B+6)}else C<90&&(h=Math.min(255,Math.round(h*1.28+18)),p=Math.min(255,Math.round(p*1.28)),x=Math.min(255,Math.round(x*1.28)));l[s]=h,l[s+1]=p,l[s+2]=x,l[s+3]=S}else{let T=Math.max(h,p,x),S=b;if(i.transparentBg){if(T<=24&&w<=22)S=0;else if(T<80&&w<38){let A=(T-24)/56;S=Math.round(b*Math.min(1,Math.max(0,A)))}}if(!i.targetDarkBg&&S>0&&w<32){let A=Math.min(1,Math.max(0,(C-20)/215)),B=Math.round(110-A*88);h=B,p=B,x=B}l[s]=h,l[s+1]=p,l[s+2]=x,l[s+3]=S}}return l}var _o=24,un=12*1024*1024,Z=new Map,fe=0;function Ho(e,i){let l=Z.get(e);if(l!==void 0&&(fe=Math.max(0,fe-l.length),Z.delete(e)),!(i.length>un)){for(;Z.size>=_o||fe+i.length>un&&Z.size>0;){let s=Z.keys().next().value;if(s===void 0)break;let h=Z.get(s)||"";Z.delete(s),fe=Math.max(0,fe-h.length)}Z.set(e,i),fe+=i.length}}function $o(e){let i=2166136261;for(let l=0;l<e.length;l++)i^=e.charCodeAt(l),i=Math.imul(i,16777619);return(i>>>0).toString(36)}function Do(e,i){return`${i.isDarkTheme?"D":"L"}_${i.transparentImageBackground?"T":"0"}_${i.invertImageInDarkMode?"I":"0"}_${$o(e)}_${e.length}`}function dn(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}async function Wo(e,i){if(!e||!i.transparentImageBackground&&!(i.isDarkTheme&&i.invertImageInDarkMode))return{src:e,mode:"original"};if(dn(e))return{src:e,mode:"original"};let l=Do(e,i),s=Z.get(l);if(s!==void 0)return Z.delete(l),Z.set(l,s),{src:s,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let h=await new Promise((C,T)=>{let S=new Image;/^https?:/i.test(e)&&(S.crossOrigin="anonymous"),S.onload=()=>C(S),S.onerror=()=>T(new Error("Image load error")),S.src=e}),p=h.naturalWidth,x=h.naturalHeight;if(p<8||x<8||p>2400||x>2400||p*x>4e6)return{src:e,mode:"original"};let b=document.createElement("canvas");b.width=p,b.height=x;let E=b.getContext("2d",{willReadFrequently:!0});if(!E)return{src:e,mode:"original"};E.drawImage(h,0,0);let P=E.getImageData(0,0,p,x),w=Oo(P.data,p,x);if(i.transparentImageBackground&&(w.isTextLikeLightBg||w.isTextLikeDarkBg)){let C=Io(P.data,{targetDarkBg:i.isDarkTheme,transparentBg:!0,sourceBgMode:w.isTextLikeLightBg?"light":"dark"});P.data.set(C),E.putImageData(P,0,0);let T=b.toDataURL("image/png");return Ho(l,T),{src:T,mode:"transparent-text"}}return i.isDarkTheme&&i.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Be=0;function mn(e,i,l){Be+=1;let s=Be,h=Array.from(e.querySelectorAll("img"));if(h.length===0)return;let p=i.transparentImageBackground||i.isDarkTheme&&i.invertImageInDarkMode,x=0;for(let b of h){if(b.getAttribute("data-bf-cover")==="true"||b.closest(".bf-cover-page")){b.removeAttribute("data-bf-invert"),b.removeAttribute("data-bf-processed");continue}let E=b.getAttribute("data-bf-orig-src")||b.getAttribute("src")||"";if(!E)continue;if(b.hasAttribute("data-bf-orig-src")||b.setAttribute("data-bf-orig-src",E),!p||dn(E)){b.getAttribute("src")!==E&&b.setAttribute("src",E),b.removeAttribute("data-bf-invert"),b.removeAttribute("data-bf-processed");continue}let P=b.dataset.bfResolvedUrl||b.currentSrc||b.src||E;P&&!P.startsWith("data:image/png")&&(b.dataset.bfResolvedUrl=P);let w=b.dataset.bfResolvedUrl||E;x+=1,Wo(w,i).then(C=>{s!==Be||!e.contains(b)||(C.mode==="transparent-text"?(b.removeAttribute("data-bf-invert"),b.setAttribute("data-bf-processed","transparent"),b.setAttribute("src",C.src)):C.mode==="css-invert"?(b.removeAttribute("data-bf-processed"),b.getAttribute("src")!==E&&b.setAttribute("src",E),b.setAttribute("data-bf-invert","true")):(b.removeAttribute("data-bf-invert"),b.removeAttribute("data-bf-processed"),b.getAttribute("src")!==E&&b.setAttribute("src",E)))}).finally(()=>{x-=1,x===0&&s===Be&&l&&l()})}}function zo(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Vo=/[\p{L}\p{N}_]/u;function Fe(e){return!!e&&Vo.test(e)}function fn(e){return!Array.isArray(e)||e.length===0?[]:e.map((l,s)=>({rule:l,index:s})).filter(({rule:l})=>!!(l&&l.enabled!==!1&&l.originalTerm&&l.originalTerm.length>0)).sort((l,s)=>{let h=s.rule.originalTerm.length-l.rule.originalTerm.length;return h!==0?h:l.index-s.index}).map(({rule:l})=>({rule:l,wholeWord:l.wholeWord!==!1,startsWord:Fe(l.originalTerm[0]),endsWord:Fe(l.originalTerm[l.originalTerm.length-1]),regex:new RegExp(zo(l.originalTerm),l.caseSensitive?"g":"gi")}))}function hn(e,i){if(!e||i.length===0)return[{text:e,ruleId:null,originalText:null}];let l=new Array(i.length);for(let p=0;p<i.length;p++)l[p]={start:-1,end:-1,matchedText:""};let s=[],h=0;for(;h<e.length;){let p=-1,x=-1,b=null,E="";for(let P=0;P<i.length;P++){let w=l[P];if(w.start===-2)continue;let C=i[P];if(w.start<h){C.regex.lastIndex=h;let T=C.regex.exec(e),S=!1;for(;T;){let A=T.index,B=A+T[0].length;if(C.wholeWord){let $=!C.startsWord||A===0||!Fe(e[A-1]),z=!C.endsWord||B>=e.length||!Fe(e[B]);if(!$||!z){C.regex.lastIndex=A+1,T=C.regex.exec(e);continue}}w.start=A,w.end=B,w.matchedText=T[0],S=!0;break}if(!S){w.start=-2;continue}}(p===-1||w.start<p||w.start===p&&w.end-w.start>x-p)&&(p=w.start,x=w.end,b=C.rule,E=w.matchedText)}if(b===null||p===-1){if(h===0)return[{text:e,ruleId:null,originalText:null}];s.push({text:e.slice(h),ruleId:null,originalText:null});break}p>h&&s.push({text:e.slice(h,p),ruleId:null,originalText:null}),s.push({text:b.replacementTerm??"",ruleId:b.id,originalText:E}),h=Math.max(x,p+1)}return s.length>0?s:[{text:e,ruleId:null,originalText:null}]}function ht(e,i,l=1,s=1){let h=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),p=Math.max(.7,Math.min(2,Number.isFinite(i)?i:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),b=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),E=Math.abs(x-b)>.03?x/b:1;return Math.round(h*p*E*10)/10}function gn(e,i){return e?`#bf-reader-content { text-shadow: ${i?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function pn(e){return e?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var qo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function bn(e){if(!e)return null;let i=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let l of qo)if(l.pattern.test(i))return l.weights;return null}function xn(e,i){let l=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!i||i.length===0)return l;let s=i[0],h=Math.abs(l-s);for(let p=1;p<i.length;p++){let x=i[p],b=Math.abs(l-x);(b<h||b===h&&x<s)&&(s=x,h=b)}return s}function yn(e){if(!e)return!1;let i=/text-shadow\s*:\s*([^;!}]+)/gi,l=i.exec(e);for(;l;){let s=l[1].trim().toLowerCase();if(s&&s!=="none"&&s!=="initial"&&s!=="inherit"&&s!=="unset")return!0;l=i.exec(e)}return!1}function ft(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Go=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function En(e,i,l){if(l)return!1;let s=ft(e),h=ft(i);return s==="epub-default"?!0:h==="epub-default"?s==="left":s===h}function Mn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function mt(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function Uo(e){let i=String(e||"").replace(/\s+/g," ").trim();if(!i||/[{};<>]/.test(i)||i.startsWith("@"))return null;let l=i.toLowerCase();return l==="html"||l===":root"?null:l==="body"||l==="html body"?"html body #bf-reader-content":i.includes("#bf-reader-content")?i:l.startsWith("body ")?`html body #bf-reader-content ${i.slice(5).trim()}`:l.startsWith("html body ")?`html body #bf-reader-content ${i.slice(10).trim()}`:`html body #bf-reader-content ${i}`}function wn(e,i,l){if(!Array.isArray(e)||e.length===0)return"";let s=[],h=mt(l);for(let p of e){if(!p||!Array.isArray(p.selectors)||p.selectors.length===0)continue;let x="";if(p.mode==="keep"){if(i||p.isBodyRole)continue;x=mt(p.originalFontFamilyCss)}else p.mode==="body"?x=i?h:"var(--bf-font-family)":p.mode==="replace"&&(x=mt(p.fontFamilyCss));if(!x)continue;let b=new Set,E=[];for(let P of p.selectors){let w=Uo(P);w&&!b.has(w)&&(b.add(w),E.push(w))}E.length!==0&&s.push(`${E.join(`,
      `)} {
        font-family: ${x} !important;
      }`)}return s.length===0?"":`
      ${s.join(`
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
      }`}function ye(e){if(e.length===0)return 0;let i=[...e].sort((h,p)=>h.value-p.value),l=i.reduce((h,p)=>h+Math.max(1,p.weight),0),s=0;for(let h of i)if(s+=Math.max(1,h.weight),s>=l/2)return h.value;return i[i.length-1].value}function Tn(e,i=1,l=!1){let s=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),h=e.reduce((v,_)=>v+Math.max(0,_.chars),0);if(e.length===0||h<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:l,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let p=e.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/s,weight:Math.max(1,v.chars)})),x=p.length>0?ye(p):18,b=Math.max(10,Math.min(36,Math.round(x))),E=e.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),P=E.length>0?ye(E):400,w=Math.max(300,Math.min(800,Math.round(P/100)*100)),C=0,T=0,S=0,A={},B=[],$=[],z=[];for(let v of e){let _=Math.max(1,v.chars);v.isItalic&&(C+=_),v.isUnderline&&(T+=_),v.hyphenAuto&&(S+=_);let q=ft(v.textAlign);A[q]=(A[q]??0)+_;let ee=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?B.push({value:v.lineHeightPx/ee,weight:_}):B.push({value:1.5,weight:_}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&$.push({value:v.marginBottomPx/ee,weight:_}),Number.isFinite(v.letterSpacingPx)&&z.push({value:v.letterSpacingPx/ee,weight:_})}let X=B.length>0?ye(B):1.7,U=Math.max(1.1,Math.min(2.6,Math.round(X*20)/20)),Y=$.length>0?ye($):1.15,Q=Math.max(0,Math.min(2.2,Math.round(Y*20)/20)),ne=z.length>0?ye(z):0,Ee=Math.max(-.04,Math.min(.24,Math.round(ne*100)/100)),K="epub-default",V=0;for(let[v,_]of Object.entries(A))_>V&&(K=v,V=_);return{hasProse:!0,fontSizePx:b,fontWeight:w,fontItalic:C>h*.6,fontUnderline:T>h*.6,textShadow:l,lineHeight:U,paragraphSpacingEm:Q,letterSpacingEm:Ee,textAlign:K,hyphenation:S>h*.5}}var gt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${gt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Yo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,Ko=new Set(["p","li","dd","dt","td","blockquote","div"]);function Pn(e,i,l=1,s=1){let h=Math.max(10,Math.min(36,Number.isFinite(i)?i:18)),p=ht(h,1,l,s),x=Number.isFinite(e)?e:p;return Math.round((x-p)*10)/10}function _e(e,i,l=1,s=1,h=8,p=96){let x=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),b=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),E=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),P=Math.abs(b-E)>.03?b/E:1,w=Number.isFinite(i)?i:0,C=Math.max(h,Math.min(p,x*P+w));return Math.round(C*10)/10}function Sn(e,i){let l=(e.tagName||"").toLowerCase();if(!Ko.has(l)||l==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&Yo.test(e.semanticHints))return!1;let s=Math.max(10,Math.min(36,Number.isFinite(i)?i:18));return!(e.origCssPx>=s+1.25||e.origCssPx<=s-1.25&&e.textLength<240)}function vn(e){return e?`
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
`).trim()}function An(e,i,l,s,h){let p=Oe(l);if(!p||!Array.isArray(e)||e.length===0)return null;let x=null,b=null;for(let E of e)if(!(!E||E.enabled===!1)&&!(s&&s.has(E.id))&&Oe(E.originalText)===p){if(E.elementPath&&E.elementPath!=="root"&&i&&E.elementPath===i)return E;!x&&typeof h=="number"&&typeof E.occurrenceIndex=="number"&&E.occurrenceIndex===h?x=E:!b&&typeof E.occurrenceIndex!="number"&&(b=E)}return x||b}var Xo=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,Nn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,Bn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Jo=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function Fn(e,i,l,s,h){if((e||"").toLowerCase().includes("backlink"))return!0;let x=(i||"").trim();return x.length>0&&Nn.test(x)||l&&Bn.test(l)?!0:!!(s&&h)}function On(e,i,l){let s=(e||"").toLowerCase();if(s.includes("backlink"))return!1;let h=(i||"").trim();return h.length>0&&Nn.test(h)||l&&Bn.test(l)?!1:s.includes("noteref")||s.includes("footnote")||h.length>0&&h.length<=6&&Xo.test(h)?!0:Jo.test(l||"")}function In(e,i=""){let l=(e||"").trim();if(!l)return null;let s=l.indexOf("#");if(s<0)return null;let h=l.slice(s+1).trim();if(!h)return null;let p=l.slice(0,s).trim();if(!p)return h;if(/^[a-z][a-z0-9+.-]*:/i.test(p))return null;let x=P=>{try{return decodeURIComponent(P)}catch{return P}},b=x(p).replace(/\\/g,"/").replace(/^\.\//,""),E=x(i).replace(/\\/g,"/");if(!E)return null;if(E.toLowerCase().endsWith("/"+b.toLowerCase())||E.toLowerCase()===b.toLowerCase())return h;if(!b.includes("/")){let P=E.split("/").pop()||"";if(P&&P.toLowerCase()===b.toLowerCase())return h}return null}var jo=new Set(["small","sup","sub","font"]);function _n(e,i,l,s){let h=(e||"").toLowerCase();return!jo.has(h)||s?!1:h==="sup"||h==="sub"?l>=60||i>=2&&l>=25:i>=3&&l>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let i=1,l=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",s="VERTICAL_SCROLL",h=0,p=0,x=0,b=1,E=[0],P=null,w=null,C=null,T=null,S=null,A=null,B=null,$=null,z=null,X="",U=0,Y="",Q="",ne=[],Ee=24,K=24,V=24,v=24,_=null,q=!1,ee=!1,pt="",bt=null,he=null,xt="",yt="[]",Et="[]",Mt="[]",wt="false:false",He="false:false:false",Ct=!1,$e=!0,le=18,Tt=null,Pt=null,Me=new WeakMap,De=[],we=new WeakMap,Ce=[];function W(){let t=window.visualViewport,a=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(a?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function J(t,a){try{let n=JSON.stringify({schema:i,sessionId:l,type:t,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function We(){if(Ce.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&Ce.push({el:n,text:n.textContent||""})})}function St(){try{let t=document.body||document.documentElement;if(!t)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",t.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");t.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let Hn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",$n=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Dn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function Wn(t,a){let n=[],r=t,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let c=r.getAttribute("role");c&&n.push(c);let u=r.getAttribute("epub:type");u&&n.push(u),r=r.parentElement,o+=1}return n.join(" ")}function zn(){for(let t of De)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function Vn(t,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),c=[],u=new WeakMap,d=t.querySelectorAll(Hn),g=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let f=0;f<d.length;f++){let m=d[f];if(m.hasAttribute("data-bf-glossary")||m.hasAttribute("data-bf-ann")||m.hasAttribute("data-bf-bionic")||m.hasAttribute("data-bf-firstword")||m.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let y=m.tagName.toLowerCase(),L=window.getComputedStyle(m),M=Number.parseFloat(L.fontSize||"");if(!Number.isFinite(M)||M<1)continue;let R=Math.round(M/o*100)/100,k=m.style.getPropertyValue("font-size"),O=m.style.getPropertyPriority("font-size"),N=!!k;if($n.has(y)){let F=!m.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!m.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(y==="p"||y==="li"||y==="dd"||y==="blockquote"||y==="div"&&F)&&En(L.textAlign,g,!1)?m.setAttribute("data-bf-align-body","1"):m.removeAttribute("data-bf-align-body");let I=(m.textContent||"").replace(/\s+/g," ").trim().length,H=Wn(m,t),D=Sn({tagName:y,origCssPx:R,textLength:I,hasExplicitInlineFontSize:N,semanticHints:H,isLeafBlock:F},n),j=!D&&R<n?8:9;u.set(m,R),c.push({el:m,tagName:y,origCssPx:R,origInlineFontSize:k,origInlinePriority:O,isUnifiedProse:D,minPx:j})}else{let F=n,I=m.parentElement;for(;I&&I!==t;){let Re=u.get(I);if(Re!==void 0){F=Re;break}I=I.parentElement}let H=`${typeof m.className=="string"?m.className:""} ${m.id||""} ${m.getAttribute("role")||""} ${m.getAttribute("epub:type")||""}`,D=Dn.test(H),j=y==="small"||y==="sub"||y==="sup";if(!j&&!N&&!D&&Math.abs(R-F)<.75)continue;let ae=R<n||j?8:9;u.set(m,R),c.push({el:m,tagName:y,origCssPx:R,origInlineFontSize:k,origInlinePriority:O,isUnifiedProse:!1,minPx:ae})}}De=c,Tt=r}function qn(t,a,n,r){let o=Pn(t,le,a,n),c=r&&Math.abs(o)<.05;for(let u of De){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-le)>=.4){let f=_e(le,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${f}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&$e&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-le)>=.5){let f=_e(u.origCssPx,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${f}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let d=u.isUnifiedProse?le:u.origCssPx,g=_e(d,o,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${g}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function vt(t=!0,a=!0){let n=G();We();let r=St(),o=Ce.some(f=>yn(f.text));if(!o){let f=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),m=Math.min(40,f.length);for(let y=0;y<m;y++){let L=window.getComputedStyle(f[y]).textShadow;if(L&&L!=="none"){o=!0;break}}}let c=[],u=n.querySelectorAll("p, li, blockquote, dd");for(let f=0;f<u.length&&c.length<24;f++){let m=u[f];(m.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(m)}if(c.length<24){let f=n.querySelectorAll(`div${gt}`);for(let m=0;m<f.length&&c.length<24;m++){let y=f[m];if(y.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(y.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(y)}}let d=c.map(f=>{let m=window.getComputedStyle(f),y=(f.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(m.fontSize||"18")||18,M=Number.parseInt(m.fontWeight||"400",10)||400,R=m.fontStyle==="italic"||m.fontStyle==="oblique",O=(m.textDecorationLine||m.textDecoration||"").toLowerCase().includes("underline"),N=Number.parseFloat(m.lineHeight||""),F=Number.isFinite(N)&&N>0?N:null,I=Number.parseFloat(m.marginBottom||"0")||0,H=Number.parseFloat(m.letterSpacing||"0"),D=Number.isFinite(H)?H:0,j=(m.hyphens||m.webkitHyphens||"").toLowerCase();return{chars:y,fontSizePx:L,fontWeight:M,isItalic:R,isUnderline:O,lineHeightPx:F,marginBottomPx:I,letterSpacingPx:D,textAlign:m.textAlign||"start",hyphenAuto:j==="auto"}}),g=Tn(d,r,o);$e=g.hasProse,le=g.fontSizePx,Vn(n,r,le,a),t&&J("epubCss",{hasProse:g.hasProse,fontSizePx:g.fontSizePx,fontWeight:g.fontWeight,fontItalic:g.fontItalic,fontUnderline:g.fontUnderline,textShadow:g.textShadow,lineHeight:g.lineHeight,paragraphSpacingEm:g.paragraphSpacingEm,letterSpacingEm:g.letterSpacingEm,textAlign:g.textAlign,hyphenation:g.hyphenation,zoomScale:r})}function G(){if(T&&document.body.contains(T))return C=document.getElementById("bf-page-frame"),T;let t=document.getElementById("bf-reader-content");if(t)return T=t,t.classList.add("bookflow-reader-prose"),C=document.getElementById("bf-page-frame"),t;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),C=a,T=n,Gn(n),We(),n}function Gn(t){let a=t.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let c=a[o];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let d=c.children[0],g=d.tagName.toLowerCase();if(g!=="small"&&g!=="sup"&&g!=="sub"&&g!=="font")continue;let f=(d.textContent||"").replace(/\s+/g," ").trim().length;f<Math.floor(u*.92)||n.push({el:d,tag:g,len:f})}let r=0;for(;r<n.length;){let o=n[r].tag,c=r+1,u=n[r].len;for(;c<n.length&&n[c].tag===o;)n[c].len>u&&(u=n[c].len),c++;if(_n(o,c-r,u,!1))for(let d=r;d<c;d++){let g=n[d].el,f=g.parentNode;if(f){for(;g.firstChild;)f.insertBefore(g.firstChild,g);f.removeChild(g)}}r=c}}function Un(){if(S&&S.parentNode===document.body)return S;let t=document.getElementById("bf-end-spacer");if(t)return S=t,t;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),S=a,a}function Yn(){if(P&&P.parentNode)return P;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),P=t,t}function Kn(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function oe(t,a){let n=t.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){o.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),t.normalize())}function Lt(t,a){let n=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let c=o.parentElement;c&&o.nodeValue&&o.nodeValue.trim().length>0&&!c.closest(a)&&n.push(o),o=r.nextNode()}return n}function Xn(t,a){if(oe(t,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let c=JSON.parse(a);Array.isArray(c)&&(n=c)}catch{return}let r=fn(n);if(r.length===0)return;let o=Lt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of o){let u=c.nodeValue||"",d=hn(u,r);if(d.length===1&&d[0].ruleId===null)continue;let g=c.parentNode;if(!g)continue;let f=document.createDocumentFragment();for(let m of d)if(m.ruleId===null)m.text&&f.appendChild(document.createTextNode(m.text));else{let y=document.createElement("span");y.setAttribute("data-bf-glossary",m.ruleId),y.setAttribute("data-bf-orig",m.originalText??""),y.className="bf-glossary-term",y.textContent=m.text,f.appendChild(y)}g.replaceChild(f,c)}}let Jn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",ze="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Te(t,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,c=o.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let u="";for(let d=0;d<o.childNodes.length;d++)u+=n(o.childNodes[d]);return u};return n(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function jn(t){let a=[],n=t.querySelectorAll(Jn);for(let r=0;r<n.length;r++){let o=n[r];o===t||o.closest("script, style, svg")||o.querySelector(ze)||a.push(o)}return a}function Zn(t,a){let n=a;for(;n&&n!==t&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector(ze)||o==="div"&&!r.querySelector(ze))return r}n=n.parentNode}return null}function Qn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=Me.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function eo(t,a){if(Qn(t),!a||a==="[]")return;let n=[];try{let d=JSON.parse(a);Array.isArray(d)&&(n=d)}catch{return}let r=n.filter(d=>!!(d&&d.enabled!==!1&&d.originalText));if(r.length===0)return;let o=jn(t),c=new Set,u=new Map;for(let d of o){let g=Me.get(d);if(!g){if(g={origHtml:d.innerHTML,origText:Te(d,!0),elementPath:Pe(d)},!g.origText)continue;Me.set(d,g)}let f=Oe(g.origText),m=u.get(f)??0;u.set(f,m+1);let y=An(r,g.elementPath,g.origText,c,m);if(!y)continue;c.add(y.id);let L=kn(y.editedText),M=document.createDocumentFragment();L.split(`
`).forEach((k,O)=>{O>0&&M.appendChild(document.createElement("br")),k.length>0&&M.appendChild(document.createTextNode(k))}),d.textContent="",d.appendChild(M),d.setAttribute("data-bf-para-edit",y.id),d.classList.add("bf-para-edited")}}function to(t,a){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),c=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${c}, ${a})`}function no(t,a){if(oe(t,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=Lt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let c=(o.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let d=r[u],g=d.nodeValue||"",f=g.indexOf(c);if(f===-1)continue;let m=d.parentNode;if(!m)break;let y=document.createDocumentFragment(),L=f>0?document.createTextNode(g.slice(0,f)):null;L&&y.appendChild(L);let M=document.createElement("span");M.setAttribute("data-bf-ann",o.id),M.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(M.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):o.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=o.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):o.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=o.colorHex||"#F59E0B"):(M.style.backgroundColor=to(o.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),o.note&&o.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=g.slice(f,f+c.length),y.appendChild(M);let R=f+c.length<g.length?document.createTextNode(g.slice(f+c.length)):null;R&&y.appendChild(R),m.replaceChild(y,d);let k=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&k.push(L),R&&R.nodeValue&&R.nodeValue.trim().length>0&&k.push(R),r.splice(u,1,...k);break}}}function oo(t,a,n){if(oe(t,"data-bf-bionic"),oe(t,"data-bf-firstword"),!a&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let c=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),u=[],d=c.nextNode();for(;d;){let f=d.parentElement;f&&d.nodeValue&&d.nodeValue.trim()&&!f.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(d),d=c.nextNode()}let g=!1;for(let f of u){let m=f.nodeValue||"",y=f.parentNode;if(!y)continue;let L=m.split(/(\s+)/),M=document.createDocumentFragment(),R=!1;for(let k of L){if(!k||/^\s+$/.test(k)){M.appendChild(document.createTextNode(k));continue}let O=k.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!g&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(k)){g=!0,R=!0;let N=document.createElement("span");N.setAttribute("data-bf-firstword","1"),N.style.fontWeight="700",N.style.color="var(--bf-link)",N.textContent=k,M.appendChild(N);continue}if(a&&O){R=!0;let N=O[1],F=O[2],I=O[3],H=F.length<=3?1:Math.ceil(F.length*.48);N&&M.appendChild(document.createTextNode(N));let D=document.createElement("span");D.setAttribute("data-bf-bionic","1"),D.style.fontWeight="700",D.textContent=F.slice(0,H),M.appendChild(D),M.appendChild(document.createTextNode(F.slice(H)+I));continue}M.appendChild(document.createTextNode(k))}R&&y.replaceChild(M,f)}})}function ro(t){We();for(let n of Ce)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function ao(t,a,n){t.querySelectorAll("[style]").forEach(o=>{let c=o;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(n)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(a){let d=(c.style.color||"").trim().toLowerCase();(d==="black"||d==="#000"||d==="#000000"||d.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function io(t,a){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let c=we.get(o);c&&(c.margin?o.style.setProperty("margin",c.margin):(c.marginTop&&o.style.setProperty("margin-top",c.marginTop),c.marginBottom&&o.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&o.style.setProperty("line-height",c.lineHeight),we.delete(o))}else{if(we.has(o)||we.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let c=o.style.getPropertyValue("margin-left"),u=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),c&&o.style.setProperty("margin-left",c),u&&o.style.setProperty("margin-right",u)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function Rt(t){let a={...t};delete a.targetPage,delete a.scrollToEnd,_=a,p+=1;let n=s;t.mode&&(s=t.mode);let r=document.documentElement,o=G(),c=Yn(),u=Kn(),d=t.customFontsCss||"";d!==pt&&(u.textContent=d,pt=d);let g=!!(t.usePublisherStyles??!0);bt!==g&&(ro(g),bt=g,he=null),Tt!==g&&(zn(),c.textContent="",he=null,vt(!1,g));let{vw:f,vh:m}=W(),y=Math.max(4,Number(t.marginHorizontalPx??24)),L=Math.max(4,Number(t.marginVerticalPx??24)),M=Math.max(4,Number(t.marginLeftPx??y)),R=Math.max(4,Number(t.marginRightPx??y)),k=Math.max(4,Number(t.marginTopPx??L)),O=Math.max(4,Number(t.marginBottomPx??L));Ee=Math.round((k+O)/2),K=M,V=k,v=O;let N=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),F=Math.max(.7,Math.min(2,Number(t.fontScale??1))),I=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),H=he??(he=St()),D=ht(N,F,I,H),j=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",ae=!!t.isEpubDefault,Re=Math.max(300,Math.min(800,Number(t.fontWeight??400))),bo=ae?null:bn(j),Ye=xn(Re,bo),ke=!!(t.fontItalic??!1),Ft=!!(t.fontUnderline??!1),xo=!!(t.textShadow??!1),yo=!!(t.fontSmoothing??!0),Ot=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),It=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),_t=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Ke=t.textAlign||"epub-default",Ht=Ke!=="epub-default",ue=!!(t.preservePublisherTypography??(ae&&g)),Eo=t.backgroundColor||"#F7F3EA",Mo=t.textColor||"#231F1A",wo=t.linkColor||"#1D4ED8",de=!!(t.isDarkTheme??!1),Xe=!!(t.overridePublisherColors??!0),$t=!!(t.hyphenation??!1),Dt=!!(t.indentFirstLine??!1),Wt=!!(t.trimBlankLines??!1),zt=!!(t.twoColumnOnWide??!1),Je=!!(t.invertImageInDarkMode??!1),je=!!(t.transparentImageBackground??!1),Co=!!(t.hasBackgroundTexture??!1),Ze=nn({viewportWidthPx:f,marginLeftPx:M,marginRightPx:R,twoColumnOnWide:zt});r.style.setProperty("--bf-bg",Eo),r.style.setProperty("--bf-fg",Mo),r.style.setProperty("--bf-link",wo),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${D}px`),r.style.setProperty("--bf-font-weight",String(Ye)),r.style.setProperty("--bf-line-height",String(Ot)),r.style.setProperty("--bf-para-gap",`${It}em`),r.style.setProperty("--bf-letter-spacing",`${_t}em`),r.style.setProperty("--bf-margin-h",`${y}px`),r.style.setProperty("--bf-margin-v",`${L}px`),r.style.setProperty("--bf-text-align",Ht?Ke:"start");let Qe=s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL",To=s==="PROTO_B_CONTROLLED_LAYOUT";o.style.transform="",C&&(C.style.height=""),X="";let Po=Xe?`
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
      }`:"",Vt=Qe?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${f}px !important;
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
        padding: ${k}px ${R}px ${O}px ${M}px !important;
        column-width: ${Ze.columnWidthPx}px !important;
        column-gap: ${Ze.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
      }`:To?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(f)}px !important;
        height: ${Math.round(m)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${k}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(m)-k-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${R}px 0 ${M}px !important;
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
      }`,So=Math.max(160,Math.floor(m)-k-O-24),et=Qe?`${Ze.contentMaxWidthPx}px`:"100%",qt=Co?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",be=ae?"":"font-family: var(--bf-font-family) !important;",Gt=Mn(ae),Ae="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let ie=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(ie)){let me=typeof ie[0]?.bodyFontFamilyCss=="string"?ie[0].bodyFontFamilyCss:"";Ae=wn(ie,ae,me)}}catch{Ae=""}let Ut=Ht?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Yt=Cn($t),vo=ke?"font-style: italic !important;":"font-style: normal !important;",Kt=ke?"font-style: italic !important;":"",Xt=Ft?"text-decoration: underline !important;":"text-decoration: none;",Jt=gn(xo,de),xe=pn(yo),Lo=Dt?"#bf-reader-content p { text-indent: 1.6em !important; }":"",Ro=Wt?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",ko=Math.abs(I-H)>.03?`font-size: ${(I/H*100).toFixed(2)}%;`:"",Ao=vn($e),No=Ln(be,Kt,Ft),Bo=ue?`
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
      ${Ae}
      ${Ut}
      ${Yt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Jt}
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
      ${Ae}
      ${Ut}
      ${Yt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${be}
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
        max-width: ${et} !important;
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
        max-width: ${et} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${et} !important;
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
    `;let jt=`${de}:${Xe}`;jt!==xt&&(ao(o,de,Xe),xt=jt),Pt!==ue&&(io(o,ue),Pt=ue),qn(D,I,H,ue);let tt=t.paragraphEditsJson||"[]",nt=t.glossaryJson||"[]",ot=t.annotationsJson||"[]",Zt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,rt=tt!==Et;rt&&(oe(o,"data-bf-bionic"),oe(o,"data-bf-firstword"),oe(o,"data-bf-ann"),oe(o,"data-bf-glossary"),eo(o,tt),Et=tt);let at=rt||nt!==yt,it=at||ot!==Mt,Qt=it||Zt!==wt;at&&(Xn(o,nt),yt=nt),it&&(no(o,ot),Mt=ot),Qt&&(oo(o,!!t.bionicReading,!!t.highlightFirstWord),wt=Zt),(rt||at||it||Qt)&&(U+=1,Y=""),Q=cn({mode:s,viewportWidthPx:f,viewportHeightPx:m,marginLeftPx:M,marginRightPx:R,marginTopPx:k,marginBottomPx:O,fontFamilyCss:j,effectiveFontPx:D,fontWeight:Ye,fontItalic:ke,lineHeight:Ot,paragraphSpacingEm:It,letterSpacingEm:_t,textAlign:Ke,hyphenation:$t,indentFirstLine:Dt,trimBlankLines:Wt,twoColumnOnWide:zt,usePublisherStyles:g,preservePublisherTypography:ue,contentEpoch:U});let lt=`${de}:${je}:${Je}`,en=je||de&&Je;if(lt!==He&&(en||Ct)){He=lt,Ct=en;let ie=p;mn(o,{transparentImageBackground:je,invertImageInDarkMode:Je,isDarkTheme:de},()=>{if(ie!==p)return;U+=1,Y="";let me=Ne(q,ee);ce(me?Number.MAX_SAFE_INTEGER:x,!1,me)})}else He=lt;!Qe&&!t.scrollToEnd&&(n!==s||t.targetPage===0)&&window.scrollTo(0,0);let st=document.fonts;if(!ae&&st&&typeof st.load=="function"){let ie=j.split(",")[0]?.trim()||"Literata",me=ke?"italic ":"";st.load(`${me}${Ye} ${D}px ${ie}`).catch(()=>{})}lo(p),so(o,p)}function lo(t){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(t!==p)return;U+=1,Y="";let n=Ne(q,ee);ce(n?Number.MAX_SAFE_INTEGER:x,!n,n),J("fontsSettled",{epoch:t})}).catch(()=>{})}function so(t,a){t.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let c=()=>{if(a!==p)return;U+=1,Y="";let u=Ne(q,ee);ce(u?Number.MAX_SAFE_INTEGER:x,!1,u)};o.addEventListener("load",c,{once:!0}),o.addEventListener("error",c,{once:!0})})}let co=new Set(["img","svg","table","figure","pre"]),kt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function uo(t){let a=[],n=t.querySelectorAll(kt),r=t.getBoundingClientRect(),o=z??(z=document.createRange());for(let c=0;c<n.length;c++){let u=n[c],d=u.tagName.toLowerCase();if(co.has(d)){let f=u.getBoundingClientRect();f.height>0&&a.push({top:f.top-r.top,bottom:f.bottom-r.top});continue}if((d==="blockquote"||d==="li")&&u.querySelector(kt))continue;try{o.selectNodeContents(u);let f=o.getClientRects();if(f.length>0){for(let m=0;m<f.length;m++){let y=f[m];y.height>0&&y.width>0&&a.push({top:y.top-r.top,bottom:y.bottom-r.top})}continue}}catch{}let g=u.getBoundingClientRect();g.height>0&&a.push({top:g.top-r.top,bottom:g.bottom-r.top})}try{o.collapse(!0)}catch{}return a}function At(t,a,n){let r=G(),o=Math.max(120,Math.floor(n)-V-v),c=a[t]??0,u=t+1<a.length?a[t+1]:c+o,d=Math.max(1,Math.min(o,u-c+2));C&&C.style.setProperty("height",`${d}px`,"important"),r.style.transform=an(c,window.devicePixelRatio||1)}function ce(t,a=!1,n=!1,r){let o=performance.now(),{vw:c,vh:u}=W(),d=G(),g=Un();g.style.display="none";let f=1,m=0,y=[],L=!1;if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let N=Math.max(c,document.documentElement.scrollWidth,d.scrollWidth);f=on(N,c),y=[];let F=n?Math.max(0,f-1):t??x;if(t===void 0&&!n&&r&&r.isConnected){let I=ge(r),H=Math.max(0,I.left+(window.scrollX||0));F=Math.floor((H+2)/c)}m=te(F,f),g.style.display="block",g.style.left=`${rn(f,c)}px`,window.scrollTo({left:m*c,top:0,behavior:"auto"})}else if(s==="PROTO_B_CONTROLLED_LAYOUT"){let N=Math.max(120,Math.floor(u)-V-v);if(d.style.transform="",Q&&Q===Y&&ne.length>0)y=ne,L=!0;else{let I=Math.max(N,d.scrollHeight),H=uo(d);y=tn(H,N,I),Y=Q,ne=y}f=Math.max(1,y.length);let F=n?Math.max(0,f-1):t??x;if(t===void 0&&!n&&r&&r.isConnected){let I=d.getBoundingClientRect(),H=ge(r).top-I.top;F=dt(y,H)}m=te(F,f),At(m,y,u)}else{let N=Math.max(u,document.documentElement.scrollHeight,d.scrollHeight);if(y=[],f=Math.max(1,Math.ceil(N/u)),n){let F=Math.max(0,N-u);window.scrollTo({top:F,left:0,behavior:"auto"}),m=Math.max(0,f-1)}else if(typeof t=="number"&&t>0){let F=te(t,f),I=Math.max(0,N-u),H=F>=f-1?I:F*u;window.scrollTo({top:H,left:0,behavior:"auto"}),m=F}else m=te(Math.round((window.scrollY||0)/u),f)}let M=`${s}:${f}:${Math.round(c*100)}x${Math.round(u*100)}:${y.length}:${y[y.length-1]??0}`;if(a&&M===X&&!n)return;X=M,h+=1,b=f,x=m,E=y;let R=Math.round((performance.now()-o)*100)/100,k=d.querySelector("p")||d,O=window.getComputedStyle(k);J("layout",{mode:s,layoutVersion:h,pageCount:b,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:R,layoutCacheHit:L,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),re()}function Pe(t){let a=[],n=t,r=G();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,c=o.parentNode.children,u=0;for(let d=0;d<c.length;d++)if(c[d]===o){u=d;break}a.unshift(`${o.tagName.toLowerCase()}[${u}]`)}n=n.parentNode}return a.join("/")||"root"}let mo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",fo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function Ve(t,a,n){let r=t.querySelectorAll(mo),o=s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(n*.4,V+4)),u=Math.max(4,Math.min(a*.4,K+4));for(let d=0;d<r.length;d++){let g=r[d],f=g.tagName.toLowerCase();if((f==="blockquote"||f==="li")&&g.querySelector(fo))continue;let m=g.getBoundingClientRect();if(!(m.width<=0||m.height<=0)){if(o){if(m.right>u&&m.left<a-4&&m.bottom>0&&m.top<n)return g}else if(m.bottom>c&&m.top<n-4)return g}}return null}function ho(){let t=G(),{vw:a,vh:n}=W(),r=Math.min(a-24,Math.max(48,K+16)),o=Math.min(n-24,V+28),c="",u="root",d,g=Ve(t,a,n);if(g)u=Pe(g),g.id&&(d=g.id),c=(g.textContent||"").trim();else{let M=document.elementFromPoint(r,o);M&&M!==t&&t.contains(M)&&(u=Pe(M),M.id&&(d=M.id),c=(M.textContent||"").trim())}let f=c.replace(/\s+/g," ").trim(),m=f.slice(0,64),y=f.slice(64,96),L=b<=1?0:Math.min(1,Math.max(0,x/(b-1)));if(s==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-n);L=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:u,elementId:d,textOffset:0,quotePrefix:"",quoteExact:m,quoteSuffix:y,chapterProgress:L}}function re(){A=ho();let{vw:t,vh:a}=W();J("location",{anchor:A,progressInChapter:A.chapterProgress,pageHint:{index:x,pageCount:b,layoutVersion:h,viewportWidth:Math.round(t),viewportHeight:Math.round(a)}})}function Se(t){let{vw:a,vh:n}=W();if(x=te(t,b),s==="PROTO_A_JS_SCROLL"||s==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*a,top:0,behavior:"auto"});else if(s==="PROTO_B_CONTROLLED_LAYOUT")At(x,E,n);else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=x>=b-1?r:x*n;window.scrollTo({top:o,left:0,behavior:"auto"})}re()}function go(t){if(!t||t==="root")return null;let a=G(),n=t.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let c=Number.parseInt(o[2],10),u=a.children[c];if(!u)return null;a=u}return a}function qe(t){let a=(t||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let d=document.getElementById(r);if(d)return d}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let d=0;d<u.length;d++){let g=u[d],f=g.getAttribute("id");if(f&&f.toLowerCase()===c)return g;let m=g.getAttribute("name");if(m&&m.toLowerCase()===c)return g}return null}function ge(t){let a=t.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=t.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=t.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function pe(t,a="center",n){let{vw:r,vh:o}=W();if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let c=ge(t),u=Math.max(0,c.left+(window.scrollX||0)),d=te(Math.floor((u+2)/r),b);Se(d)}else if(s==="PROTO_B_CONTROLLED_LAYOUT"){let c=G();c.style.transform="";let u=c.getBoundingClientRect(),d=ge(t).top-u.top;Se(dt(E,d))}else if(a==="start"){let c=Math.max(0,document.documentElement.scrollHeight-o),u=ge(t).top,d=typeof n=="number"&&Number.isFinite(n)?n:Math.max(0,V),g=sn({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:d,maxScrollY:c});window.scrollTo({top:g,left:0,behavior:"auto"}),re()}else t.scrollIntoView({behavior:"auto",block:"center"}),re()}function po(t){let a=t.align==="start"?"start":"center",n=(t.fragment?qe(t.fragment):null)||(t.elementId?qe(t.elementId):null)||(t.elementPath?go(t.elementPath):null);if(!n){if(B=null,$=null,typeof t.chapterProgress=="number")if(s==="VERTICAL_SCROLL"){let{vh:o}=W(),c=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),re()}else b>1&&Se(Math.round(t.chapterProgress*(b-1)));return}let r=a==="start"&&B&&B===n&&typeof $=="number"&&Number.isFinite($)?$:void 0;B=null,$=null,pe(n,a,r)}function Ge(t){try{let a=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!a||typeof a!="object"||ln(l,a.sessionId))return;switch(a.type){case"applyStyle":{q=!!a.payload?.scrollToEnd,ee=!1;let n=a.payload?.targetPage==null&&!q,{vw:r,vh:o}=W(),c=G(),u=s==="VERTICAL_SCROLL",d=u&&window.scrollY||0,g=u?Math.max(0,document.documentElement.scrollHeight-o):0,f=n?Ve(c,r,o):null,m=f&&u&&d>0?f.getBoundingClientRect().top:void 0;Rt(a.payload||{});let y=s==="VERTICAL_SCROLL";if(n&&f&&f.isConnected&&y&&u&&d>0){let{vh:L}=W(),M=Math.max(0,document.documentElement.scrollHeight-L),R=m!==void 0?f.getBoundingClientRect().top-m:void 0,k=ut({oldScrollY:d,oldMaxScroll:g,newMaxScroll:M,anchorDeltaPx:R});window.scrollTo({top:k,left:0,behavior:"auto"}),B=f,$=m??null}else n&&f&&f.isConnected?(B=f,$=null):(B=null,$=null);ce(a.payload?.targetPage,!1,q,n?f:null);break}case"measure":ce(a.payload?.targetPage);break;case"goToPage":q=!1,Se(Number(a.payload?.index??0));break;case"goToEnd":{q=!0,ee=!1;let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,b-1),re();break}case"goToAnchor":po(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),J("selection",{active:!1,text:""});break}case"chapterEnter":{let n=G(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=s==="PROTO_B_CONTROLLED_LAYOUT"?"bfChapterEnterOpacity":Rn(s,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{J("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ge),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ge):window.BookFlowBridge.onmessage=Ge);let Nt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',se=null;document.addEventListener("click",t=>{let a=t.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let M=n.getAttribute("data-bf-ann");if(M){J("annotationTapped",{id:M});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",c=In(o,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,d=(r.textContent||"").trim(),g=qe(c),f=!!r.closest(Nt),m=!!(g&&!g.closest(Nt));if(Fn(u,d,c,f,m)){t.preventDefault(),t.stopPropagation(),g?pe(g):se&&se.isConnected&&pe(se);return}if(On(u,d,c)&&g&&!f){t.preventDefault(),t.stopPropagation(),se=r;let M=g.closest("aside, li, p, div")||g,R=Te(M,!1).slice(0,1600)||(M.textContent||"").trim().slice(0,1600),{vw:k,vh:O}=W(),N=ct(r.getBoundingClientRect(),k,O);J("footnoteTapped",{href:o,label:d||"Footnote",inlineHtml:R,bounds:N});return}g?(t.preventDefault(),t.stopPropagation(),pe(g)):f&&se&&se.isConnected&&(t.preventDefault(),t.stopPropagation(),pe(se))}),window.addEventListener("touchstart",()=>{ee=!0,q=!1,B=null,$=null},{passive:!0});let ve=null;window.addEventListener("scroll",()=>{ve!==null&&window.clearTimeout(ve),ve=window.setTimeout(()=>{ve=null;let{vw:t,vh:a}=W();if(s==="PROTO_A_NATIVE_SCROLL"||s==="PROTO_A_JS_SCROLL"){let n=te(Math.round((window.scrollX||0)/t),b),r=n*t;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==x&&(x=n,re())}else if(s==="VERTICAL_SCROLL"){let n=te(Math.round((window.scrollY||0)/a),b);n!==x&&(x=n),re()}},120)},{passive:!0});let Le=null;window.addEventListener("resize",()=>{Le!==null&&window.clearTimeout(Le),Le=window.setTimeout(()=>{Le=null,he=null;let{vw:t,vh:a}=W(),n=G(),r=s==="VERTICAL_SCROLL",o=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-a):0,u=r&&o>0?Ve(n,t,a):null,d=u?u.getBoundingClientRect().top:void 0;if(_&&Rt(_),r&&o>0){let{vh:g}=W(),f=Math.max(0,document.documentElement.scrollHeight-g),m=u&&u.isConnected&&d!==void 0?u.getBoundingClientRect().top-d:void 0,y=ut({oldScrollY:o,oldMaxScroll:c,newMaxScroll:f,anchorDeltaPx:m});window.scrollTo({top:y,left:0,behavior:"auto"})}ce(r?void 0:x,!0)},80)},{passive:!0});let Ue=null;document.addEventListener("selectionchange",()=>{Ue!==null&&window.clearTimeout(Ue),Ue=window.setTimeout(()=>{let t=window.getSelection(),a=t?t.toString().trim():"";if(!a||!t||t.rangeCount===0){J("selection",{active:!1,text:""});return}let n=t.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:c}=W(),u=ct(r,o,c),d=G(),g=Zn(d,n.commonAncestorContainer),f=null;if(g){let m=Me.get(g),y=m?m.origText:Te(g,!0),L=Te(g,!1),M=m?m.elementPath:Pe(g);(y||L)&&(f={elementPath:M,originalText:y.slice(0,16e3),currentText:L.slice(0,16e3)})}J("selection",{active:!0,text:a.slice(0,1200),rect:u,paragraph:f})},90)});async function Bt(){G();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),vt(),J("ready",{schema:i})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Bt()},{once:!0}):Bt()})();})();
