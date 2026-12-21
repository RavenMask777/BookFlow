(()=>{function zt(t){let i=Number.isFinite(t.viewportWidthPx)?t.viewportWidthPx:360,s=Math.max(120,Math.round(i*1e3)/1e3),l=Math.max(0,Math.floor(t.marginLeftPx)),d=Math.max(0,Math.floor(t.marginRightPx));if(t.twoColumnOnWide&&s>=700){let x=Math.max(16,l+d),m=Math.max(120,Math.round((s-l-d-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:m,columnGapPx:x,contentMaxWidthPx:m}}let p=Math.max(120,Math.round((s-l-d)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:p,columnGapPx:l+d,contentMaxWidthPx:p}}function Vt(t){let i=Number.isFinite(t.condensePercent)?Number(t.condensePercent):100,s=Math.min(125,Math.max(75,Math.round(i/5)*5)),l=s/100,d=1/l,p=s!==100,x=p?Math.round(t.columnWidthPx*d*1e3)/1e3:t.columnWidthPx,m=p?Math.round(t.columnGapPx*d*1e3)/1e3:t.columnGapPx,y=t.isColumnPaged?`${p?Math.min(t.columnWidthPx,x):t.columnWidthPx}px`:p&&l<1?`${(l*100).toFixed(4)}%`:"100%";return{active:p,condensePercent:s,scale:l,invScale:d,wrapperWidthPct:p?Math.round(100/l*1e4)/1e4:100,layoutPaddingLeftPx:p?Math.round(t.marginLeftPx*d*1e3)/1e3:t.marginLeftPx,layoutPaddingRightPx:p?Math.round(t.marginRightPx*d*1e3)/1e3:t.marginRightPx,layoutColumnWidthPx:x,layoutColumnGapPx:m,mediaMaxWidthCss:y}}function qt(t,i,s){let l=Math.max(1,Number.isFinite(i)?i:1),d=Number.isFinite(s)&&s>0?s:1,p=Number.isFinite(t)?t:l;return Math.max(l,Math.ceil(p*d))}function Gt(t,i){let s=Math.max(1,i),d=(Math.max(s,t)-2)/s;return Math.max(1,Math.ceil(d))}function Ut(t,i){let s=Math.max(1,Math.floor(Number.isFinite(t)?t:1)),l=Math.max(1,Number.isFinite(i)?i:360);return Math.max(0,Math.round((s*l-1)*1e3)/1e3)}function Re(t,i){return!!(t&&!i)}function ae(t,i){if(!Number.isFinite(t))return 0;let s=Math.max(0,i-1);return Math.min(s,Math.max(0,Math.round(t)))}function Yt(t,i){return!t||!i?!0:t!==i}function ot(t,i,s){let l=Math.max(1,i),d=Math.max(1,s),p=P=>Number.isFinite(P)?Math.min(1,Math.max(0,P)):0,x=p(t.left/l),m=Math.max(x,p(t.right/l)),y=p(t.top/d),w=Math.max(y,p(t.bottom/d));return{left:x,top:y,right:m,bottom:w}}function rt(t){let i=Math.max(0,Number.isFinite(t.newMaxScroll)?t.newMaxScroll:0);if(i===0)return 0;let s=Math.max(0,Number.isFinite(t.oldScrollY)?t.oldScrollY:0);if(s===0)return 0;if(typeof t.anchorDeltaPx=="number"&&Number.isFinite(t.anchorDeltaPx)){let p=s+t.anchorDeltaPx;return Math.min(i,Math.max(0,Math.round(p)))}let l=Math.max(1,Number.isFinite(t.oldMaxScroll)?t.oldMaxScroll:1),d=Math.min(1,Math.max(0,s/l));return Math.min(i,Math.max(0,Math.round(d*i)))}function Xt(t){let i=Math.max(0,Number.isFinite(t.maxScrollY)?t.maxScrollY:0);if(i===0)return 0;let s=Number.isFinite(t.currentScrollY)?t.currentScrollY:0,l=Number.isFinite(t.elementTopPx)?t.elementTopPx:0,d=Number.isFinite(t.desiredTopPx)?t.desiredTopPx:0;return Math.min(i,Math.max(0,Math.round(s+(l-d))))}function To(t,i,s){if(i<4||s<4||t.length<i*s*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,d=0,p=0,x=0,m=0,y=Math.max(1,Math.floor(i/64)),w=Math.max(1,Math.floor(s/64)),P=Math.max(2,Math.floor(i*.04)),C=Math.max(2,Math.floor(s*.04));for(let V=0;V<s;V+=w)for(let U=0;U<i;U+=y){let Y=(V*i+U)*4,ie=t[Y],Z=t[Y+1],Q=t[Y+2];if(t[Y+3]<20)continue;let H=Math.max(ie,Z,Q),ee=Math.min(ie,Z,Q),S=H===0?0:(H-ee)/H,I=.2126*ie+.7152*Z+.0722*Q;m++,S>.22&&I>45&&I<225&&x++,(U<P||U>=i-P||V<C||V>=s-C)&&(l++,I>=218&&(S<=.16||H-ee<=16)?d++:I<=36&&(S<=.25||H-ee<=18)&&p++)}if(l===0||m===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let T=d/l,A=p/l,v=x/m,N=T>=.78&&v<.35,G=A>=.78&&v<.35;return{isTextLikeLightBg:N,isTextLikeDarkBg:G,borderWhiteRatio:T,borderDarkRatio:A}}function vo(t,i){let s=new Uint8ClampedArray(t.length);for(let l=0;l<t.length;l+=4){let d=t[l],p=t[l+1],x=t[l+2],m=t[l+3];if(m===0){s[l]=0,s[l+1]=0,s[l+2]=0,s[l+3]=0;continue}let y=Math.max(d,p,x),w=Math.min(d,p,x),P=y-w,C=.2126*d+.7152*p+.0722*x;if(i.sourceBgMode==="light"){let T=Math.max(255-d,255-p,255-x),A=m;if(i.transparentBg){if(T<=22&&P<=22)A=0;else if(T<85&&P<40){let v=(T-22)/63;A=Math.round(m*Math.min(1,Math.max(0,v)))}}if(i.targetDarkBg&&A>0)if(P<32){let v=Math.min(1,Math.max(0,(235-C)/215)),N=Math.round(135+v*106);d=N,p=N+2,x=Math.min(255,N+6)}else C<90&&(d=Math.min(255,Math.round(d*1.28+18)),p=Math.min(255,Math.round(p*1.28)),x=Math.min(255,Math.round(x*1.28)));s[l]=d,s[l+1]=p,s[l+2]=x,s[l+3]=A}else{let T=Math.max(d,p,x),A=m;if(i.transparentBg){if(T<=24&&P<=22)A=0;else if(T<80&&P<38){let v=(T-24)/56;A=Math.round(m*Math.min(1,Math.max(0,v)))}}if(!i.targetDarkBg&&A>0&&P<32){let v=Math.min(1,Math.max(0,(C-20)/215)),N=Math.round(110-v*88);d=N,p=N,x=N}s[l]=d,s[l+1]=p,s[l+2]=x,s[l+3]=A}}return s}var Lo=24,Kt=12*1024*1024,J=new Map,he=0;function ko(t,i){let s=J.get(t);if(s!==void 0&&(he=Math.max(0,he-s.length),J.delete(t)),!(i.length>Kt)){for(;J.size>=Lo||he+i.length>Kt&&J.size>0;){let l=J.keys().next().value;if(l===void 0)break;let d=J.get(l)||"";J.delete(l),he=Math.max(0,he-d.length)}J.set(t,i),he+=i.length}}function Ro(t){let i=2166136261;for(let s=0;s<t.length;s++)i^=t.charCodeAt(s),i=Math.imul(i,16777619);return(i>>>0).toString(36)}function Ao(t,i){return`${i.isDarkTheme?"D":"L"}_${i.transparentImageBackground?"T":"0"}_${i.invertImageInDarkMode?"I":"0"}_${Ro(t)}_${t.length}`}function Jt(t){return t?/^data:image\/svg\+xml/i.test(t)||/\.svg(?:[?#].*)?$/i.test(t):!0}async function No(t,i){if(!t||!i.transparentImageBackground&&!(i.isDarkTheme&&i.invertImageInDarkMode))return{src:t,mode:"original"};if(Jt(t))return{src:t,mode:"original"};let s=Ao(t,i),l=J.get(s);if(l!==void 0)return J.delete(s),J.set(s,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:t,mode:"original"};try{let d=await new Promise((C,T)=>{let A=new Image;/^https?:/i.test(t)&&(A.crossOrigin="anonymous"),A.onload=()=>C(A),A.onerror=()=>T(new Error("Image load error")),A.src=t}),p=d.naturalWidth,x=d.naturalHeight;if(p<8||x<8||p>2400||x>2400||p*x>4e6)return{src:t,mode:"original"};let m=document.createElement("canvas");m.width=p,m.height=x;let y=m.getContext("2d",{willReadFrequently:!0});if(!y)return{src:t,mode:"original"};y.drawImage(d,0,0);let w=y.getImageData(0,0,p,x),P=To(w.data,p,x);if(i.transparentImageBackground&&(P.isTextLikeLightBg||P.isTextLikeDarkBg)){let C=vo(w.data,{targetDarkBg:i.isDarkTheme,transparentBg:!0,sourceBgMode:P.isTextLikeLightBg?"light":"dark"});w.data.set(C),y.putImageData(w,0,0);let T=m.toDataURL("image/png");return ko(s,T),{src:T,mode:"transparent-text"}}return i.isDarkTheme&&i.invertImageInDarkMode?{src:t,mode:"css-invert"}:{src:t,mode:"original"}}catch{return{src:t,mode:"original"}}}var Ae=0;function jt(t,i,s){Ae+=1;let l=Ae,d=Array.from(t.querySelectorAll("img"));if(d.length===0)return;let p=i.transparentImageBackground||i.isDarkTheme&&i.invertImageInDarkMode,x=0;for(let m of d){if(m.getAttribute("data-bf-cover")==="true"||m.closest(".bf-cover-page")){m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let y=m.getAttribute("data-bf-orig-src")||m.getAttribute("src")||"";if(!y)continue;if(m.hasAttribute("data-bf-orig-src")||m.setAttribute("data-bf-orig-src",y),!p||Jt(y)){m.getAttribute("src")!==y&&m.setAttribute("src",y),m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let w=m.dataset.bfResolvedUrl||m.currentSrc||m.src||y;w&&!w.startsWith("data:image/png")&&(m.dataset.bfResolvedUrl=w);let P=m.dataset.bfResolvedUrl||y;x+=1,No(P,i).then(C=>{l!==Ae||!t.contains(m)||(C.mode==="transparent-text"?(m.removeAttribute("data-bf-invert"),m.setAttribute("data-bf-processed","transparent"),m.setAttribute("src",C.src)):C.mode==="css-invert"?(m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y),m.setAttribute("data-bf-invert","true")):(m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y)))}).finally(()=>{x-=1,x===0&&l===Ae&&s&&s()})}}function Fo(t){return t.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Io=/[\p{L}\p{N}_]/u;function Ne(t){return!!t&&Io.test(t)}function Zt(t){return!Array.isArray(t)||t.length===0?[]:t.map((s,l)=>({rule:s,index:l})).filter(({rule:s})=>!!(s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0)).sort((s,l)=>{let d=l.rule.originalTerm.length-s.rule.originalTerm.length;return d!==0?d:s.index-l.index}).map(({rule:s})=>({rule:s,wholeWord:s.wholeWord!==!1,startsWord:Ne(s.originalTerm[0]),endsWord:Ne(s.originalTerm[s.originalTerm.length-1]),regex:new RegExp(Fo(s.originalTerm),s.caseSensitive?"g":"gi")}))}function Qt(t,i){if(!t||i.length===0)return[{text:t,ruleId:null,originalText:null}];let s=new Array(i.length);for(let p=0;p<i.length;p++)s[p]={start:-1,end:-1,matchedText:""};let l=[],d=0;for(;d<t.length;){let p=-1,x=-1,m=null,y="";for(let w=0;w<i.length;w++){let P=s[w];if(P.start===-2)continue;let C=i[w];if(P.start<d){C.regex.lastIndex=d;let T=C.regex.exec(t),A=!1;for(;T;){let v=T.index,N=v+T[0].length;if(C.wholeWord){let G=!C.startsWord||v===0||!Ne(t[v-1]),V=!C.endsWord||N>=t.length||!Ne(t[N]);if(!G||!V){C.regex.lastIndex=v+1,T=C.regex.exec(t);continue}}P.start=v,P.end=N,P.matchedText=T[0],A=!0;break}if(!A){P.start=-2;continue}}(p===-1||P.start<p||P.start===p&&P.end-P.start>x-p)&&(p=P.start,x=P.end,m=C.rule,y=P.matchedText)}if(m===null||p===-1){if(d===0)return[{text:t,ruleId:null,originalText:null}];l.push({text:t.slice(d),ruleId:null,originalText:null});break}p>d&&l.push({text:t.slice(d,p),ruleId:null,originalText:null}),l.push({text:m.replacementTerm??"",ruleId:m.id,originalText:y}),d=Math.max(x,p+1)}return l.length>0?l:[{text:t,ruleId:null,originalText:null}]}function st(t,i,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(t)?t:18)),p=Math.max(.7,Math.min(2,Number.isFinite(i)?i:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),m=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(x-m)>.03?x/m:1;return Math.round(d*p*y*10)/10}function en(t,i){return t?`#bf-reader-content { text-shadow: ${i?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function tn(t){return t?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var Bo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function nn(t){if(!t)return null;let i=t.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let s of Bo)if(s.pattern.test(i))return s.weights;return null}function on(t,i){let s=Math.max(300,Math.min(800,Number.isFinite(t)?t:400));if(!i||i.length===0)return s;let l=i[0],d=Math.abs(s-l);for(let p=1;p<i.length;p++){let x=i[p],m=Math.abs(s-x);(m<d||m===d&&x<l)&&(l=x,d=m)}return l}function rn(t){if(!t)return!1;let i=/text-shadow\s*:\s*([^;!}]+)/gi,s=i.exec(t);for(;s;){let l=s[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;s=i.exec(t)}return!1}function it(t){switch((t||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Oo=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function an(t,i,s){if(s)return!1;let l=it(t),d=it(i);return l==="epub-default"?!0:d==="epub-default"?l==="left":l===d}function sn(t){return t?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function at(t){return t?String(t).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function $o(t){let i=String(t||"").replace(/\s+/g," ").trim();if(!i||/[{};<>]/.test(i)||i.startsWith("@"))return null;let s=i.toLowerCase();if(s==="html"||s===":root")return null;if(s==="body"||s==="html body")return"html body #bf-reader-content";if(i.includes("#bf-reader-content"))return i;let l=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,x,m,y]=l;return y?`${x} ${m} #bf-reader-content ${y.trim()}`:`${x} ${m} #bf-reader-content`}let d=i.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(d){let[,x,m]=d;return m?`html ${x} #bf-reader-content ${m.trim()}`:`html ${x} #bf-reader-content`}let p=i.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(p){let[,x,m]=p;return m?`${x} body #bf-reader-content ${m.trim()}`:`${x} body #bf-reader-content`}return`html body #bf-reader-content ${i}`}function ln(t,i,s){if(!Array.isArray(t)||t.length===0)return"";let l=at(s),d=[],p=new Set;for(let w of t){if(!w||!Array.isArray(w.selectors)||w.selectors.length===0)continue;let P="";if(w.mode==="keep"){if(i||w.isBodyRole)continue;P=at(w.originalFontFamilyCss)}else w.mode==="body"?P=i?l:"var(--bf-font-family)":w.mode==="replace"&&(P=at(w.fontFamilyCss));if(!P)continue;let C=new Set,T=[];for(let A of w.selectors){let v=$o(A);v&&!C.has(v)&&(C.add(v),T.push(v),w.isBodyRole||p.add(v.toLowerCase()))}T.length!==0&&d.push({rule:w,scoped:T,targetValue:P})}let x=[],m=[];for(let w of d){let P=w.rule.isBodyRole?w.scoped.filter(T=>!p.has(T.toLowerCase())):w.scoped;if(P.length===0)continue;let C=`${P.join(`,
      `)} {
        font-family: ${w.targetValue} !important;
      }`;w.rule.isBodyRole?x.push(C):m.push(C)}let y=[...x,...m];return y.length===0?"":`
      ${y.join(`
      `)}`}function cn(t){let i=t?"auto":"none",s=Oo;return`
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
      }`}function ye(t){if(t.length===0)return 0;let i=[...t].sort((d,p)=>d.value-p.value),s=i.reduce((d,p)=>d+Math.max(1,p.weight),0),l=0;for(let d of i)if(l+=Math.max(1,d.weight),l>=s/2)return d.value;return i[i.length-1].value}function un(t,i=1,s=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),d=t.reduce((S,I)=>S+Math.max(0,I.chars),0);if(t.length===0||d<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:s,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let p=t.filter(S=>Number.isFinite(S.fontSizePx)&&S.fontSizePx>0).map(S=>({value:S.fontSizePx/l,weight:Math.max(1,S.chars)})),x=p.length>0?ye(p):18,m=Math.max(10,Math.min(36,Math.round(x))),y=t.filter(S=>Number.isFinite(S.fontWeight)&&S.fontWeight>0).map(S=>({value:S.fontWeight,weight:Math.max(1,S.chars)})),w=y.length>0?ye(y):400,P=Math.max(300,Math.min(800,Math.round(w/100)*100)),C=0,T=0,A=0,v={},N=[],G=[],V=[];for(let S of t){let I=Math.max(1,S.chars);S.isItalic&&(C+=I),S.isUnderline&&(T+=I),S.hyphenAuto&&(A+=I);let ce=it(S.textAlign);v[ce]=(v[ce]??0)+I;let ue=Math.max(8,S.fontSizePx);S.lineHeightPx!==null&&Number.isFinite(S.lineHeightPx)&&S.lineHeightPx>0?N.push({value:S.lineHeightPx/ue,weight:I}):N.push({value:1.5,weight:I}),Number.isFinite(S.marginBottomPx)&&S.marginBottomPx>=0&&G.push({value:S.marginBottomPx/ue,weight:I}),Number.isFinite(S.letterSpacingPx)&&V.push({value:S.letterSpacingPx/ue,weight:I})}let U=N.length>0?ye(N):1.7,Y=Math.max(1.1,Math.min(2.6,Math.round(U*20)/20)),ie=G.length>0?ye(G):1.15,Z=Math.max(0,Math.min(2.2,Math.round(ie*20)/20)),Q=V.length>0?ye(V):0,q=Math.max(-.04,Math.min(.24,Math.round(Q*100)/100)),H="epub-default",ee=0;for(let[S,I]of Object.entries(v))I>ee&&(H=S,ee=I);return{hasProse:!0,fontSizePx:m,fontWeight:P,fontItalic:C>d*.6,fontUnderline:T>d*.6,textShadow:s,lineHeight:Y,paragraphSpacingEm:Z,letterSpacingEm:q,textAlign:H,hyphenation:A>d*.5}}var lt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${lt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,_o=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,Ho=new Set(["p","li","dd","dt","td","blockquote","div"]);function dn(t,i,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(i)?i:18)),p=st(d,1,s,l),x=Number.isFinite(t)?t:p;return Math.round((x-p)*10)/10}function Be(t,i,s=1,l=1,d=8,p=96){let x=Math.max(4,Math.min(120,Number.isFinite(t)?t:18)),m=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),w=Math.abs(m-y)>.03?m/y:1,P=Number.isFinite(i)?i:0,C=Math.max(d,Math.min(p,x*w+P));return Math.round(C*10)/10}function mn(t,i){let s=(t.tagName||"").toLowerCase();if(!Ho.has(s)||s==="div"&&!t.isLeafBlock||t.hasExplicitInlineFontSize||t.semanticHints&&_o.test(t.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(i)?i:18));return!(t.origCssPx>=l+1.25||t.origCssPx<=l-1.25&&t.textLength<240)}function fn(t){return t?`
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
      }`:""}function hn(t,i,s){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Ie} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${t}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${i}
        ${s?"text-decoration: underline !important;":""}
      }`}function gn(t,i){return t==="VERTICAL_SCROLL"?i?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":i?"bfChapterEnterNext":"bfChapterEnterPrev"}function Fe(t){return(t||"").replace(/\s+/g," ").trim()}function pn(t){return(t||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function bn(t,i,s,l,d){let p=Fe(s);if(!p||!Array.isArray(t)||t.length===0)return null;let x=null,m=null;for(let y of t)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Fe(y.originalText)===p){if(y.elementPath&&y.elementPath!=="root"&&i&&y.elementPath===i)return y;!x&&typeof d=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===d?x=y:!m&&typeof y.occurrenceIndex!="number"&&(m=y)}return x||m}var Wo=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,xn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,yn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Do=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function En(t,i,s,l,d){if((t||"").toLowerCase().includes("backlink"))return!0;let x=(i||"").trim();return x.length>0&&xn.test(x)||s&&yn.test(s)?!0:!!(l&&d)}function Mn(t,i,s){let l=(t||"").toLowerCase();if(l.includes("backlink"))return!1;let d=(i||"").trim();return d.length>0&&xn.test(d)||s&&yn.test(s)?!1:l.includes("noteref")||l.includes("footnote")||d.length>0&&d.length<=6&&Wo.test(d)?!0:Do.test(s||"")}function wn(t,i=""){let s=(t||"").trim();if(!s)return null;let l=s.indexOf("#");if(l<0)return null;let d=s.slice(l+1).trim();if(!d)return null;let p=s.slice(0,l).trim();if(!p)return d;if(/^[a-z][a-z0-9+.-]*:/i.test(p))return null;let x=w=>{try{return decodeURIComponent(w)}catch{return w}},m=x(p).replace(/\\/g,"/").replace(/^\.\//,""),y=x(i).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+m.toLowerCase())||y.toLowerCase()===m.toLowerCase())return d;if(!m.includes("/")){let w=y.split("/").pop()||"";if(w&&w.toLowerCase()===m.toLowerCase())return d}return null}var zo=new Set(["small","sup","sub","font"]);function Pn(t,i,s,l){let d=(t||"").toLowerCase();return!zo.has(d)||l?!1:d==="sup"||d==="sub"?s>=60||i>=2&&s>=25:i>=3&&s>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let i=1,s=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",d=0,p=0,x=0,m=1,y=null,w=null,P=null,C=null,T=null,A=null,v=null,N=null,G="",V=24,U=24,Y=24,ie=24,Z=1,Q=null,q=!1,H=!1,ee="",S=null,I=null,ce="",ue="[]",ct="[]",ut="[]",dt="false:false",Oe="false:false:false",mt=!1,$e=!0,se=18,ft=null,ht=null,Ee=new WeakMap,_e=[],Me=new WeakMap,we=[];function W(){let e=window.visualViewport,a=!!(e&&Math.abs((e.scale||1)-1)<.01&&e.width>1&&e.height>1),n=(a?e.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?e.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function X(e,a){try{let n=JSON.stringify({schema:i,sessionId:s,type:e,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function He(){if(we.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&we.push({el:n,text:n.textContent||""})})}function gt(){try{let e=document.body||document.documentElement;if(!e)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",e.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");e.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let Cn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Sn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Tn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function vn(e,a){let n=[],r=e,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let c=r.getAttribute("role");c&&n.push(c);let u=r.getAttribute("epub:type");u&&n.push(u),r=r.parentElement,o+=1}return n.join(" ")}function Ln(){for(let e of _e)e.el.isConnected&&(e.origInlineFontSize?e.el.style.setProperty("font-size",e.origInlineFontSize,e.origInlinePriority||""):e.el.style.removeProperty("font-size"),e.el.removeAttribute("data-bf-fs-shifted"))}function kn(e,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),c=[],u=new WeakMap,f=e.querySelectorAll(Cn),h=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let b=0;b<f.length;b++){let g=f[b];if(g.hasAttribute("data-bf-glossary")||g.hasAttribute("data-bf-ann")||g.hasAttribute("data-bf-bionic")||g.hasAttribute("data-bf-firstword")||g.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let E=g.tagName.toLowerCase(),L=window.getComputedStyle(g),M=Number.parseFloat(L.fontSize||"");if(!Number.isFinite(M)||M<1)continue;let k=Math.round(M/o*100)/100,R=g.style.getPropertyValue("font-size"),B=g.style.getPropertyPriority("font-size"),F=!!R;if(Sn.has(E)){let O=!g.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!g.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(E==="p"||E==="li"||E==="dd"||E==="blockquote"||E==="div"&&O)&&an(L.textAlign,h,!1)?g.setAttribute("data-bf-align-body","1"):g.removeAttribute("data-bf-align-body");let $=(g.textContent||"").replace(/\s+/g," ").trim().length,_=vn(g,e),D=mn({tagName:E,origCssPx:k,textLength:$,hasExplicitInlineFontSize:F,semanticHints:_,isLeafBlock:O},n),j=!D&&k<n?8:9;u.set(g,k),c.push({el:g,tagName:E,origCssPx:k,origInlineFontSize:R,origInlinePriority:B,isUnifiedProse:D,minPx:j})}else{let O=n,$=g.parentElement;for(;$&&$!==e;){let ve=u.get($);if(ve!==void 0){O=ve;break}$=$.parentElement}let _=`${typeof g.className=="string"?g.className:""} ${g.id||""} ${g.getAttribute("role")||""} ${g.getAttribute("epub:type")||""}`,D=Tn.test(_),j=E==="small"||E==="sub"||E==="sup";if(!j&&!F&&!D&&Math.abs(k-O)<.75)continue;let oe=k<n||j?8:9;u.set(g,k),c.push({el:g,tagName:E,origCssPx:k,origInlineFontSize:R,origInlinePriority:B,isUnifiedProse:!1,minPx:oe})}}_e=c,ft=r}function Rn(e,a,n,r){let o=dn(e,se,a,n),c=r&&Math.abs(o)<.05;for(let u of _e){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-se)>=.4){let b=Be(se,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${b}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&$e&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-se)>=.5){let b=Be(u.origCssPx,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${b}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let f=u.isUnifiedProse?se:u.origCssPx,h=Be(f,o,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${h}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function pt(e=!0,a=!0){let n=K();He();let r=gt(),o=we.some(b=>rn(b.text));if(!o){let b=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),g=Math.min(40,b.length);for(let E=0;E<g;E++){let L=window.getComputedStyle(b[E]).textShadow;if(L&&L!=="none"){o=!0;break}}}let c=[],u=n.querySelectorAll("p, li, blockquote, dd");for(let b=0;b<u.length&&c.length<24;b++){let g=u[b];(g.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(g)}if(c.length<24){let b=n.querySelectorAll(`div${lt}`);for(let g=0;g<b.length&&c.length<24;g++){let E=b[g];if(E.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(E.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(E)}}let f=c.map(b=>{let g=window.getComputedStyle(b),E=(b.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(g.fontSize||"18")||18,M=Number.parseInt(g.fontWeight||"400",10)||400,k=g.fontStyle==="italic"||g.fontStyle==="oblique",B=(g.textDecorationLine||g.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(g.lineHeight||""),O=Number.isFinite(F)&&F>0?F:null,$=Number.parseFloat(g.marginBottom||"0")||0,_=Number.parseFloat(g.letterSpacing||"0"),D=Number.isFinite(_)?_:0,j=(g.hyphens||g.webkitHyphens||"").toLowerCase();return{chars:E,fontSizePx:L,fontWeight:M,isItalic:k,isUnderline:B,lineHeightPx:O,marginBottomPx:$,letterSpacingPx:D,textAlign:g.textAlign||"start",hyphenAuto:j==="auto"}}),h=un(f,r,o);$e=h.hasProse,se=h.fontSizePx,kn(n,r,se,a),e&&X("epubCss",{hasProse:h.hasProse,fontSizePx:h.fontSizePx,fontWeight:h.fontWeight,fontItalic:h.fontItalic,fontUnderline:h.fontUnderline,textShadow:h.textShadow,lineHeight:h.lineHeight,paragraphSpacingEm:h.paragraphSpacingEm,letterSpacingEm:h.letterSpacingEm,textAlign:h.textAlign,hyphenation:h.hyphenation,zoomScale:r})}function K(){if(C&&document.body.contains(C))return P=document.getElementById("bf-page-frame"),C;let e=document.getElementById("bf-reader-content");if(e)return C=e,e.classList.add("bookflow-reader-prose"),P=document.getElementById("bf-page-frame"),e;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),P=a,C=n,An(n),He(),n}function An(e){let a=e.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let c=a[o];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let f=c.children[0],h=f.tagName.toLowerCase();if(h!=="small"&&h!=="sup"&&h!=="sub"&&h!=="font")continue;let b=(f.textContent||"").replace(/\s+/g," ").trim().length;b<Math.floor(u*.92)||n.push({el:f,tag:h,len:b})}let r=0;for(;r<n.length;){let o=n[r].tag,c=r+1,u=n[r].len;for(;c<n.length&&n[c].tag===o;)n[c].len>u&&(u=n[c].len),c++;if(Pn(o,c-r,u,!1))for(let f=r;f<c;f++){let h=n[f].el,b=h.parentNode;if(b){for(;h.firstChild;)b.insertBefore(h.firstChild,h);b.removeChild(h)}}r=c}}function Nn(){if(T&&T.parentNode===document.body)return T;let e=document.getElementById("bf-end-spacer");if(e)return T=e,e;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),T=a,a}function Fn(){if(y&&y.parentNode)return y;let e=document.createElement("style");return e.id="bf-runtime-style",(document.head||document.documentElement).appendChild(e),y=e,e}function In(){if(w&&w.parentNode)return w;let e=document.createElement("style");return e.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(e),w=e,e}function te(e,a){let n=e.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){o.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),e.normalize())}function bt(e,a){let n=[],r=document.createTreeWalker(e,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let c=o.parentElement;c&&o.nodeValue&&o.nodeValue.trim().length>0&&!c.closest(a)&&n.push(o),o=r.nextNode()}return n}function Bn(e,a){if(te(e,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let c=JSON.parse(a);Array.isArray(c)&&(n=c)}catch{return}let r=Zt(n);if(r.length===0)return;let o=bt(e,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of o){let u=c.nodeValue||"",f=Qt(u,r);if(f.length===1&&f[0].ruleId===null)continue;let h=c.parentNode;if(!h)continue;let b=document.createDocumentFragment();for(let g of f)if(g.ruleId===null)g.text&&b.appendChild(document.createTextNode(g.text));else{let E=document.createElement("span");E.setAttribute("data-bf-glossary",g.ruleId),E.setAttribute("data-bf-orig",g.originalText??""),E.className="bf-glossary-term",E.textContent=g.text,b.appendChild(E)}h.replaceChild(b,c)}}let On="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",We="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Pe(e,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,c=o.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let u="";for(let f=0;f<o.childNodes.length;f++)u+=n(o.childNodes[f]);return u};return n(e).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function $n(e){let a=[],n=e.querySelectorAll(On);for(let r=0;r<n.length;r++){let o=n[r];o===e||o.closest("script, style, svg")||o.querySelector(We)||a.push(o)}return a}function _n(e,a){let n=a;for(;n&&n!==e&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector(We)||o==="div"&&!r.querySelector(We))return r}n=n.parentNode}return null}function Hn(e){e.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=Ee.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function Wn(e,a){if(Hn(e),!a||a==="[]")return;let n=[];try{let f=JSON.parse(a);Array.isArray(f)&&(n=f)}catch{return}let r=n.filter(f=>!!(f&&f.enabled!==!1&&f.originalText));if(r.length===0)return;let o=$n(e),c=new Set,u=new Map;for(let f of o){let h=Ee.get(f);if(!h){if(h={origHtml:f.innerHTML,origText:Pe(f,!0),elementPath:Ce(f)},!h.origText)continue;Ee.set(f,h)}let b=Fe(h.origText),g=u.get(b)??0;u.set(b,g+1);let E=bn(r,h.elementPath,h.origText,c,g);if(!E)continue;c.add(E.id);let L=pn(E.editedText),M=document.createDocumentFragment();L.split(`
`).forEach((R,B)=>{B>0&&M.appendChild(document.createElement("br")),R.length>0&&M.appendChild(document.createTextNode(R))}),f.textContent="",f.appendChild(M),f.setAttribute("data-bf-para-edit",E.id),f.classList.add("bf-para-edited")}}function Dn(e,a){let n=e.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),c=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${c}, ${a})`}function zn(e,a){if(te(e,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=bt(e,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let c=(o.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let f=r[u],h=f.nodeValue||"",b=h.indexOf(c);if(b===-1)continue;let g=f.parentNode;if(!g)break;let E=document.createDocumentFragment(),L=b>0?document.createTextNode(h.slice(0,b)):null;L&&E.appendChild(L);let M=document.createElement("span");M.setAttribute("data-bf-ann",o.id),M.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(M.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):o.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=o.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):o.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=o.colorHex||"#F59E0B"):(M.style.backgroundColor=Dn(o.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),o.note&&o.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=h.slice(b,b+c.length),E.appendChild(M);let k=b+c.length<h.length?document.createTextNode(h.slice(b+c.length)):null;k&&E.appendChild(k),g.replaceChild(E,f);let R=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&R.push(L),k&&k.nodeValue&&k.nodeValue.trim().length>0&&R.push(k),r.splice(u,1,...R);break}}}function Vn(e,a,n){if(te(e,"data-bf-bionic"),te(e,"data-bf-firstword"),!a&&!n)return;e.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let c=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),u=[],f=c.nextNode();for(;f;){let b=f.parentElement;b&&f.nodeValue&&f.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(f),f=c.nextNode()}let h=!1;for(let b of u){let g=b.nodeValue||"",E=b.parentNode;if(!E)continue;let L=g.split(/(\s+)/),M=document.createDocumentFragment(),k=!1;for(let R of L){if(!R||/^\s+$/.test(R)){M.appendChild(document.createTextNode(R));continue}let B=R.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!h&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(R)){h=!0,k=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=R,M.appendChild(F);continue}if(a&&B){k=!0;let F=B[1],O=B[2],$=B[3],_=O.length<=3?1:Math.ceil(O.length*.48);F&&M.appendChild(document.createTextNode(F));let D=document.createElement("span");D.setAttribute("data-bf-bionic","1"),D.style.fontWeight="700",D.textContent=O.slice(0,_),M.appendChild(D),M.appendChild(document.createTextNode(O.slice(_)+$));continue}M.appendChild(document.createTextNode(R))}k&&E.replaceChild(M,b)}})}function qn(e){He();for(let n of we)n.el.textContent=e?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!e})}function Gn(e,a,n){e.querySelectorAll("[style]").forEach(o=>{let c=o;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(n)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(a){let f=(c.style.color||"").trim().toLowerCase();(f==="black"||f==="#000"||f==="#000000"||f.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function Un(e,a){e.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let c=Me.get(o);c&&(c.margin?o.style.setProperty("margin",c.margin):(c.marginTop&&o.style.setProperty("margin-top",c.marginTop),c.marginBottom&&o.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&o.style.setProperty("line-height",c.lineHeight),Me.delete(o))}else{if(Me.has(o)||Me.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let c=o.style.getPropertyValue("margin-left"),u=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),c&&o.style.setProperty("margin-left",c),u&&o.style.setProperty("margin-right",u)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function xt(e){let a={...e};delete a.targetPage,delete a.scrollToEnd,Q=a,p+=1;let n=l;e.mode&&(l=e.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":e.mode);let r=document.documentElement,o=K(),c=Fn(),u=In(),f=e.customFontsCss||"";f!==ee&&(u.textContent=f,ee=f);let h=!!(e.usePublisherStyles??!0);S!==h&&(qn(h),S=h,I=null),ft!==h&&(Ln(),c.textContent="",I=null,pt(!1,h));let{vw:b,vh:g}=W(),E=Math.max(4,Number(e.marginHorizontalPx??24)),L=Math.max(4,Number(e.marginVerticalPx??24)),M=Math.max(4,Number(e.marginLeftPx??E)),k=Math.max(4,Number(e.marginRightPx??E)),R=Math.max(4,Number(e.marginTopPx??L)),B=Math.max(4,Number(e.marginBottomPx??L));V=Math.round((R+B)/2),U=M,Y=R,ie=B;let F=Math.max(10,Math.min(36,Number(e.fontSizePx??18))),O=Math.max(.7,Math.min(2,Number(e.fontScale??1))),$=Math.max(.75,Math.min(1.35,Number(e.systemFontScale??1))),_=I??(I=gt()),D=st(F,O,$,_),j=e.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",oe=!!e.isEpubDefault,ve=Math.max(300,Math.min(800,Number(e.fontWeight??400))),eo=oe?null:nn(j),Mt=on(ve,eo),Ye=!!(e.fontItalic??!1),wt=!!(e.fontUnderline??!1),to=!!(e.textShadow??!1),no=!!(e.fontSmoothing??!0),oo=Math.max(1,Math.min(3,Number(e.lineHeight??1.7))),ro=Math.max(0,Math.min(3,Number(e.paragraphSpacingEm??1.15))),ao=Math.max(-.05,Math.min(.5,Number(e.letterSpacingEm??0))),io=Number(e.condensePercent??100),Pt=e.textAlign||"epub-default",Ct=Pt!=="epub-default",pe=!!(e.preservePublisherTypography??(oe&&h)),so=e.backgroundColor||"#F7F3EA",lo=e.textColor||"#231F1A",co=e.linkColor||"#1D4ED8",me=!!(e.isDarkTheme??!1),Xe=!!(e.overridePublisherColors??!0),uo=!!(e.hyphenation??!1),St=typeof e.indentFirstLineEm=="number"&&Number.isFinite(e.indentFirstLineEm)?Math.max(0,Math.min(3,e.indentFirstLineEm)):e.indentFirstLine?1.5:0,mo=!!(e.trimBlankLines??!1),fo=!!(e.twoColumnOnWide??!1),Ke=!!(e.invertImageInDarkMode??!1),Je=!!(e.transparentImageBackground??!1),ho=!!(e.hasBackgroundTexture??!1),Tt=zt({viewportWidthPx:b,marginLeftPx:M,marginRightPx:k,twoColumnOnWide:fo});r.style.setProperty("--bf-bg",so),r.style.setProperty("--bf-fg",lo),r.style.setProperty("--bf-link",co),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${D}px`),r.style.setProperty("--bf-font-weight",String(Mt)),r.style.setProperty("--bf-line-height",String(oo)),r.style.setProperty("--bf-para-gap",`${ro}em`),r.style.setProperty("--bf-letter-spacing",`${ao}em`),r.style.setProperty("--bf-margin-h",`${E}px`),r.style.setProperty("--bf-margin-v",`${L}px`),r.style.setProperty("--bf-text-align",Ct?Pt:"start");let Le=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",z=Vt({condensePercent:io,marginLeftPx:M,marginRightPx:k,columnWidthPx:Tt.columnWidthPx,columnGapPx:Tt.columnGapPx,isColumnPaged:Le});Z=z.scale;let vt=z.active?`transform: scaleX(${z.scale.toFixed(4)}) !important; transform-origin: left top !important;`:"",go=z.active?`
      #bf-reader-content img:not(picture img),
      #bf-reader-content svg:not(svg svg),
      #bf-reader-content picture,
      #bf-reader-content video,
      #bf-reader-content canvas {
        transform: scaleX(${z.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
        max-width: ${z.mediaMaxWidthCss} !important;
      }
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter,
      #bf-reader-content .ornament,
      #bf-reader-content .asterism,
      #bf-reader-content .dinkus,
      #bf-reader-content .scene-break {
        transform: scaleX(${z.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
      }
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter {
        display: inline-block;
      }`:"";o.style.transform="",P&&(P.style.height=""),G="";let po=Xe?`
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
      }`:"",Lt=Le?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${b}px !important;
        height: ${g}px !important;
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
        height: ${g}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${g}px !important;
        padding: ${R}px ${z.layoutPaddingRightPx}px ${B}px ${z.layoutPaddingLeftPx}px !important;
        column-width: ${z.layoutColumnWidthPx}px !important;
        column-gap: ${z.layoutColumnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
        ${vt}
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
        width: ${z.wrapperWidthPct}% !important;
        padding: ${R}px ${z.layoutPaddingRightPx}px ${B}px ${z.layoutPaddingLeftPx}px !important;
        overflow-x: hidden;
        ${vt}
      }`,bo=Math.max(160,Math.floor(g)-R-B-24),je=Le?`${z.layoutColumnWidthPx}px`:"100%",kt=ho?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",be=oe?"":"font-family: var(--bf-font-family) !important;",Rt=sn(oe),ke="";if(e.fontRoleOverridesJson&&e.fontRoleOverridesJson!=="[]")try{let re=JSON.parse(e.fontRoleOverridesJson);if(Array.isArray(re)){let fe=typeof re[0]?.bodyFontFamilyCss=="string"?re[0].bodyFontFamilyCss:"";ke=ln(re,oe,fe)}}catch{ke=""}let At=Ct?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Nt=cn(uo),xo=Ye?"font-style: italic !important;":"font-style: normal !important;",Ft=Ye?"font-style: italic !important;":"",It=wt?"text-decoration: underline !important;":"text-decoration: none;",Bt=en(to,me),xe=tn(no),yo=St>0?`#bf-reader-content p { text-indent: ${Number(St.toFixed(2))}em !important; }`:"",Eo=mo?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Mo=Math.abs($-_)>.03?`font-size: ${($/_*100).toFixed(2)}%;`:"",wo=fn($e),Po=hn(be,Ft,wt),Co=pe?`
      html {
        ${Mo}
      }
      html, body {
        ${kt}
        color: var(--bf-fg);
        ${xe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Lt}
      #bf-reader-content {
        ${xe}
      }
      ${wo}
      ${Rt}
      ${At}
      ${Nt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Bt}
      ${ke}
      `:`
      html, body {
        ${kt}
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
      ${Lt}
      #bf-reader-content {
        ${be}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${xe}
        ${It}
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
        ${xo}
        ${It}
      }
      ${Po}
      ${Rt}
      ${At}
      ${Nt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${h?"":be}
        ${Ft}
        text-wrap: balance;
      }
      ${h?"":`
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      `}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${Bt}
      ${ke}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Co}
      ${yo}
      ${Eo}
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
        max-height: ${bo}px !important;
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
        ${h?"":"font-size: 0.88em;"}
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
      ${go}
      ${po}
    `;let Ot=`${me}:${Xe}`;Ot!==ce&&(Gn(o,me,Xe),ce=Ot),ht!==pe&&(Un(o,pe),ht=pe),Rn(D,$,_,pe);let Ze=e.paragraphEditsJson||"[]",Qe=e.glossaryJson||"[]",et=e.annotationsJson||"[]",$t=`${!!e.bionicReading}:${!!e.highlightFirstWord}`,_t=Ze!==ct;_t&&(te(o,"data-bf-bionic"),te(o,"data-bf-firstword"),te(o,"data-bf-ann"),te(o,"data-bf-glossary"),Wn(o,Ze),ct=Ze);let Ht=_t||Qe!==ue,Wt=Ht||et!==ut,So=Wt||$t!==dt;Ht&&(Bn(o,Qe),ue=Qe),Wt&&(zn(o,et),ut=et),So&&(Vn(o,!!e.bionicReading,!!e.highlightFirstWord),dt=$t);let tt=`${me}:${Je}:${Ke}`,Dt=Je||me&&Ke;if(tt!==Oe&&(Dt||mt)){Oe=tt,mt=Dt;let re=p;jt(o,{transparentImageBackground:Je,invertImageInDarkMode:Ke,isDarkTheme:me},()=>{if(re!==p)return;let fe=Re(q,H);de(fe?Number.MAX_SAFE_INTEGER:x,!1,fe)})}else Oe=tt;!Le&&!e.scrollToEnd&&(n!==l||e.targetPage===0)&&window.scrollTo(0,0);let nt=document.fonts;if(!oe&&nt&&typeof nt.load=="function"){let re=j.split(",")[0]?.trim()||"Literata",fe=Ye?"italic ":"";nt.load(`${fe}${Mt} ${D}px ${re}`).catch(()=>{})}Yn(p),Xn(o,p)}function Yn(e){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(e!==p)return;let n=Re(q,H);de(n?Number.MAX_SAFE_INTEGER:x,!n,n),X("fontsSettled",{epoch:e})}).catch(()=>{})}function Xn(e,a){e.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let c=()=>{if(a!==p)return;let u=Re(q,H);de(u?Number.MAX_SAFE_INTEGER:x,!1,u)};o.addEventListener("load",c,{once:!0}),o.addEventListener("error",c,{once:!0})})}function de(e,a=!1,n=!1,r){let o=performance.now(),{vw:c,vh:u}=W(),f=K(),h=Nn();h.style.display="none";let b=1,g=0,E=[],L=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=Z!==1?qt(f.scrollWidth,c,Z):Math.max(c,document.documentElement.scrollWidth,f.scrollWidth);b=Gt(F,c),E=[];let O=n?Math.max(0,b-1):e??x;if(e===void 0&&!n&&r&&r.isConnected){let $=qe(r),_=Math.max(0,$.left+(window.scrollX||0));O=Math.floor((_+2)/c)}g=ae(O,b),h.style.display="block",h.style.left=`${Ut(b,c)}px`,window.scrollTo({left:g*c,top:0,behavior:"auto"})}else{let F=Math.max(u,document.documentElement.scrollHeight,f.scrollHeight);if(E=[],b=Math.max(1,Math.ceil(F/u)),n){let O=Math.max(0,F-u);window.scrollTo({top:O,left:0,behavior:"auto"}),g=Math.max(0,b-1)}else if(typeof e=="number"&&e>0){let O=ae(e,b),$=Math.max(0,F-u),_=O>=b-1?$:O*u;window.scrollTo({top:_,left:0,behavior:"auto"}),g=O}else g=ae(Math.round((window.scrollY||0)/u),b)}let M=`${l}:${b}:${Math.round(c*100)}x${Math.round(u*100)}:${E.length}:${E[E.length-1]??0}`;if(a&&M===G&&!n)return;G=M,d+=1,m=b,x=g;let k=Math.round((performance.now()-o)*100)/100,R=f.querySelector("p")||f,B=window.getComputedStyle(R);X("layout",{mode:l,layoutVersion:d,pageCount:m,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:k,layoutCacheHit:L,computedSample:{fontSizePx:Number.parseFloat(B.fontSize||"18")||18,lineHeightPx:Number.parseFloat(B.lineHeight||"27")||27,fontWeight:Number.parseInt(B.fontWeight||"400",10)||400}}),ne()}function Ce(e){let a=[],n=e,r=K();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,c=o.parentNode.children,u=0;for(let f=0;f<c.length;f++)if(c[f]===o){u=f;break}a.unshift(`${o.tagName.toLowerCase()}[${u}]`)}n=n.parentNode}return a.join("/")||"root"}let Kn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Jn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function De(e,a,n){let r=e.querySelectorAll(Kn),o=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(n*.4,Y+4)),u=Math.max(4,Math.min(a*.4,U+4));for(let f=0;f<r.length;f++){let h=r[f],b=h.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&h.querySelector(Jn))continue;let g=h.getBoundingClientRect();if(!(g.width<=0||g.height<=0)){if(o){if(g.right>u&&g.left<a-4&&g.bottom>0&&g.top<n)return h}else if(g.bottom>c&&g.top<n-4)return h}}return null}function jn(){let e=K(),{vw:a,vh:n}=W(),r=Math.min(a-24,Math.max(48,U+16)),o=Math.min(n-24,Y+28),c="",u="root",f,h=De(e,a,n);if(h)u=Ce(h),h.id&&(f=h.id),c=(h.textContent||"").trim();else{let M=document.elementFromPoint(r,o);M&&M!==e&&e.contains(M)&&(u=Ce(M),M.id&&(f=M.id),c=(M.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),g=b.slice(0,64),E=b.slice(64,96),L=m<=1?0:Math.min(1,Math.max(0,x/(m-1)));if(l==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-n);L=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:u,elementId:f,textOffset:0,quotePrefix:"",quoteExact:g,quoteSuffix:E,chapterProgress:L}}function ne(){A=jn();let{vw:e,vh:a}=W();X("location",{anchor:A,progressInChapter:A.chapterProgress,pageHint:{index:x,pageCount:m,layoutVersion:d,viewportWidth:Math.round(e),viewportHeight:Math.round(a)}})}function ze(e){let{vw:a,vh:n}=W();if(x=ae(e,m),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*a,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=x>=m-1?r:x*n;window.scrollTo({top:o,left:0,behavior:"auto"})}ne()}function Zn(e){if(!e||e==="root")return null;let a=K(),n=e.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let c=Number.parseInt(o[2],10),u=a.children[c];if(!u)return null;a=u}return a}function Ve(e){let a=(e||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let f=document.getElementById(r);if(f)return f}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let f=0;f<u.length;f++){let h=u[f],b=h.getAttribute("id");if(b&&b.toLowerCase()===c)return h;let g=h.getAttribute("name");if(g&&g.toLowerCase()===c)return h}return null}function qe(e){let a=e.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=e.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=e.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function ge(e,a="center",n){let{vw:r,vh:o}=W();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=qe(e),u=Math.max(0,c.left+(window.scrollX||0)),f=ae(Math.floor((u+2)/r),m);ze(f)}else if(a==="start"){let c=Math.max(0,document.documentElement.scrollHeight-o),u=qe(e).top,f=typeof n=="number"&&Number.isFinite(n)?n:Math.max(0,Y),h=Xt({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:f,maxScrollY:c});window.scrollTo({top:h,left:0,behavior:"auto"}),ne()}else e.scrollIntoView({behavior:"auto",block:"center"}),ne()}function Qn(e){let a=e.align==="start"?"start":"center",n=(e.fragment?Ve(e.fragment):null)||(e.elementId?Ve(e.elementId):null)||(e.elementPath?Zn(e.elementPath):null);if(!n){if(v=null,N=null,typeof e.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:o}=W(),c=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:Math.round(e.chapterProgress*c),left:0,behavior:"auto"}),ne()}else m>1&&ze(Math.round(e.chapterProgress*(m-1)));return}let r=a==="start"&&v&&v===n&&typeof N=="number"&&Number.isFinite(N)?N:void 0;v=null,N=null,ge(n,a,r)}function Ge(e){try{let a=typeof e.data=="string"?JSON.parse(e.data):e.data;if(!a||typeof a!="object"||Yt(s,a.sessionId))return;switch(a.type){case"applyStyle":{q=!!a.payload?.scrollToEnd,H=!1;let n=a.payload?.targetPage==null&&!q,{vw:r,vh:o}=W(),c=K(),u=l==="VERTICAL_SCROLL",f=u&&window.scrollY||0,h=u?Math.max(0,document.documentElement.scrollHeight-o):0,b=n?De(c,r,o):null,g=b&&u&&f>0?b.getBoundingClientRect().top:void 0;xt(a.payload||{});let E=l==="VERTICAL_SCROLL";if(n&&b&&b.isConnected&&E&&u&&f>0){let{vh:L}=W(),M=Math.max(0,document.documentElement.scrollHeight-L),k=g!==void 0?b.getBoundingClientRect().top-g:void 0,R=rt({oldScrollY:f,oldMaxScroll:h,newMaxScroll:M,anchorDeltaPx:k});window.scrollTo({top:R,left:0,behavior:"auto"}),v=b,N=g??null}else n&&b&&b.isConnected?(v=b,N=null):(v=null,N=null);de(a.payload?.targetPage,!1,q,n?b:null);break}case"measure":de(a.payload?.targetPage);break;case"goToPage":q=!1,ze(Number(a.payload?.index??0));break;case"goToEnd":{q=!0,H=!1;let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,m-1),ne();break}case"goToAnchor":Qn(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),X("selection",{active:!1,text:""});break}case"chapterEnter":{let n=K(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=gn(l,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{X("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ge),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ge):window.BookFlowBridge.onmessage=Ge);let yt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',le=null;document.addEventListener("click",e=>{let a=e.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let M=n.getAttribute("data-bf-ann");if(M){X("annotationTapped",{id:M});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",c=wn(o,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,f=(r.textContent||"").trim(),h=Ve(c),b=!!r.closest(yt),g=!!(h&&!h.closest(yt));if(En(u,f,c,b,g)){e.preventDefault(),e.stopPropagation(),h?ge(h):le&&le.isConnected&&ge(le);return}if(Mn(u,f,c)&&h&&!b){e.preventDefault(),e.stopPropagation(),le=r;let M=h.closest("aside, li, p, div")||h,k=Pe(M,!1).slice(0,1600)||(M.textContent||"").trim().slice(0,1600),{vw:R,vh:B}=W(),F=ot(r.getBoundingClientRect(),R,B);X("footnoteTapped",{href:o,label:f||"Footnote",inlineHtml:k,bounds:F});return}h?(e.preventDefault(),e.stopPropagation(),ge(h)):b&&le&&le.isConnected&&(e.preventDefault(),e.stopPropagation(),ge(le))}),window.addEventListener("touchstart",()=>{H=!0,q=!1,v=null,N=null},{passive:!0});let Se=null;window.addEventListener("scroll",()=>{Se!==null&&window.clearTimeout(Se),Se=window.setTimeout(()=>{Se=null;let{vw:e,vh:a}=W();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let n=ae(Math.round((window.scrollX||0)/e),m),r=n*e;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==x&&(x=n,ne())}else if(l==="VERTICAL_SCROLL"){let n=ae(Math.round((window.scrollY||0)/a),m);n!==x&&(x=n),ne()}},120)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,I=null;let{vw:e,vh:a}=W(),n=K(),r=l==="VERTICAL_SCROLL",o=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-a):0,u=r&&o>0?De(n,e,a):null,f=u?u.getBoundingClientRect().top:void 0;if(Q&&xt(Q),r&&o>0){let{vh:h}=W(),b=Math.max(0,document.documentElement.scrollHeight-h),g=u&&u.isConnected&&f!==void 0?u.getBoundingClientRect().top-f:void 0,E=rt({oldScrollY:o,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:g});window.scrollTo({top:E,left:0,behavior:"auto"})}de(r?void 0:x,!0)},80)},{passive:!0});let Ue=null;document.addEventListener("selectionchange",()=>{Ue!==null&&window.clearTimeout(Ue),Ue=window.setTimeout(()=>{let e=window.getSelection(),a=e?e.toString().trim():"";if(!a||!e||e.rangeCount===0){X("selection",{active:!1,text:""});return}let n=e.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:c}=W(),u=ot(r,o,c),f=K(),h=_n(f,n.commonAncestorContainer),b=null;if(h){let g=Ee.get(h),E=g?g.origText:Pe(h,!0),L=Pe(h,!1),M=g?g.elementPath:Ce(h);(E||L)&&(b={elementPath:M,originalText:E.slice(0,16e3),currentText:L.slice(0,16e3)})}X("selection",{active:!0,text:a.slice(0,1200),rect:u,paragraph:b})},90)});async function Et(){K();let e=document.fonts;e&&e.ready&&e.status==="loading"&&await Promise.race([e.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),pt(),X("ready",{schema:i})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Et()},{once:!0}):Et()})();})();
