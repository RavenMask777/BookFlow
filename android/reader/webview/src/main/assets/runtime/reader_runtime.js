(()=>{function Ht(t){let i=Number.isFinite(t.viewportWidthPx)?t.viewportWidthPx:360,s=Math.max(120,Math.round(i*1e3)/1e3),l=Math.max(0,Math.floor(t.marginLeftPx)),d=Math.max(0,Math.floor(t.marginRightPx));if(t.twoColumnOnWide&&s>=700){let b=Math.max(16,l+d),h=Math.max(120,Math.round((s-l-d-b)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:h,columnGapPx:b,contentMaxWidthPx:h}}let x=Math.max(120,Math.round((s-l-d)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:l+d,contentMaxWidthPx:x}}function Dt(t,i){let s=Math.max(1,i),d=(Math.max(s,t)-2)/s;return Math.max(1,Math.ceil(d))}function Wt(t,i){let s=Math.max(1,Math.floor(Number.isFinite(t)?t:1)),l=Math.max(1,Number.isFinite(i)?i:360);return Math.max(0,Math.round((s*l-1)*1e3)/1e3)}function ke(t,i){return!!(t&&!i)}function re(t,i){if(!Number.isFinite(t))return 0;let s=Math.max(0,i-1);return Math.min(s,Math.max(0,Math.round(t)))}function zt(t,i){return!t||!i?!0:t!==i}function ot(t,i,s){let l=Math.max(1,i),d=Math.max(1,s),x=C=>Number.isFinite(C)?Math.min(1,Math.max(0,C)):0,b=x(t.left/l),h=Math.max(b,x(t.right/l)),y=x(t.top/d),w=Math.max(y,x(t.bottom/d));return{left:b,top:y,right:h,bottom:w}}function rt(t){let i=Math.max(0,Number.isFinite(t.newMaxScroll)?t.newMaxScroll:0);if(i===0)return 0;let s=Math.max(0,Number.isFinite(t.oldScrollY)?t.oldScrollY:0);if(s===0)return 0;if(typeof t.anchorDeltaPx=="number"&&Number.isFinite(t.anchorDeltaPx)){let x=s+t.anchorDeltaPx;return Math.min(i,Math.max(0,Math.round(x)))}let l=Math.max(1,Number.isFinite(t.oldMaxScroll)?t.oldMaxScroll:1),d=Math.min(1,Math.max(0,s/l));return Math.min(i,Math.max(0,Math.round(d*i)))}function Vt(t){let i=Math.max(0,Number.isFinite(t.maxScrollY)?t.maxScrollY:0);if(i===0)return 0;let s=Number.isFinite(t.currentScrollY)?t.currentScrollY:0,l=Number.isFinite(t.elementTopPx)?t.elementTopPx:0,d=Number.isFinite(t.desiredTopPx)?t.desiredTopPx:0;return Math.min(i,Math.max(0,Math.round(s+(l-d))))}function yo(t,i,s){if(i<4||s<4||t.length<i*s*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,d=0,x=0,b=0,h=0,y=Math.max(1,Math.floor(i/64)),w=Math.max(1,Math.floor(s/64)),C=Math.max(2,Math.floor(i*.04)),T=Math.max(2,Math.floor(s*.04));for(let z=0;z<s;z+=w)for(let q=0;q<i;q+=y){let G=(z*i+q)*4,ae=t[G],j=t[G+1],H=t[G+2];if(t[G+3]<20)continue;let U=Math.max(ae,j,H),Q=Math.min(ae,j,H),P=U===0?0:(U-Q)/U,O=.2126*ae+.7152*j+.0722*H;h++,P>.22&&O>45&&O<225&&b++,(q<C||q>=i-C||z<T||z>=s-T)&&(l++,O>=218&&(P<=.16||U-Q<=16)?d++:O<=36&&(P<=.25||U-Q<=18)&&x++)}if(l===0||h===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let S=d/l,R=x/l,v=b/h,N=S>=.78&&v<.35,V=R>=.78&&v<.35;return{isTextLikeLightBg:N,isTextLikeDarkBg:V,borderWhiteRatio:S,borderDarkRatio:R}}function Eo(t,i){let s=new Uint8ClampedArray(t.length);for(let l=0;l<t.length;l+=4){let d=t[l],x=t[l+1],b=t[l+2],h=t[l+3];if(h===0){s[l]=0,s[l+1]=0,s[l+2]=0,s[l+3]=0;continue}let y=Math.max(d,x,b),w=Math.min(d,x,b),C=y-w,T=.2126*d+.7152*x+.0722*b;if(i.sourceBgMode==="light"){let S=Math.max(255-d,255-x,255-b),R=h;if(i.transparentBg){if(S<=22&&C<=22)R=0;else if(S<85&&C<40){let v=(S-22)/63;R=Math.round(h*Math.min(1,Math.max(0,v)))}}if(i.targetDarkBg&&R>0)if(C<32){let v=Math.min(1,Math.max(0,(235-T)/215)),N=Math.round(135+v*106);d=N,x=N+2,b=Math.min(255,N+6)}else T<90&&(d=Math.min(255,Math.round(d*1.28+18)),x=Math.min(255,Math.round(x*1.28)),b=Math.min(255,Math.round(b*1.28)));s[l]=d,s[l+1]=x,s[l+2]=b,s[l+3]=R}else{let S=Math.max(d,x,b),R=h;if(i.transparentBg){if(S<=24&&C<=22)R=0;else if(S<80&&C<38){let v=(S-24)/56;R=Math.round(h*Math.min(1,Math.max(0,v)))}}if(!i.targetDarkBg&&R>0&&C<32){let v=Math.min(1,Math.max(0,(T-20)/215)),N=Math.round(110-v*88);d=N,x=N,b=N}s[l]=d,s[l+1]=x,s[l+2]=b,s[l+3]=R}}return s}var Mo=24,qt=12*1024*1024,X=new Map,fe=0;function wo(t,i){let s=X.get(t);if(s!==void 0&&(fe=Math.max(0,fe-s.length),X.delete(t)),!(i.length>qt)){for(;X.size>=Mo||fe+i.length>qt&&X.size>0;){let l=X.keys().next().value;if(l===void 0)break;let d=X.get(l)||"";X.delete(l),fe=Math.max(0,fe-d.length)}X.set(t,i),fe+=i.length}}function Co(t){let i=2166136261;for(let s=0;s<t.length;s++)i^=t.charCodeAt(s),i=Math.imul(i,16777619);return(i>>>0).toString(36)}function Po(t,i){return`${i.isDarkTheme?"D":"L"}_${i.transparentImageBackground?"T":"0"}_${i.invertImageInDarkMode?"I":"0"}_${Co(t)}_${t.length}`}function Gt(t){return t?/^data:image\/svg\+xml/i.test(t)||/\.svg(?:[?#].*)?$/i.test(t):!0}async function To(t,i){if(!t||!i.transparentImageBackground&&!(i.isDarkTheme&&i.invertImageInDarkMode))return{src:t,mode:"original"};if(Gt(t))return{src:t,mode:"original"};let s=Po(t,i),l=X.get(s);if(l!==void 0)return X.delete(s),X.set(s,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:t,mode:"original"};try{let d=await new Promise((T,S)=>{let R=new Image;/^https?:/i.test(t)&&(R.crossOrigin="anonymous"),R.onload=()=>T(R),R.onerror=()=>S(new Error("Image load error")),R.src=t}),x=d.naturalWidth,b=d.naturalHeight;if(x<8||b<8||x>2400||b>2400||x*b>4e6)return{src:t,mode:"original"};let h=document.createElement("canvas");h.width=x,h.height=b;let y=h.getContext("2d",{willReadFrequently:!0});if(!y)return{src:t,mode:"original"};y.drawImage(d,0,0);let w=y.getImageData(0,0,x,b),C=yo(w.data,x,b);if(i.transparentImageBackground&&(C.isTextLikeLightBg||C.isTextLikeDarkBg)){let T=Eo(w.data,{targetDarkBg:i.isDarkTheme,transparentBg:!0,sourceBgMode:C.isTextLikeLightBg?"light":"dark"});w.data.set(T),y.putImageData(w,0,0);let S=h.toDataURL("image/png");return wo(s,S),{src:S,mode:"transparent-text"}}return i.isDarkTheme&&i.invertImageInDarkMode?{src:t,mode:"css-invert"}:{src:t,mode:"original"}}catch{return{src:t,mode:"original"}}}var Le=0;function Ut(t,i,s){Le+=1;let l=Le,d=Array.from(t.querySelectorAll("img"));if(d.length===0)return;let x=i.transparentImageBackground||i.isDarkTheme&&i.invertImageInDarkMode,b=0;for(let h of d){if(h.getAttribute("data-bf-cover")==="true"||h.closest(".bf-cover-page")){h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed");continue}let y=h.getAttribute("data-bf-orig-src")||h.getAttribute("src")||"";if(!y)continue;if(h.hasAttribute("data-bf-orig-src")||h.setAttribute("data-bf-orig-src",y),!x||Gt(y)){h.getAttribute("src")!==y&&h.setAttribute("src",y),h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed");continue}let w=h.dataset.bfResolvedUrl||h.currentSrc||h.src||y;w&&!w.startsWith("data:image/png")&&(h.dataset.bfResolvedUrl=w);let C=h.dataset.bfResolvedUrl||y;b+=1,To(C,i).then(T=>{l!==Le||!t.contains(h)||(T.mode==="transparent-text"?(h.removeAttribute("data-bf-invert"),h.setAttribute("data-bf-processed","transparent"),h.setAttribute("src",T.src)):T.mode==="css-invert"?(h.removeAttribute("data-bf-processed"),h.getAttribute("src")!==y&&h.setAttribute("src",y),h.setAttribute("data-bf-invert","true")):(h.removeAttribute("data-bf-invert"),h.removeAttribute("data-bf-processed"),h.getAttribute("src")!==y&&h.setAttribute("src",y)))}).finally(()=>{b-=1,b===0&&l===Le&&s&&s()})}}function So(t){return t.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var vo=/[\p{L}\p{N}_]/u;function Ae(t){return!!t&&vo.test(t)}function Yt(t){return!Array.isArray(t)||t.length===0?[]:t.map((s,l)=>({rule:s,index:l})).filter(({rule:s})=>!!(s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0)).sort((s,l)=>{let d=l.rule.originalTerm.length-s.rule.originalTerm.length;return d!==0?d:s.index-l.index}).map(({rule:s})=>({rule:s,wholeWord:s.wholeWord!==!1,startsWord:Ae(s.originalTerm[0]),endsWord:Ae(s.originalTerm[s.originalTerm.length-1]),regex:new RegExp(So(s.originalTerm),s.caseSensitive?"g":"gi")}))}function Kt(t,i){if(!t||i.length===0)return[{text:t,ruleId:null,originalText:null}];let s=new Array(i.length);for(let x=0;x<i.length;x++)s[x]={start:-1,end:-1,matchedText:""};let l=[],d=0;for(;d<t.length;){let x=-1,b=-1,h=null,y="";for(let w=0;w<i.length;w++){let C=s[w];if(C.start===-2)continue;let T=i[w];if(C.start<d){T.regex.lastIndex=d;let S=T.regex.exec(t),R=!1;for(;S;){let v=S.index,N=v+S[0].length;if(T.wholeWord){let V=!T.startsWord||v===0||!Ae(t[v-1]),z=!T.endsWord||N>=t.length||!Ae(t[N]);if(!V||!z){T.regex.lastIndex=v+1,S=T.regex.exec(t);continue}}C.start=v,C.end=N,C.matchedText=S[0],R=!0;break}if(!R){C.start=-2;continue}}(x===-1||C.start<x||C.start===x&&C.end-C.start>b-x)&&(x=C.start,b=C.end,h=T.rule,y=C.matchedText)}if(h===null||x===-1){if(d===0)return[{text:t,ruleId:null,originalText:null}];l.push({text:t.slice(d),ruleId:null,originalText:null});break}x>d&&l.push({text:t.slice(d,x),ruleId:null,originalText:null}),l.push({text:h.replacementTerm??"",ruleId:h.id,originalText:y}),d=Math.max(b,x+1)}return l.length>0?l:[{text:t,ruleId:null,originalText:null}]}function st(t,i,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(t)?t:18)),x=Math.max(.7,Math.min(2,Number.isFinite(i)?i:1)),b=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),h=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(b-h)>.03?b/h:1;return Math.round(d*x*y*10)/10}function Xt(t,i){return t?`#bf-reader-content { text-shadow: ${i?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function Jt(t){return t?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var ko=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function jt(t){if(!t)return null;let i=t.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let s of ko)if(s.pattern.test(i))return s.weights;return null}function Zt(t,i){let s=Math.max(300,Math.min(800,Number.isFinite(t)?t:400));if(!i||i.length===0)return s;let l=i[0],d=Math.abs(s-l);for(let x=1;x<i.length;x++){let b=i[x],h=Math.abs(s-b);(h<d||h===d&&b<l)&&(l=b,d=h)}return l}function Qt(t){if(!t)return!1;let i=/text-shadow\s*:\s*([^;!}]+)/gi,s=i.exec(t);for(;s;){let l=s[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;s=i.exec(t)}return!1}function it(t){switch((t||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Lo=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function en(t,i,s){if(s)return!1;let l=it(t),d=it(i);return l==="epub-default"?!0:d==="epub-default"?l==="left":l===d}function tn(t){return t?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function at(t){return t?String(t).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function Ao(t){let i=String(t||"").replace(/\s+/g," ").trim();if(!i||/[{};<>]/.test(i)||i.startsWith("@"))return null;let s=i.toLowerCase();if(s==="html"||s===":root")return null;if(s==="body"||s==="html body")return"html body #bf-reader-content";if(i.includes("#bf-reader-content"))return i;let l=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,b,h,y]=l;return y?`${b} ${h} #bf-reader-content ${y.trim()}`:`${b} ${h} #bf-reader-content`}let d=i.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(d){let[,b,h]=d;return h?`html ${b} #bf-reader-content ${h.trim()}`:`html ${b} #bf-reader-content`}let x=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(x){let[,b,h]=x;return h?`${b} body #bf-reader-content ${h.trim()}`:`${b} body #bf-reader-content`}return`html body #bf-reader-content ${i}`}function nn(t,i,s){if(!Array.isArray(t)||t.length===0)return"";let l=at(s),d=[],x=new Set;for(let w of t){if(!w||!Array.isArray(w.selectors)||w.selectors.length===0)continue;let C="";if(w.mode==="keep"){if(i||w.isBodyRole)continue;C=at(w.originalFontFamilyCss)}else w.mode==="body"?C=i?l:"var(--bf-font-family)":w.mode==="replace"&&(C=at(w.fontFamilyCss));if(!C)continue;let T=new Set,S=[];for(let R of w.selectors){let v=Ao(R);v&&!T.has(v)&&(T.add(v),S.push(v),w.isBodyRole||x.add(v.toLowerCase()))}S.length!==0&&d.push({rule:w,scoped:S,targetValue:C})}let b=[],h=[];for(let w of d){let C=w.rule.isBodyRole?w.scoped.filter(S=>!x.has(S.toLowerCase())):w.scoped;if(C.length===0)continue;let T=`${C.join(`,
      `)} {
        font-family: ${w.targetValue} !important;
      }`;w.rule.isBodyRole?b.push(T):h.push(T)}let y=[...b,...h];return y.length===0?"":`
      ${y.join(`
      `)}`}function on(t){let i=t?"auto":"none",s=Lo;return`
      html body #bf-reader-content p${s},
      html body #bf-reader-content li${s},
      html body #bf-reader-content dd${s},
      html body #bf-reader-content blockquote${s},
      html body #bf-reader-content [data-bf-align-body="1"]${s} {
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
      }`}function xe(t){if(t.length===0)return 0;let i=[...t].sort((d,x)=>d.value-x.value),s=i.reduce((d,x)=>d+Math.max(1,x.weight),0),l=0;for(let d of i)if(l+=Math.max(1,d.weight),l>=s/2)return d.value;return i[i.length-1].value}function rn(t,i=1,s=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),d=t.reduce((P,O)=>P+Math.max(0,O.chars),0);if(t.length===0||d<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:s,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let x=t.filter(P=>Number.isFinite(P.fontSizePx)&&P.fontSizePx>0).map(P=>({value:P.fontSizePx/l,weight:Math.max(1,P.chars)})),b=x.length>0?xe(x):18,h=Math.max(10,Math.min(36,Math.round(b))),y=t.filter(P=>Number.isFinite(P.fontWeight)&&P.fontWeight>0).map(P=>({value:P.fontWeight,weight:Math.max(1,P.chars)})),w=y.length>0?xe(y):400,C=Math.max(300,Math.min(800,Math.round(w/100)*100)),T=0,S=0,R=0,v={},N=[],V=[],z=[];for(let P of t){let O=Math.max(1,P.chars);P.isItalic&&(T+=O),P.isUnderline&&(S+=O),P.hyphenAuto&&(R+=O);let le=it(P.textAlign);v[le]=(v[le]??0)+O;let ce=Math.max(8,P.fontSizePx);P.lineHeightPx!==null&&Number.isFinite(P.lineHeightPx)&&P.lineHeightPx>0?N.push({value:P.lineHeightPx/ce,weight:O}):N.push({value:1.5,weight:O}),Number.isFinite(P.marginBottomPx)&&P.marginBottomPx>=0&&V.push({value:P.marginBottomPx/ce,weight:O}),Number.isFinite(P.letterSpacingPx)&&z.push({value:P.letterSpacingPx/ce,weight:O})}let q=N.length>0?xe(N):1.7,G=Math.max(1.1,Math.min(2.6,Math.round(q*20)/20)),ae=V.length>0?xe(V):1.15,j=Math.max(0,Math.min(2.2,Math.round(ae*20)/20)),H=z.length>0?xe(z):0,Z=Math.max(-.04,Math.min(.24,Math.round(H*100)/100)),U="epub-default",Q=0;for(let[P,O]of Object.entries(v))O>Q&&(U=P,Q=O);return{hasProse:!0,fontSizePx:h,fontWeight:C,fontItalic:T>d*.6,fontUnderline:S>d*.6,textShadow:s,lineHeight:G,paragraphSpacingEm:j,letterSpacingEm:Z,textAlign:U,hyphenation:R>d*.5}}var lt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ne=`:root #bf-page-frame #bf-reader-content div${lt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Ro=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,No=new Set(["p","li","dd","dt","td","blockquote","div"]);function an(t,i,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(i)?i:18)),x=st(d,1,s,l),b=Number.isFinite(t)?t:x;return Math.round((b-x)*10)/10}function Fe(t,i,s=1,l=1,d=8,x=96){let b=Math.max(4,Math.min(120,Number.isFinite(t)?t:18)),h=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),w=Math.abs(h-y)>.03?h/y:1,C=Number.isFinite(i)?i:0,T=Math.max(d,Math.min(x,b*w+C));return Math.round(T*10)/10}function sn(t,i){let s=(t.tagName||"").toLowerCase();if(!No.has(s)||s==="div"&&!t.isLeafBlock||t.hasExplicitInlineFontSize||t.semanticHints&&Ro.test(t.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(i)?i:18));return!(t.origCssPx>=l+1.25||t.origCssPx<=l-1.25&&t.textLength<240)}function ln(t){return t?`
      :root #bf-page-frame #bf-reader-content p,
      ${Ne},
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
      }`:""}function cn(t,i,s){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Ne} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${t}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${i}
        ${s?"text-decoration: underline !important;":""}
      }`}function un(t,i){return t==="VERTICAL_SCROLL"?i?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":i?"bfChapterEnterNext":"bfChapterEnterPrev"}function Re(t){return(t||"").replace(/\s+/g," ").trim()}function dn(t){return(t||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function mn(t,i,s,l,d){let x=Re(s);if(!x||!Array.isArray(t)||t.length===0)return null;let b=null,h=null;for(let y of t)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Re(y.originalText)===x){if(y.elementPath&&y.elementPath!=="root"&&i&&y.elementPath===i)return y;!b&&typeof d=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===d?b=y:!h&&typeof y.occurrenceIndex!="number"&&(h=y)}return b||h}var Fo=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,fn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,hn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Io=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function gn(t,i,s,l,d){if((t||"").toLowerCase().includes("backlink"))return!0;let b=(i||"").trim();return b.length>0&&fn.test(b)||s&&hn.test(s)?!0:!!(l&&d)}function pn(t,i,s){let l=(t||"").toLowerCase();if(l.includes("backlink"))return!1;let d=(i||"").trim();return d.length>0&&fn.test(d)||s&&hn.test(s)?!1:l.includes("noteref")||l.includes("footnote")||d.length>0&&d.length<=6&&Fo.test(d)?!0:Io.test(s||"")}function bn(t,i=""){let s=(t||"").trim();if(!s)return null;let l=s.indexOf("#");if(l<0)return null;let d=s.slice(l+1).trim();if(!d)return null;let x=s.slice(0,l).trim();if(!x)return d;if(/^[a-z][a-z0-9+.-]*:/i.test(x))return null;let b=w=>{try{return decodeURIComponent(w)}catch{return w}},h=b(x).replace(/\\/g,"/").replace(/^\.\//,""),y=b(i).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+h.toLowerCase())||y.toLowerCase()===h.toLowerCase())return d;if(!h.includes("/")){let w=y.split("/").pop()||"";if(w&&w.toLowerCase()===h.toLowerCase())return d}return null}var Bo=new Set(["small","sup","sub","font"]);function xn(t,i,s,l){let d=(t||"").toLowerCase();return!Bo.has(d)||l?!1:d==="sup"||d==="sub"?s>=60||i>=2&&s>=25:i>=3&&s>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let i=1,s=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",d=0,x=0,b=0,h=1,y=null,w=null,C=null,T=null,S=null,R=null,v=null,N=null,V="",z=24,q=24,G=24,ae=24,j=null,H=!1,Z=!1,U="",Q=null,P=null,O="",le="[]",ce="[]",ct="[]",ut="false:false",Ie="false:false:false",dt=!1,Be=!0,ie=18,mt=null,ft=null,ye=new WeakMap,Oe=[],Ee=new WeakMap,Me=[];function D(){let e=window.visualViewport,a=!!(e&&Math.abs((e.scale||1)-1)<.01&&e.width>1&&e.height>1),n=(a?e.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?e.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function Y(e,a){try{let n=JSON.stringify({schema:i,sessionId:s,type:e,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function _e(){if(Me.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&Me.push({el:n,text:n.textContent||""})})}function ht(){try{let e=document.body||document.documentElement;if(!e)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",e.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");e.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let yn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",En=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Mn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function wn(e,a){let n=[],r=e,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let c=r.getAttribute("role");c&&n.push(c);let u=r.getAttribute("epub:type");u&&n.push(u),r=r.parentElement,o+=1}return n.join(" ")}function Cn(){for(let e of Oe)e.el.isConnected&&(e.origInlineFontSize?e.el.style.setProperty("font-size",e.origInlineFontSize,e.origInlinePriority||""):e.el.style.removeProperty("font-size"),e.el.removeAttribute("data-bf-fs-shifted"))}function Pn(e,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),c=[],u=new WeakMap,g=e.querySelectorAll(yn),m=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let p=0;p<g.length;p++){let f=g[p];if(f.hasAttribute("data-bf-glossary")||f.hasAttribute("data-bf-ann")||f.hasAttribute("data-bf-bionic")||f.hasAttribute("data-bf-firstword")||f.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let E=f.tagName.toLowerCase(),k=window.getComputedStyle(f),M=Number.parseFloat(k.fontSize||"");if(!Number.isFinite(M)||M<1)continue;let L=Math.round(M/o*100)/100,A=f.style.getPropertyValue("font-size"),I=f.style.getPropertyPriority("font-size"),F=!!A;if(En.has(E)){let B=!f.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!f.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(E==="p"||E==="li"||E==="dd"||E==="blockquote"||E==="div"&&B)&&en(k.textAlign,m,!1)?f.setAttribute("data-bf-align-body","1"):f.removeAttribute("data-bf-align-body");let _=(f.textContent||"").replace(/\s+/g," ").trim().length,$=wn(f,e),W=sn({tagName:E,origCssPx:L,textLength:_,hasExplicitInlineFontSize:F,semanticHints:$,isLeafBlock:B},n),J=!W&&L<n?8:9;u.set(f,L),c.push({el:f,tagName:E,origCssPx:L,origInlineFontSize:A,origInlinePriority:I,isUnifiedProse:W,minPx:J})}else{let B=n,_=f.parentElement;for(;_&&_!==e;){let Se=u.get(_);if(Se!==void 0){B=Se;break}_=_.parentElement}let $=`${typeof f.className=="string"?f.className:""} ${f.id||""} ${f.getAttribute("role")||""} ${f.getAttribute("epub:type")||""}`,W=Mn.test($),J=E==="small"||E==="sub"||E==="sup";if(!J&&!F&&!W&&Math.abs(L-B)<.75)continue;let ne=L<n||J?8:9;u.set(f,L),c.push({el:f,tagName:E,origCssPx:L,origInlineFontSize:A,origInlinePriority:I,isUnifiedProse:!1,minPx:ne})}}Oe=c,mt=r}function Tn(e,a,n,r){let o=an(e,ie,a,n),c=r&&Math.abs(o)<.05;for(let u of Oe){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-ie)>=.4){let p=Fe(ie,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${p}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&Be&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-ie)>=.5){let p=Fe(u.origCssPx,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${p}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let g=u.isUnifiedProse?ie:u.origCssPx,m=Fe(g,o,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${m}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function gt(e=!0,a=!0){let n=K();_e();let r=ht(),o=Me.some(p=>Qt(p.text));if(!o){let p=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),f=Math.min(40,p.length);for(let E=0;E<f;E++){let k=window.getComputedStyle(p[E]).textShadow;if(k&&k!=="none"){o=!0;break}}}let c=[],u=n.querySelectorAll("p, li, blockquote, dd");for(let p=0;p<u.length&&c.length<24;p++){let f=u[p];(f.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(f)}if(c.length<24){let p=n.querySelectorAll(`div${lt}`);for(let f=0;f<p.length&&c.length<24;f++){let E=p[f];if(E.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(E.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(E)}}let g=c.map(p=>{let f=window.getComputedStyle(p),E=(p.textContent||"").replace(/\s+/g," ").trim().length,k=Number.parseFloat(f.fontSize||"18")||18,M=Number.parseInt(f.fontWeight||"400",10)||400,L=f.fontStyle==="italic"||f.fontStyle==="oblique",I=(f.textDecorationLine||f.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(f.lineHeight||""),B=Number.isFinite(F)&&F>0?F:null,_=Number.parseFloat(f.marginBottom||"0")||0,$=Number.parseFloat(f.letterSpacing||"0"),W=Number.isFinite($)?$:0,J=(f.hyphens||f.webkitHyphens||"").toLowerCase();return{chars:E,fontSizePx:k,fontWeight:M,isItalic:L,isUnderline:I,lineHeightPx:B,marginBottomPx:_,letterSpacingPx:W,textAlign:f.textAlign||"start",hyphenAuto:J==="auto"}}),m=rn(g,r,o);Be=m.hasProse,ie=m.fontSizePx,Pn(n,r,ie,a),e&&Y("epubCss",{hasProse:m.hasProse,fontSizePx:m.fontSizePx,fontWeight:m.fontWeight,fontItalic:m.fontItalic,fontUnderline:m.fontUnderline,textShadow:m.textShadow,lineHeight:m.lineHeight,paragraphSpacingEm:m.paragraphSpacingEm,letterSpacingEm:m.letterSpacingEm,textAlign:m.textAlign,hyphenation:m.hyphenation,zoomScale:r})}function K(){if(T&&document.body.contains(T))return C=document.getElementById("bf-page-frame"),T;let e=document.getElementById("bf-reader-content");if(e)return T=e,e.classList.add("bookflow-reader-prose"),C=document.getElementById("bf-page-frame"),e;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),C=a,T=n,Sn(n),_e(),n}function Sn(e){let a=e.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let c=a[o];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let g=c.children[0],m=g.tagName.toLowerCase();if(m!=="small"&&m!=="sup"&&m!=="sub"&&m!=="font")continue;let p=(g.textContent||"").replace(/\s+/g," ").trim().length;p<Math.floor(u*.92)||n.push({el:g,tag:m,len:p})}let r=0;for(;r<n.length;){let o=n[r].tag,c=r+1,u=n[r].len;for(;c<n.length&&n[c].tag===o;)n[c].len>u&&(u=n[c].len),c++;if(xn(o,c-r,u,!1))for(let g=r;g<c;g++){let m=n[g].el,p=m.parentNode;if(p){for(;m.firstChild;)p.insertBefore(m.firstChild,m);p.removeChild(m)}}r=c}}function vn(){if(S&&S.parentNode===document.body)return S;let e=document.getElementById("bf-end-spacer");if(e)return S=e,e;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),S=a,a}function kn(){if(y&&y.parentNode)return y;let e=document.createElement("style");return e.id="bf-runtime-style",(document.head||document.documentElement).appendChild(e),y=e,e}function Ln(){if(w&&w.parentNode)return w;let e=document.createElement("style");return e.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(e),w=e,e}function ee(e,a){let n=e.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){o.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),e.normalize())}function pt(e,a){let n=[],r=document.createTreeWalker(e,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let c=o.parentElement;c&&o.nodeValue&&o.nodeValue.trim().length>0&&!c.closest(a)&&n.push(o),o=r.nextNode()}return n}function An(e,a){if(ee(e,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let c=JSON.parse(a);Array.isArray(c)&&(n=c)}catch{return}let r=Yt(n);if(r.length===0)return;let o=pt(e,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of o){let u=c.nodeValue||"",g=Kt(u,r);if(g.length===1&&g[0].ruleId===null)continue;let m=c.parentNode;if(!m)continue;let p=document.createDocumentFragment();for(let f of g)if(f.ruleId===null)f.text&&p.appendChild(document.createTextNode(f.text));else{let E=document.createElement("span");E.setAttribute("data-bf-glossary",f.ruleId),E.setAttribute("data-bf-orig",f.originalText??""),E.className="bf-glossary-term",E.textContent=f.text,p.appendChild(E)}m.replaceChild(p,c)}}let Rn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",$e="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function we(e,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,c=o.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let u="";for(let g=0;g<o.childNodes.length;g++)u+=n(o.childNodes[g]);return u};return n(e).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Nn(e){let a=[],n=e.querySelectorAll(Rn);for(let r=0;r<n.length;r++){let o=n[r];o===e||o.closest("script, style, svg")||o.querySelector($e)||a.push(o)}return a}function Fn(e,a){let n=a;for(;n&&n!==e&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector($e)||o==="div"&&!r.querySelector($e))return r}n=n.parentNode}return null}function In(e){e.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=ye.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function Bn(e,a){if(In(e),!a||a==="[]")return;let n=[];try{let g=JSON.parse(a);Array.isArray(g)&&(n=g)}catch{return}let r=n.filter(g=>!!(g&&g.enabled!==!1&&g.originalText));if(r.length===0)return;let o=Nn(e),c=new Set,u=new Map;for(let g of o){let m=ye.get(g);if(!m){if(m={origHtml:g.innerHTML,origText:we(g,!0),elementPath:Ce(g)},!m.origText)continue;ye.set(g,m)}let p=Re(m.origText),f=u.get(p)??0;u.set(p,f+1);let E=mn(r,m.elementPath,m.origText,c,f);if(!E)continue;c.add(E.id);let k=dn(E.editedText),M=document.createDocumentFragment();k.split(`
`).forEach((A,I)=>{I>0&&M.appendChild(document.createElement("br")),A.length>0&&M.appendChild(document.createTextNode(A))}),g.textContent="",g.appendChild(M),g.setAttribute("data-bf-para-edit",E.id),g.classList.add("bf-para-edited")}}function On(e,a){let n=e.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),c=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${c}, ${a})`}function _n(e,a){if(ee(e,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=pt(e,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let c=(o.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let g=r[u],m=g.nodeValue||"",p=m.indexOf(c);if(p===-1)continue;let f=g.parentNode;if(!f)break;let E=document.createDocumentFragment(),k=p>0?document.createTextNode(m.slice(0,p)):null;k&&E.appendChild(k);let M=document.createElement("span");M.setAttribute("data-bf-ann",o.id),M.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(M.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):o.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=o.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):o.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=o.colorHex||"#F59E0B"):(M.style.backgroundColor=On(o.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),o.note&&o.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=m.slice(p,p+c.length),E.appendChild(M);let L=p+c.length<m.length?document.createTextNode(m.slice(p+c.length)):null;L&&E.appendChild(L),f.replaceChild(E,g);let A=[];k&&k.nodeValue&&k.nodeValue.trim().length>0&&A.push(k),L&&L.nodeValue&&L.nodeValue.trim().length>0&&A.push(L),r.splice(u,1,...A);break}}}function $n(e,a,n){if(ee(e,"data-bf-bionic"),ee(e,"data-bf-firstword"),!a&&!n)return;e.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let c=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),u=[],g=c.nextNode();for(;g;){let p=g.parentElement;p&&g.nodeValue&&g.nodeValue.trim()&&!p.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(g),g=c.nextNode()}let m=!1;for(let p of u){let f=p.nodeValue||"",E=p.parentNode;if(!E)continue;let k=f.split(/(\s+)/),M=document.createDocumentFragment(),L=!1;for(let A of k){if(!A||/^\s+$/.test(A)){M.appendChild(document.createTextNode(A));continue}let I=A.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!m&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(A)){m=!0,L=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=A,M.appendChild(F);continue}if(a&&I){L=!0;let F=I[1],B=I[2],_=I[3],$=B.length<=3?1:Math.ceil(B.length*.48);F&&M.appendChild(document.createTextNode(F));let W=document.createElement("span");W.setAttribute("data-bf-bionic","1"),W.style.fontWeight="700",W.textContent=B.slice(0,$),M.appendChild(W),M.appendChild(document.createTextNode(B.slice($)+_));continue}M.appendChild(document.createTextNode(A))}L&&E.replaceChild(M,p)}})}function Hn(e){_e();for(let n of Me)n.el.textContent=e?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!e})}function Dn(e,a,n){e.querySelectorAll("[style]").forEach(o=>{let c=o;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(n)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(a){let g=(c.style.color||"").trim().toLowerCase();(g==="black"||g==="#000"||g==="#000000"||g.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function Wn(e,a){e.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let c=Ee.get(o);c&&(c.margin?o.style.setProperty("margin",c.margin):(c.marginTop&&o.style.setProperty("margin-top",c.marginTop),c.marginBottom&&o.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&o.style.setProperty("line-height",c.lineHeight),Ee.delete(o))}else{if(Ee.has(o)||Ee.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let c=o.style.getPropertyValue("margin-left"),u=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),c&&o.style.setProperty("margin-left",c),u&&o.style.setProperty("margin-right",u)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function bt(e){let a={...e};delete a.targetPage,delete a.scrollToEnd,j=a,x+=1;let n=l;e.mode&&(l=e.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":e.mode);let r=document.documentElement,o=K(),c=kn(),u=Ln(),g=e.customFontsCss||"";g!==U&&(u.textContent=g,U=g);let m=!!(e.usePublisherStyles??!0);Q!==m&&(Hn(m),Q=m,P=null),mt!==m&&(Cn(),c.textContent="",P=null,gt(!1,m));let{vw:p,vh:f}=D(),E=Math.max(4,Number(e.marginHorizontalPx??24)),k=Math.max(4,Number(e.marginVerticalPx??24)),M=Math.max(4,Number(e.marginLeftPx??E)),L=Math.max(4,Number(e.marginRightPx??E)),A=Math.max(4,Number(e.marginTopPx??k)),I=Math.max(4,Number(e.marginBottomPx??k));z=Math.round((A+I)/2),q=M,G=A,ae=I;let F=Math.max(10,Math.min(36,Number(e.fontSizePx??18))),B=Math.max(.7,Math.min(2,Number(e.fontScale??1))),_=Math.max(.75,Math.min(1.35,Number(e.systemFontScale??1))),$=P??(P=ht()),W=st(F,B,_,$),J=e.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",ne=!!e.isEpubDefault,Se=Math.max(300,Math.min(800,Number(e.fontWeight??400))),Xn=ne?null:jt(J),Et=Zt(Se,Xn),Ge=!!(e.fontItalic??!1),Mt=!!(e.fontUnderline??!1),Jn=!!(e.textShadow??!1),jn=!!(e.fontSmoothing??!0),Zn=Math.max(1,Math.min(3,Number(e.lineHeight??1.7))),Qn=Math.max(0,Math.min(3,Number(e.paragraphSpacingEm??1.15))),eo=Math.max(-.05,Math.min(.5,Number(e.letterSpacingEm??0))),wt=e.textAlign||"epub-default",Ct=wt!=="epub-default",ge=!!(e.preservePublisherTypography??(ne&&m)),to=e.backgroundColor||"#F7F3EA",no=e.textColor||"#231F1A",oo=e.linkColor||"#1D4ED8",de=!!(e.isDarkTheme??!1),Ue=!!(e.overridePublisherColors??!0),ro=!!(e.hyphenation??!1),Pt=typeof e.indentFirstLineEm=="number"&&Number.isFinite(e.indentFirstLineEm)?Math.max(0,Math.min(3,e.indentFirstLineEm)):e.indentFirstLine?1.5:0,ao=!!(e.trimBlankLines??!1),io=!!(e.twoColumnOnWide??!1),Ye=!!(e.invertImageInDarkMode??!1),Ke=!!(e.transparentImageBackground??!1),so=!!(e.hasBackgroundTexture??!1),Xe=Ht({viewportWidthPx:p,marginLeftPx:M,marginRightPx:L,twoColumnOnWide:io});r.style.setProperty("--bf-bg",to),r.style.setProperty("--bf-fg",no),r.style.setProperty("--bf-link",oo),r.style.setProperty("--bf-font-family",J),r.style.setProperty("--bf-font-size",`${W}px`),r.style.setProperty("--bf-font-weight",String(Et)),r.style.setProperty("--bf-line-height",String(Zn)),r.style.setProperty("--bf-para-gap",`${Qn}em`),r.style.setProperty("--bf-letter-spacing",`${eo}em`),r.style.setProperty("--bf-margin-h",`${E}px`),r.style.setProperty("--bf-margin-v",`${k}px`),r.style.setProperty("--bf-text-align",Ct?wt:"start");let Je=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL";o.style.transform="",C&&(C.style.height=""),V="";let lo=Ue?`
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
      }`:"",Tt=Je?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${p}px !important;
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
        padding: ${A}px ${L}px ${I}px ${M}px !important;
        column-width: ${Xe.columnWidthPx}px !important;
        column-gap: ${Xe.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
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
        padding: ${A}px ${L}px ${I}px ${M}px !important;
        overflow-x: hidden;
      }`,co=Math.max(160,Math.floor(f)-A-I-24),je=Je?`${Xe.contentMaxWidthPx}px`:"100%",St=so?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",pe=ne?"":"font-family: var(--bf-font-family) !important;",vt=tn(ne),ve="";if(e.fontRoleOverridesJson&&e.fontRoleOverridesJson!=="[]")try{let oe=JSON.parse(e.fontRoleOverridesJson);if(Array.isArray(oe)){let me=typeof oe[0]?.bodyFontFamilyCss=="string"?oe[0].bodyFontFamilyCss:"";ve=nn(oe,ne,me)}}catch{ve=""}let kt=Ct?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Lt=on(ro),uo=Ge?"font-style: italic !important;":"font-style: normal !important;",At=Ge?"font-style: italic !important;":"",Rt=Mt?"text-decoration: underline !important;":"text-decoration: none;",Nt=Xt(Jn,de),be=Jt(jn),mo=Pt>0?`#bf-reader-content p { text-indent: ${Number(Pt.toFixed(2))}em !important; }`:"",fo=ao?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",ho=Math.abs(_-$)>.03?`font-size: ${(_/$*100).toFixed(2)}%;`:"",go=ln(Be),po=cn(pe,At,Mt),bo=ge?`
      html {
        ${ho}
      }
      html, body {
        ${St}
        color: var(--bf-fg);
        ${be}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Tt}
      #bf-reader-content {
        ${be}
      }
      ${go}
      ${vt}
      ${kt}
      ${Lt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Nt}
      ${ve}
      `:`
      html, body {
        ${St}
        color: var(--bf-fg);
        ${pe}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${be}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Tt}
      #bf-reader-content {
        ${pe}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${be}
        ${Rt}
      }
      #bf-reader-content p,
      ${Ne},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${pe}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${be}
        ${uo}
        ${Rt}
      }
      ${po}
      ${vt}
      ${kt}
      ${Lt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${m?"":pe}
        ${At}
        text-wrap: balance;
      }
      ${m?"":`
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      `}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${Nt}
      ${ve}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${bo}
      ${mo}
      ${fo}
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
        max-width: ${je} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${co}px !important;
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
        ${m?"":"font-size: 0.88em;"}
        max-width: ${je} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${je} !important;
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
      ${lo}
    `;let Ft=`${de}:${Ue}`;Ft!==O&&(Dn(o,de,Ue),O=Ft),ft!==ge&&(Wn(o,ge),ft=ge),Tn(W,_,$,ge);let Ze=e.paragraphEditsJson||"[]",Qe=e.glossaryJson||"[]",et=e.annotationsJson||"[]",It=`${!!e.bionicReading}:${!!e.highlightFirstWord}`,Bt=Ze!==ce;Bt&&(ee(o,"data-bf-bionic"),ee(o,"data-bf-firstword"),ee(o,"data-bf-ann"),ee(o,"data-bf-glossary"),Bn(o,Ze),ce=Ze);let Ot=Bt||Qe!==le,_t=Ot||et!==ct,xo=_t||It!==ut;Ot&&(An(o,Qe),le=Qe),_t&&(_n(o,et),ct=et),xo&&($n(o,!!e.bionicReading,!!e.highlightFirstWord),ut=It);let tt=`${de}:${Ke}:${Ye}`,$t=Ke||de&&Ye;if(tt!==Ie&&($t||dt)){Ie=tt,dt=$t;let oe=x;Ut(o,{transparentImageBackground:Ke,invertImageInDarkMode:Ye,isDarkTheme:de},()=>{if(oe!==x)return;let me=ke(H,Z);ue(me?Number.MAX_SAFE_INTEGER:b,!1,me)})}else Ie=tt;!Je&&!e.scrollToEnd&&(n!==l||e.targetPage===0)&&window.scrollTo(0,0);let nt=document.fonts;if(!ne&&nt&&typeof nt.load=="function"){let oe=J.split(",")[0]?.trim()||"Literata",me=Ge?"italic ":"";nt.load(`${me}${Et} ${W}px ${oe}`).catch(()=>{})}zn(x),Vn(o,x)}function zn(e){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(e!==x)return;let n=ke(H,Z);ue(n?Number.MAX_SAFE_INTEGER:b,!n,n),Y("fontsSettled",{epoch:e})}).catch(()=>{})}function Vn(e,a){e.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let c=()=>{if(a!==x)return;let u=ke(H,Z);ue(u?Number.MAX_SAFE_INTEGER:b,!1,u)};o.addEventListener("load",c,{once:!0}),o.addEventListener("error",c,{once:!0})})}function ue(e,a=!1,n=!1,r){let o=performance.now(),{vw:c,vh:u}=D(),g=K(),m=vn();m.style.display="none";let p=1,f=0,E=[],k=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=Math.max(c,document.documentElement.scrollWidth,g.scrollWidth);p=Dt(F,c),E=[];let B=n?Math.max(0,p-1):e??b;if(e===void 0&&!n&&r&&r.isConnected){let _=ze(r),$=Math.max(0,_.left+(window.scrollX||0));B=Math.floor(($+2)/c)}f=re(B,p),m.style.display="block",m.style.left=`${Wt(p,c)}px`,window.scrollTo({left:f*c,top:0,behavior:"auto"})}else{let F=Math.max(u,document.documentElement.scrollHeight,g.scrollHeight);if(E=[],p=Math.max(1,Math.ceil(F/u)),n){let B=Math.max(0,F-u);window.scrollTo({top:B,left:0,behavior:"auto"}),f=Math.max(0,p-1)}else if(typeof e=="number"&&e>0){let B=re(e,p),_=Math.max(0,F-u),$=B>=p-1?_:B*u;window.scrollTo({top:$,left:0,behavior:"auto"}),f=B}else f=re(Math.round((window.scrollY||0)/u),p)}let M=`${l}:${p}:${Math.round(c*100)}x${Math.round(u*100)}:${E.length}:${E[E.length-1]??0}`;if(a&&M===V&&!n)return;V=M,d+=1,h=p,b=f;let L=Math.round((performance.now()-o)*100)/100,A=g.querySelector("p")||g,I=window.getComputedStyle(A);Y("layout",{mode:l,layoutVersion:d,pageCount:h,currentPage:b,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:L,layoutCacheHit:k,computedSample:{fontSizePx:Number.parseFloat(I.fontSize||"18")||18,lineHeightPx:Number.parseFloat(I.lineHeight||"27")||27,fontWeight:Number.parseInt(I.fontWeight||"400",10)||400}}),te()}function Ce(e){let a=[],n=e,r=K();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,c=o.parentNode.children,u=0;for(let g=0;g<c.length;g++)if(c[g]===o){u=g;break}a.unshift(`${o.tagName.toLowerCase()}[${u}]`)}n=n.parentNode}return a.join("/")||"root"}let qn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Gn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function He(e,a,n){let r=e.querySelectorAll(qn),o=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(n*.4,G+4)),u=Math.max(4,Math.min(a*.4,q+4));for(let g=0;g<r.length;g++){let m=r[g],p=m.tagName.toLowerCase();if((p==="blockquote"||p==="li")&&m.querySelector(Gn))continue;let f=m.getBoundingClientRect();if(!(f.width<=0||f.height<=0)){if(o){if(f.right>u&&f.left<a-4&&f.bottom>0&&f.top<n)return m}else if(f.bottom>c&&f.top<n-4)return m}}return null}function Un(){let e=K(),{vw:a,vh:n}=D(),r=Math.min(a-24,Math.max(48,q+16)),o=Math.min(n-24,G+28),c="",u="root",g,m=He(e,a,n);if(m)u=Ce(m),m.id&&(g=m.id),c=(m.textContent||"").trim();else{let M=document.elementFromPoint(r,o);M&&M!==e&&e.contains(M)&&(u=Ce(M),M.id&&(g=M.id),c=(M.textContent||"").trim())}let p=c.replace(/\s+/g," ").trim(),f=p.slice(0,64),E=p.slice(64,96),k=h<=1?0:Math.min(1,Math.max(0,b/(h-1)));if(l==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-n);k=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:u,elementId:g,textOffset:0,quotePrefix:"",quoteExact:f,quoteSuffix:E,chapterProgress:k}}function te(){R=Un();let{vw:e,vh:a}=D();Y("location",{anchor:R,progressInChapter:R.chapterProgress,pageHint:{index:b,pageCount:h,layoutVersion:d,viewportWidth:Math.round(e),viewportHeight:Math.round(a)}})}function De(e){let{vw:a,vh:n}=D();if(b=re(e,h),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:b*a,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=b>=h-1?r:b*n;window.scrollTo({top:o,left:0,behavior:"auto"})}te()}function Yn(e){if(!e||e==="root")return null;let a=K(),n=e.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let c=Number.parseInt(o[2],10),u=a.children[c];if(!u)return null;a=u}return a}function We(e){let a=(e||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let g=document.getElementById(r);if(g)return g}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let g=0;g<u.length;g++){let m=u[g],p=m.getAttribute("id");if(p&&p.toLowerCase()===c)return m;let f=m.getAttribute("name");if(f&&f.toLowerCase()===c)return m}return null}function ze(e){let a=e.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=e.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=e.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function he(e,a="center",n){let{vw:r,vh:o}=D();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=ze(e),u=Math.max(0,c.left+(window.scrollX||0)),g=re(Math.floor((u+2)/r),h);De(g)}else if(a==="start"){let c=Math.max(0,document.documentElement.scrollHeight-o),u=ze(e).top,g=typeof n=="number"&&Number.isFinite(n)?n:Math.max(0,G),m=Vt({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:g,maxScrollY:c});window.scrollTo({top:m,left:0,behavior:"auto"}),te()}else e.scrollIntoView({behavior:"auto",block:"center"}),te()}function Kn(e){let a=e.align==="start"?"start":"center",n=(e.fragment?We(e.fragment):null)||(e.elementId?We(e.elementId):null)||(e.elementPath?Yn(e.elementPath):null);if(!n){if(v=null,N=null,typeof e.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:o}=D(),c=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:Math.round(e.chapterProgress*c),left:0,behavior:"auto"}),te()}else h>1&&De(Math.round(e.chapterProgress*(h-1)));return}let r=a==="start"&&v&&v===n&&typeof N=="number"&&Number.isFinite(N)?N:void 0;v=null,N=null,he(n,a,r)}function Ve(e){try{let a=typeof e.data=="string"?JSON.parse(e.data):e.data;if(!a||typeof a!="object"||zt(s,a.sessionId))return;switch(a.type){case"applyStyle":{H=!!a.payload?.scrollToEnd,Z=!1;let n=a.payload?.targetPage==null&&!H,{vw:r,vh:o}=D(),c=K(),u=l==="VERTICAL_SCROLL",g=u&&window.scrollY||0,m=u?Math.max(0,document.documentElement.scrollHeight-o):0,p=n?He(c,r,o):null,f=p&&u&&g>0?p.getBoundingClientRect().top:void 0;bt(a.payload||{});let E=l==="VERTICAL_SCROLL";if(n&&p&&p.isConnected&&E&&u&&g>0){let{vh:k}=D(),M=Math.max(0,document.documentElement.scrollHeight-k),L=f!==void 0?p.getBoundingClientRect().top-f:void 0,A=rt({oldScrollY:g,oldMaxScroll:m,newMaxScroll:M,anchorDeltaPx:L});window.scrollTo({top:A,left:0,behavior:"auto"}),v=p,N=f??null}else n&&p&&p.isConnected?(v=p,N=null):(v=null,N=null);ue(a.payload?.targetPage,!1,H,n?p:null);break}case"measure":ue(a.payload?.targetPage);break;case"goToPage":H=!1,De(Number(a.payload?.index??0));break;case"goToEnd":{H=!0,Z=!1;let{vh:n}=D(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),b=Math.max(0,h-1),te();break}case"goToAnchor":Kn(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),Y("selection",{active:!1,text:""});break}case"chapterEnter":{let n=K(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=un(l,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{Y("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ve),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ve):window.BookFlowBridge.onmessage=Ve);let xt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',se=null;document.addEventListener("click",e=>{let a=e.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let M=n.getAttribute("data-bf-ann");if(M){Y("annotationTapped",{id:M});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",c=bn(o,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,g=(r.textContent||"").trim(),m=We(c),p=!!r.closest(xt),f=!!(m&&!m.closest(xt));if(gn(u,g,c,p,f)){e.preventDefault(),e.stopPropagation(),m?he(m):se&&se.isConnected&&he(se);return}if(pn(u,g,c)&&m&&!p){e.preventDefault(),e.stopPropagation(),se=r;let M=m.closest("aside, li, p, div")||m,L=we(M,!1).slice(0,1600)||(M.textContent||"").trim().slice(0,1600),{vw:A,vh:I}=D(),F=ot(r.getBoundingClientRect(),A,I);Y("footnoteTapped",{href:o,label:g||"Footnote",inlineHtml:L,bounds:F});return}m?(e.preventDefault(),e.stopPropagation(),he(m)):p&&se&&se.isConnected&&(e.preventDefault(),e.stopPropagation(),he(se))}),window.addEventListener("touchstart",()=>{Z=!0,H=!1,v=null,N=null},{passive:!0});let Pe=null;window.addEventListener("scroll",()=>{Pe!==null&&window.clearTimeout(Pe),Pe=window.setTimeout(()=>{Pe=null;let{vw:e,vh:a}=D();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let n=re(Math.round((window.scrollX||0)/e),h),r=n*e;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==b&&(b=n,te())}else if(l==="VERTICAL_SCROLL"){let n=re(Math.round((window.scrollY||0)/a),h);n!==b&&(b=n),te()}},120)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,P=null;let{vw:e,vh:a}=D(),n=K(),r=l==="VERTICAL_SCROLL",o=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-a):0,u=r&&o>0?He(n,e,a):null,g=u?u.getBoundingClientRect().top:void 0;if(j&&bt(j),r&&o>0){let{vh:m}=D(),p=Math.max(0,document.documentElement.scrollHeight-m),f=u&&u.isConnected&&g!==void 0?u.getBoundingClientRect().top-g:void 0,E=rt({oldScrollY:o,oldMaxScroll:c,newMaxScroll:p,anchorDeltaPx:f});window.scrollTo({top:E,left:0,behavior:"auto"})}ue(r?void 0:b,!0)},80)},{passive:!0});let qe=null;document.addEventListener("selectionchange",()=>{qe!==null&&window.clearTimeout(qe),qe=window.setTimeout(()=>{let e=window.getSelection(),a=e?e.toString().trim():"";if(!a||!e||e.rangeCount===0){Y("selection",{active:!1,text:""});return}let n=e.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:c}=D(),u=ot(r,o,c),g=K(),m=Fn(g,n.commonAncestorContainer),p=null;if(m){let f=ye.get(m),E=f?f.origText:we(m,!0),k=we(m,!1),M=f?f.elementPath:Ce(m);(E||k)&&(p={elementPath:M,originalText:E.slice(0,16e3),currentText:k.slice(0,16e3)})}Y("selection",{active:!0,text:a.slice(0,1200),rect:u,paragraph:p})},90)});async function yt(){K();let e=document.fonts;e&&e.ready&&e.status==="loading"&&await Promise.race([e.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),gt(),Y("ready",{schema:i})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{yt()},{once:!0}):yt()})();})();
