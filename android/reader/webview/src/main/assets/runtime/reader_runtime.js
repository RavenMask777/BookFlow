(()=>{function Vt(e){let a=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,s=Math.max(120,Math.round(a*1e3)/1e3),l=Math.max(0,Math.floor(e.marginLeftPx)),u=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&s>=700){let x=Math.max(16,l+u),m=Math.max(120,Math.round((s-l-u-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:m,columnGapPx:x,contentMaxWidthPx:m}}let p=Math.max(120,Math.round((s-l-u)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:p,columnGapPx:l+u,contentMaxWidthPx:p}}function qt(e){let a=Number.isFinite(e.condensePercent)?Number(e.condensePercent):100,s=Math.min(125,Math.max(75,Math.round(a/5)*5)),l=s/100,u=1/l,p=s!==100,x=e.columnWidthPx+e.marginLeftPx+e.marginRightPx,m=Number.isFinite(e.viewportWidthPx)&&Number(e.viewportWidthPx)>0?Number(e.viewportWidthPx):x,y=p?Math.round(e.columnWidthPx*u*1e3)/1e3:e.columnWidthPx,w=p?Math.round(e.columnGapPx*u*1e3)/1e3:e.columnGapPx,P=p?Math.round(m*u*1e3)/1e3:m,C=p&&l<1?`${(l*100).toFixed(4)}%`:"100%";return{active:p,condensePercent:s,scale:l,invScale:u,wrapperWidthPct:p?Math.round(100/l*1e4)/1e4:100,layoutContainerWidthPx:P,layoutPaddingLeftPx:p?Math.round(e.marginLeftPx*u*1e3)/1e3:e.marginLeftPx,layoutPaddingRightPx:p?Math.round(e.marginRightPx*u*1e3)/1e3:e.marginRightPx,layoutColumnWidthPx:y,layoutColumnGapPx:w,mediaMaxWidthCss:C}}function Gt(e,a,s){let l=Math.max(1,Number.isFinite(a)?a:1),u=Number.isFinite(s)&&s>0?s:1,p=Number.isFinite(e)?e:l;return Math.max(l,Math.ceil(p*u))}function Ut(e,a){let s=Math.max(1,a),u=(Math.max(s,e)-2)/s;return Math.max(1,Math.ceil(u))}function Yt(e,a){let s=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),l=Math.max(1,Number.isFinite(a)?a:360);return Math.max(0,Math.round((s*l-1)*1e3)/1e3)}function Re(e,a){return!!(e&&!a)}function ae(e,a){if(!Number.isFinite(e))return 0;let s=Math.max(0,a-1);return Math.min(s,Math.max(0,Math.round(e)))}function Xt(e,a){return!e||!a?!0:e!==a}function ot(e,a,s){let l=Math.max(1,a),u=Math.max(1,s),p=P=>Number.isFinite(P)?Math.min(1,Math.max(0,P)):0,x=p(e.left/l),m=Math.max(x,p(e.right/l)),y=p(e.top/u),w=Math.max(y,p(e.bottom/u));return{left:x,top:y,right:m,bottom:w}}function rt(e){let a=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(a===0)return 0;let s=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(s===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let p=s+e.anchorDeltaPx;return Math.min(a,Math.max(0,Math.round(p)))}let l=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),u=Math.min(1,Math.max(0,s/l));return Math.min(a,Math.max(0,Math.round(u*a)))}function Kt(e){let a=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(a===0)return 0;let s=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,l=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,u=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(a,Math.max(0,Math.round(s+(l-u))))}function ko(e,a,s){if(a<4||s<4||e.length<a*s*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,u=0,p=0,x=0,m=0,y=Math.max(1,Math.floor(a/64)),w=Math.max(1,Math.floor(s/64)),P=Math.max(2,Math.floor(a*.04)),C=Math.max(2,Math.floor(s*.04));for(let W=0;W<s;W+=w)for(let U=0;U<a;U+=y){let Y=(W*a+U)*4,ie=e[Y],Z=e[Y+1],Q=e[Y+2];if(e[Y+3]<20)continue;let D=Math.max(ie,Z,Q),ee=Math.min(ie,Z,Q),T=D===0?0:(D-ee)/D,B=.2126*ie+.7152*Z+.0722*Q;m++,T>.22&&B>45&&B<225&&x++,(U<P||U>=a-P||W<C||W>=s-C)&&(l++,B>=218&&(T<=.16||D-ee<=16)?u++:B<=36&&(T<=.25||D-ee<=18)&&p++)}if(l===0||m===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let A=u/l,N=p/l,S=x/m,L=A>=.78&&S<.35,q=N>=.78&&S<.35;return{isTextLikeLightBg:L,isTextLikeDarkBg:q,borderWhiteRatio:A,borderDarkRatio:N}}function Ro(e){return e.isTextLikeLightBg}function Ao(e,a){let s=new Uint8ClampedArray(e.length);for(let l=0;l<e.length;l+=4){let u=e[l],p=e[l+1],x=e[l+2],m=e[l+3];if(m===0){s[l]=0,s[l+1]=0,s[l+2]=0,s[l+3]=0;continue}let y=Math.max(u,p,x),w=Math.min(u,p,x),P=y-w,C=.2126*u+.7152*p+.0722*x,A=Math.max(255-u,255-p,255-x),N=m;if(a.transparentBg){if(A<=22&&P<=22)N=0;else if(A<85&&P<40){let S=(A-22)/63;N=Math.round(m*Math.min(1,Math.max(0,S)))}}if(a.targetDarkBg&&N>0)if(P<32){let S=Math.min(1,Math.max(0,(235-C)/215)),L=Math.round(135+S*106);u=L,p=L+2,x=Math.min(255,L+6)}else C<90&&(u=Math.min(255,Math.round(u*1.28+18)),p=Math.min(255,Math.round(p*1.28)),x=Math.min(255,Math.round(x*1.28)));s[l]=u,s[l+1]=p,s[l+2]=x,s[l+3]=N}return s}var No=24,Jt=12*1024*1024,J=new Map,ge=0;function jt(e){if(e.startsWith("blob:")&&typeof URL<"u"&&typeof URL.revokeObjectURL=="function")try{URL.revokeObjectURL(e)}catch{}}function Fo(e,a){let s=J.get(e);if(s!==void 0&&(ge=Math.max(0,ge-s.length),s!==a&&jt(s),J.delete(e)),!(a.length>Jt)){for(;J.size>=No||ge+a.length>Jt&&J.size>0;){let l=J.keys().next().value;if(l===void 0)break;let u=J.get(l)||"";J.delete(l),jt(u),ge=Math.max(0,ge-u.length)}J.set(e,a),ge+=a.length}}function Io(e){let a=2166136261;for(let s=0;s<e.length;s++)a^=e.charCodeAt(s),a=Math.imul(a,16777619);return(a>>>0).toString(36)}function Bo(e,a){return`${a.isDarkTheme?"D":"L"}_${a.transparentImageBackground?"T":"0"}_${a.invertImageInDarkMode?"I":"0"}_${Io(e)}_${e.length}`}function Zt(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}function Oo(e){return typeof e.toBlob=="function"&&typeof URL<"u"&&typeof URL.createObjectURL=="function"?new Promise(a=>{e.toBlob(s=>{a(s?URL.createObjectURL(s):e.toDataURL("image/png"))},"image/png")}):Promise.resolve(e.toDataURL("image/png"))}async function $o(e,a){if(!e||!a.transparentImageBackground&&!(a.isDarkTheme&&a.invertImageInDarkMode))return{src:e,mode:"original"};if(Zt(e))return{src:e,mode:"original"};if(!a.transparentImageBackground)return{src:e,mode:a.isDarkTheme&&a.invertImageInDarkMode?"css-invert":"original"};let s=Bo(e,a),l=J.get(s);if(l!==void 0)return J.delete(s),J.set(s,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let u=await new Promise((N,S)=>{let L=new Image;/^https?:/i.test(e)&&(L.crossOrigin="anonymous"),L.onload=()=>N(L),L.onerror=()=>S(new Error("Image load error")),L.src=e}),p=u.naturalWidth,x=u.naturalHeight;if(p<8||x<8||p>2400||x>2400||p*x>4e6)return{src:e,mode:"original"};let m=Math.min(p,64),y=Math.min(x,64),w=document.createElement("canvas");w.width=m,w.height=y;let P=w.getContext("2d",{willReadFrequently:!0});if(!P)return{src:e,mode:"original"};P.drawImage(u,0,0,m,y);let C=P.getImageData(0,0,m,y),A=ko(C.data,m,y);if(Ro(A)){let N=document.createElement("canvas");N.width=p,N.height=x;let S=N.getContext("2d",{willReadFrequently:!0});if(!S)return{src:e,mode:"original"};S.drawImage(u,0,0);let L=S.getImageData(0,0,p,x),q=Ao(L.data,{targetDarkBg:a.isDarkTheme,transparentBg:!0,sourceBgMode:"light"});L.data.set(q),S.putImageData(L,0,0);let W=await Oo(N);return Fo(s,W),{src:W,mode:"transparent-text"}}return a.isDarkTheme&&a.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Ae=0;function Qt(e,a,s){Ae+=1;let l=Ae,u=Array.from(e.querySelectorAll("img"));if(u.length===0)return;let p=a.transparentImageBackground||a.isDarkTheme&&a.invertImageInDarkMode,x=0;for(let m of u){if(m.hasAttribute("decoding")||(m.decoding="async"),m.getAttribute("data-bf-cover")==="true"||m.closest(".bf-cover-page")){m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let y=m.getAttribute("data-bf-orig-src")||m.getAttribute("src")||"";if(!y)continue;if(m.hasAttribute("data-bf-orig-src")||m.setAttribute("data-bf-orig-src",y),!p||Zt(y)){m.getAttribute("src")!==y&&m.setAttribute("src",y),m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let w=m.dataset.bfResolvedUrl||m.currentSrc||m.src||y;w&&!w.startsWith("data:image/png")&&!w.startsWith("blob:")&&(m.dataset.bfResolvedUrl=w);let P=m.dataset.bfResolvedUrl||y;x+=1,$o(P,a).then(C=>{l!==Ae||!e.contains(m)||(C.mode==="transparent-text"?(m.removeAttribute("data-bf-invert"),m.setAttribute("data-bf-processed","transparent"),m.setAttribute("src",C.src)):C.mode==="css-invert"?(m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y),m.setAttribute("data-bf-invert","true")):(m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y)))}).finally(()=>{x-=1,x===0&&l===Ae&&s&&s()})}}function _o(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Ho=/[\p{L}\p{N}_]/u;function Ne(e){return!!e&&Ho.test(e)}function en(e){return!Array.isArray(e)||e.length===0?[]:e.map((s,l)=>({rule:s,index:l})).filter(({rule:s})=>!!(s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0)).sort((s,l)=>{let u=l.rule.originalTerm.length-s.rule.originalTerm.length;return u!==0?u:s.index-l.index}).map(({rule:s})=>({rule:s,wholeWord:s.wholeWord!==!1,startsWord:Ne(s.originalTerm[0]),endsWord:Ne(s.originalTerm[s.originalTerm.length-1]),regex:new RegExp(_o(s.originalTerm),s.caseSensitive?"g":"gi")}))}function tn(e,a){if(!e||a.length===0)return[{text:e,ruleId:null,originalText:null}];let s=new Array(a.length);for(let p=0;p<a.length;p++)s[p]={start:-1,end:-1,matchedText:""};let l=[],u=0;for(;u<e.length;){let p=-1,x=-1,m=null,y="";for(let w=0;w<a.length;w++){let P=s[w];if(P.start===-2)continue;let C=a[w];if(P.start<u){C.regex.lastIndex=u;let A=C.regex.exec(e),N=!1;for(;A;){let S=A.index,L=S+A[0].length;if(C.wholeWord){let q=!C.startsWord||S===0||!Ne(e[S-1]),W=!C.endsWord||L>=e.length||!Ne(e[L]);if(!q||!W){C.regex.lastIndex=S+1,A=C.regex.exec(e);continue}}P.start=S,P.end=L,P.matchedText=A[0],N=!0;break}if(!N){P.start=-2;continue}}(p===-1||P.start<p||P.start===p&&P.end-P.start>x-p)&&(p=P.start,x=P.end,m=C.rule,y=P.matchedText)}if(m===null||p===-1){if(u===0)return[{text:e,ruleId:null,originalText:null}];l.push({text:e.slice(u),ruleId:null,originalText:null});break}p>u&&l.push({text:e.slice(u,p),ruleId:null,originalText:null}),l.push({text:m.replacementTerm??"",ruleId:m.id,originalText:y}),u=Math.max(x,p+1)}return l.length>0?l:[{text:e,ruleId:null,originalText:null}]}function st(e,a,s=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),p=Math.max(.7,Math.min(2,Number.isFinite(a)?a:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),m=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(x-m)>.03?x/m:1;return Math.round(u*p*y*10)/10}function nn(e,a){return e?`#bf-reader-content { text-shadow: ${a?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function on(e){return e?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var Wo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function rn(e){if(!e)return null;let a=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let s of Wo)if(s.pattern.test(a))return s.weights;return null}function an(e,a){let s=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!a||a.length===0)return s;let l=a[0],u=Math.abs(s-l);for(let p=1;p<a.length;p++){let x=a[p],m=Math.abs(s-x);(m<u||m===u&&x<l)&&(l=x,u=m)}return l}function sn(e){if(!e)return!1;let a=/text-shadow\s*:\s*([^;!}]+)/gi,s=a.exec(e);for(;s;){let l=s[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;s=a.exec(e)}return!1}function it(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Do=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function ln(e,a,s){if(s)return!1;let l=it(e),u=it(a);return l==="epub-default"?!0:u==="epub-default"?l==="left":l===u}function cn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function at(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function zo(e){let a=String(e||"").replace(/\s+/g," ").trim();if(!a||/[{};<>]/.test(a)||a.startsWith("@"))return null;let s=a.toLowerCase();if(s==="html"||s===":root")return null;if(s==="body"||s==="html body")return"html body #bf-reader-content";if(a.includes("#bf-reader-content"))return a;let l=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,x,m,y]=l;return y?`${x} ${m} #bf-reader-content ${y.trim()}`:`${x} ${m} #bf-reader-content`}let u=a.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(u){let[,x,m]=u;return m?`html ${x} #bf-reader-content ${m.trim()}`:`html ${x} #bf-reader-content`}let p=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(p){let[,x,m]=p;return m?`${x} body #bf-reader-content ${m.trim()}`:`${x} body #bf-reader-content`}return`html body #bf-reader-content ${a}`}function dn(e,a,s){if(!Array.isArray(e)||e.length===0)return"";let l=at(s),u=[],p=new Set;for(let w of e){if(!w||!Array.isArray(w.selectors)||w.selectors.length===0)continue;let P="";if(w.mode==="keep"){if(a||w.isBodyRole)continue;P=at(w.originalFontFamilyCss)}else w.mode==="body"?P=a?l:"var(--bf-font-family)":w.mode==="replace"&&(P=at(w.fontFamilyCss));if(!P)continue;let C=new Set,A=[];for(let N of w.selectors){let S=zo(N);S&&!C.has(S)&&(C.add(S),A.push(S),w.isBodyRole||p.add(S.toLowerCase()))}A.length!==0&&u.push({rule:w,scoped:A,targetValue:P})}let x=[],m=[];for(let w of u){let P=w.rule.isBodyRole?w.scoped.filter(A=>!p.has(A.toLowerCase())):w.scoped;if(P.length===0)continue;let C=`${P.join(`,
      `)} {
        font-family: ${w.targetValue} !important;
      }`;w.rule.isBodyRole?x.push(C):m.push(C)}let y=[...x,...m];return y.length===0?"":`
      ${y.join(`
      `)}`}function un(e){let a=e?"auto":"none",s=Do;return`
      html body #bf-reader-content p${s},
      html body #bf-reader-content li${s},
      html body #bf-reader-content dd${s},
      html body #bf-reader-content blockquote${s},
      html body #bf-reader-content [data-bf-align-body="1"]${s} {
        hyphens: ${a} !important;
        -webkit-hyphens: ${a} !important;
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
      }`}function ye(e){if(e.length===0)return 0;let a=[...e].sort((u,p)=>u.value-p.value),s=a.reduce((u,p)=>u+Math.max(1,p.weight),0),l=0;for(let u of a)if(l+=Math.max(1,u.weight),l>=s/2)return u.value;return a[a.length-1].value}function mn(e,a=1,s=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),u=e.reduce((T,B)=>T+Math.max(0,B.chars),0);if(e.length===0||u<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:s,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let p=e.filter(T=>Number.isFinite(T.fontSizePx)&&T.fontSizePx>0).map(T=>({value:T.fontSizePx/l,weight:Math.max(1,T.chars)})),x=p.length>0?ye(p):18,m=Math.max(10,Math.min(36,Math.round(x))),y=e.filter(T=>Number.isFinite(T.fontWeight)&&T.fontWeight>0).map(T=>({value:T.fontWeight,weight:Math.max(1,T.chars)})),w=y.length>0?ye(y):400,P=Math.max(300,Math.min(800,Math.round(w/100)*100)),C=0,A=0,N=0,S={},L=[],q=[],W=[];for(let T of e){let B=Math.max(1,T.chars);T.isItalic&&(C+=B),T.isUnderline&&(A+=B),T.hyphenAuto&&(N+=B);let ce=it(T.textAlign);S[ce]=(S[ce]??0)+B;let de=Math.max(8,T.fontSizePx);T.lineHeightPx!==null&&Number.isFinite(T.lineHeightPx)&&T.lineHeightPx>0?L.push({value:T.lineHeightPx/de,weight:B}):L.push({value:1.5,weight:B}),Number.isFinite(T.marginBottomPx)&&T.marginBottomPx>=0&&q.push({value:T.marginBottomPx/de,weight:B}),Number.isFinite(T.letterSpacingPx)&&W.push({value:T.letterSpacingPx/de,weight:B})}let U=L.length>0?ye(L):1.7,Y=Math.max(1.1,Math.min(2.6,Math.round(U*20)/20)),ie=q.length>0?ye(q):1.15,Z=Math.max(0,Math.min(2.2,Math.round(ie*20)/20)),Q=W.length>0?ye(W):0,G=Math.max(-.04,Math.min(.24,Math.round(Q*100)/100)),D="epub-default",ee=0;for(let[T,B]of Object.entries(S))B>ee&&(D=T,ee=B);return{hasProse:!0,fontSizePx:m,fontWeight:P,fontItalic:C>u*.6,fontUnderline:A>u*.6,textShadow:s,lineHeight:Y,paragraphSpacingEm:Z,letterSpacingEm:G,textAlign:D,hyphenation:N>u*.5}}var lt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${lt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Vo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,qo=new Set(["p","li","dd","dt","td","blockquote","div"]);function fn(e,a,s=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(a)?a:18)),p=st(u,1,s,l),x=Number.isFinite(e)?e:p;return Math.round((x-p)*10)/10}function Be(e,a,s=1,l=1,u=8,p=96){let x=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),m=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),w=Math.abs(m-y)>.03?m/y:1,P=Number.isFinite(a)?a:0,C=Math.max(u,Math.min(p,x*w+P));return Math.round(C*10)/10}function gn(e,a){let s=(e.tagName||"").toLowerCase();if(!qo.has(s)||s==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&Vo.test(e.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(a)?a:18));return!(e.origCssPx>=l+1.25||e.origCssPx<=l-1.25&&e.textLength<240)}function hn(e){return e?`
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
      }`:""}function pn(e,a,s){return`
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
        ${a}
        ${s?"text-decoration: underline !important;":""}
      }`}function bn(e,a){return e==="VERTICAL_SCROLL"?a?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":a?"bfChapterEnterNext":"bfChapterEnterPrev"}function Fe(e){return(e||"").replace(/\s+/g," ").trim()}function xn(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function yn(e,a,s,l,u){let p=Fe(s);if(!p||!Array.isArray(e)||e.length===0)return null;let x=null,m=null;for(let y of e)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Fe(y.originalText)===p){if(y.elementPath&&y.elementPath!=="root"&&a&&y.elementPath===a)return y;!x&&typeof u=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===u?x=y:!m&&typeof y.occurrenceIndex!="number"&&(m=y)}return x||m}var Go=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,En=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,Mn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Uo=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function wn(e,a,s,l,u){if((e||"").toLowerCase().includes("backlink"))return!0;let x=(a||"").trim();return x.length>0&&En.test(x)||s&&Mn.test(s)?!0:!!(l&&u)}function Pn(e,a,s){let l=(e||"").toLowerCase();if(l.includes("backlink"))return!1;let u=(a||"").trim();return u.length>0&&En.test(u)||s&&Mn.test(s)?!1:l.includes("noteref")||l.includes("footnote")||u.length>0&&u.length<=6&&Go.test(u)?!0:Uo.test(s||"")}function Cn(e){let a=(e||"").toLowerCase();return!a||a.includes("backlink")?!1:/(?:^|\s)(?:noteref|doc-noteref)(?:\s|$)/.test(a)}function Sn(e,a=""){let s=(e||"").trim();if(!s)return null;let l=s.indexOf("#");if(l<0)return null;let u=s.slice(l+1).trim();if(!u)return null;let p=s.slice(0,l).trim();if(!p)return u;if(/^[a-z][a-z0-9+.-]*:/i.test(p))return null;let x=w=>{try{return decodeURIComponent(w)}catch{return w}},m=x(p).replace(/\\/g,"/").replace(/^\.\//,""),y=x(a).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+m.toLowerCase())||y.toLowerCase()===m.toLowerCase())return u;if(!m.includes("/")){let w=y.split("/").pop()||"";if(w&&w.toLowerCase()===m.toLowerCase())return u}return null}var Yo=new Set(["small","sup","sub","font"]);function Tn(e,a,s,l){let u=(e||"").toLowerCase();return!Yo.has(u)||l?!1:u==="sup"||u==="sub"?s>=60||a>=2&&s>=25:a>=3&&s>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let a=1,s=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",u=0,p=0,x=0,m=1,y=null,w=null,P=null,C=null,A=null,N=null,S=null,L=null,q="",W=24,U=24,Y=24,ie=24,Z=1,Q=null,G=!1,D=!1,ee="",T=null,B=null,ce="",de="[]",ct="[]",dt="[]",ut="false:false",Oe="false:false:false",mt=!1,$e=!0,se=18,ft=null,gt=null,Ee=new WeakMap,_e=[],Me=new WeakMap,we=[];function z(){let t=window.visualViewport,i=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(i?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(i?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,r)}}function X(t,i){try{let o=JSON.stringify({schema:a,sessionId:s,type:t,payload:i});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function He(){if(we.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(i=>{let o=i;o.tagName.toLowerCase()==="style"&&we.push({el:o,text:o.textContent||""})})}function ht(){try{let t=document.body||document.documentElement;if(!t)return 1;let i=document.createElement("span");i.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),i.textContent="M",t.appendChild(i);let o=Number.parseFloat(window.getComputedStyle(i).fontSize||"100");t.removeChild(i);let r=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let vn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Ln=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),kn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function Rn(t,i){let o=[],r=t,n=0;for(;r&&r!==i&&n<3;){typeof r.className=="string"&&r.className&&o.push(r.className),r.id&&o.push(r.id);let c=r.getAttribute("role");c&&o.push(c);let d=r.getAttribute("epub:type");d&&o.push(d),r=r.parentElement,n+=1}return o.join(" ")}function An(){for(let t of _e)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function Nn(t,i,o,r){let n=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),c=[],d=new WeakMap,g=t.querySelectorAll(vn),h=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let b=0;b<g.length;b++){let f=g[b];if(f.hasAttribute("data-bf-glossary")||f.hasAttribute("data-bf-ann")||f.hasAttribute("data-bf-bionic")||f.hasAttribute("data-bf-firstword")||f.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let E=f.tagName.toLowerCase(),k=window.getComputedStyle(f),M=Number.parseFloat(k.fontSize||"");if(!Number.isFinite(M)||M<1)continue;let v=Math.round(M/n*100)/100,R=f.style.getPropertyValue("font-size"),O=f.style.getPropertyPriority("font-size"),F=!!R;if(Ln.has(E)){let I=!f.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!f.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(E==="p"||E==="li"||E==="dd"||E==="blockquote"||E==="div"&&I)&&ln(k.textAlign,h,!1)?f.setAttribute("data-bf-align-body","1"):f.removeAttribute("data-bf-align-body");let $=(f.textContent||"").replace(/\s+/g," ").trim().length,_=Rn(f,t),V=gn({tagName:E,origCssPx:v,textLength:$,hasExplicitInlineFontSize:F,semanticHints:_,isLeafBlock:I},o),j=!V&&v<o?8:9;d.set(f,v),c.push({el:f,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:V,minPx:j})}else{let I=o,$=f.parentElement;for(;$&&$!==t;){let ve=d.get($);if(ve!==void 0){I=ve;break}$=$.parentElement}let _=`${typeof f.className=="string"?f.className:""} ${f.id||""} ${f.getAttribute("role")||""} ${f.getAttribute("epub:type")||""}`,V=kn.test(_),j=E==="small"||E==="sub"||E==="sup";if(!j&&!F&&!V&&Math.abs(v-I)<.75)continue;let oe=v<o||j?8:9;d.set(f,v),c.push({el:f,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:!1,minPx:oe})}}_e=c,ft=r}function Fn(t,i,o,r){let n=fn(t,se,i,o),c=r&&Math.abs(n)<.05;for(let d of _e){if(!d.el.isConnected)continue;if(c){if(d.isUnifiedProse&&Math.abs(d.origCssPx-se)>=.4){let b=Be(se,0,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else if(!d.isUnifiedProse&&$e&&(d.tagName==="p"||d.tagName==="li"||d.tagName==="dd"||d.tagName==="dt"||d.tagName==="td"||d.tagName==="blockquote"||d.tagName==="div")&&Math.abs(d.origCssPx-se)>=.5){let b=Be(d.origCssPx,0,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else d.el.hasAttribute("data-bf-fs-shifted")&&(d.origInlineFontSize?d.el.style.setProperty("font-size",d.origInlineFontSize,d.origInlinePriority||""):d.el.style.removeProperty("font-size"),d.el.removeAttribute("data-bf-fs-shifted"));continue}let g=d.isUnifiedProse?se:d.origCssPx,h=Be(g,n,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${h}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}}function pt(t=!0,i=!0){let o=K();He();let r=ht(),n=we.some(b=>sn(b.text));if(!n){let b=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),f=Math.min(40,b.length);for(let E=0;E<f;E++){let k=window.getComputedStyle(b[E]).textShadow;if(k&&k!=="none"){n=!0;break}}}let c=[],d=o.querySelectorAll("p, li, blockquote, dd");for(let b=0;b<d.length&&c.length<24;b++){let f=d[b];(f.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(f)}if(c.length<24){let b=o.querySelectorAll(`div${lt}`);for(let f=0;f<b.length&&c.length<24;f++){let E=b[f];if(E.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(E.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(E)}}let g=c.map(b=>{let f=window.getComputedStyle(b),E=(b.textContent||"").replace(/\s+/g," ").trim().length,k=Number.parseFloat(f.fontSize||"18")||18,M=Number.parseInt(f.fontWeight||"400",10)||400,v=f.fontStyle==="italic"||f.fontStyle==="oblique",O=(f.textDecorationLine||f.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(f.lineHeight||""),I=Number.isFinite(F)&&F>0?F:null,$=Number.parseFloat(f.marginBottom||"0")||0,_=Number.parseFloat(f.letterSpacing||"0"),V=Number.isFinite(_)?_:0,j=(f.hyphens||f.webkitHyphens||"").toLowerCase();return{chars:E,fontSizePx:k,fontWeight:M,isItalic:v,isUnderline:O,lineHeightPx:I,marginBottomPx:$,letterSpacingPx:V,textAlign:f.textAlign||"start",hyphenAuto:j==="auto"}}),h=mn(g,r,n);$e=h.hasProse,se=h.fontSizePx,Nn(o,r,se,i),t&&X("epubCss",{hasProse:h.hasProse,fontSizePx:h.fontSizePx,fontWeight:h.fontWeight,fontItalic:h.fontItalic,fontUnderline:h.fontUnderline,textShadow:h.textShadow,lineHeight:h.lineHeight,paragraphSpacingEm:h.paragraphSpacingEm,letterSpacingEm:h.letterSpacingEm,textAlign:h.textAlign,hyphenation:h.hyphenation,zoomScale:r})}function K(){if(C&&document.body.contains(C))return P=document.getElementById("bf-page-frame"),C;let t=document.getElementById("bf-reader-content");if(t)return C=t,t.classList.add("bookflow-reader-prose"),P=document.getElementById("bf-page-frame"),t;let i=document.createElement("div");i.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return i.appendChild(o),document.body.appendChild(i),P=i,C=o,In(o),He(),o}function In(t){let i=t.querySelectorAll("p, li, dd, dt, blockquote"),o=[];for(let n=0;n<i.length;n++){let c=i[n];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let d=(c.textContent||"").replace(/\s+/g," ").trim().length;if(d<12||c.children.length!==1)continue;let g=c.children[0],h=g.tagName.toLowerCase();if(h!=="small"&&h!=="sup"&&h!=="sub"&&h!=="font")continue;let b=(g.textContent||"").replace(/\s+/g," ").trim().length;b<Math.floor(d*.92)||o.push({el:g,tag:h,len:b})}let r=0;for(;r<o.length;){let n=o[r].tag,c=r+1,d=o[r].len;for(;c<o.length&&o[c].tag===n;)o[c].len>d&&(d=o[c].len),c++;if(Tn(n,c-r,d,!1))for(let g=r;g<c;g++){let h=o[g].el,b=h.parentNode;if(b){for(;h.firstChild;)b.insertBefore(h.firstChild,h);b.removeChild(h)}}r=c}}function Bn(){if(A&&A.parentNode===document.body)return A;let t=document.getElementById("bf-end-spacer");if(t)return A=t,t;let i=document.createElement("div");return i.id="bf-end-spacer",i.setAttribute("aria-hidden","true"),i.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(i),A=i,i}function On(){if(y&&y.parentNode)return y;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),y=t,t}function $n(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function te(t,i){let o=t.querySelectorAll(`span[${i}]`);o.length!==0&&(o.forEach(r=>{let n=r.parentNode;if(n){if(i==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){n.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)n.insertBefore(r.firstChild,r);n.removeChild(r)}}),t.normalize())}function bt(t,i){let o=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),n=r.nextNode();for(;n;){let c=n.parentElement;c&&n.nodeValue&&n.nodeValue.trim().length>0&&!c.closest(i)&&o.push(n),n=r.nextNode()}return o}function _n(t,i){if(te(t,"data-bf-glossary"),!i||i==="[]")return;let o=[];try{let c=JSON.parse(i);Array.isArray(c)&&(o=c)}catch{return}let r=en(o);if(r.length===0)return;let n=bt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of n){let d=c.nodeValue||"",g=tn(d,r);if(g.length===1&&g[0].ruleId===null)continue;let h=c.parentNode;if(!h)continue;let b=document.createDocumentFragment();for(let f of g)if(f.ruleId===null)f.text&&b.appendChild(document.createTextNode(f.text));else{let E=document.createElement("span");E.setAttribute("data-bf-glossary",f.ruleId),E.setAttribute("data-bf-orig",f.originalText??""),E.className="bf-glossary-term",E.textContent=f.text,b.appendChild(E)}h.replaceChild(b,c)}}let Hn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",We="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Pe(t,i){let o=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let n=r,c=n.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(i&&n.hasAttribute("data-bf-glossary"))return n.getAttribute("data-bf-orig")??(n.textContent||"");let d="";for(let g=0;g<n.childNodes.length;g++)d+=o(n.childNodes[g]);return d};return o(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Wn(t){let i=[],o=t.querySelectorAll(Hn);for(let r=0;r<o.length;r++){let n=o[r];n===t||n.closest("script, style, svg")||n.querySelector(We)||i.push(n)}return i}function Dn(t,i){let o=i;for(;o&&o!==t&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE){let r=o,n=r.tagName.toLowerCase();if((n==="p"||n==="blockquote"||n==="li"||n==="dd"||n==="dt"||/^h[1-6]$/.test(n))&&!r.querySelector(We)||n==="div"&&!r.querySelector(We))return r}o=o.parentNode}return null}function zn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(o=>{let r=o,n=Ee.get(r);n&&(r.innerHTML=n.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function Vn(t,i){if(zn(t),!i||i==="[]")return;let o=[];try{let g=JSON.parse(i);Array.isArray(g)&&(o=g)}catch{return}let r=o.filter(g=>!!(g&&g.enabled!==!1&&g.originalText));if(r.length===0)return;let n=Wn(t),c=new Set,d=new Map;for(let g of n){let h=Ee.get(g);if(!h){if(h={origHtml:g.innerHTML,origText:Pe(g,!0),elementPath:Ce(g)},!h.origText)continue;Ee.set(g,h)}let b=Fe(h.origText),f=d.get(b)??0;d.set(b,f+1);let E=yn(r,h.elementPath,h.origText,c,f);if(!E)continue;c.add(E.id);let k=xn(E.editedText),M=document.createDocumentFragment();k.split(`
`).forEach((R,O)=>{O>0&&M.appendChild(document.createElement("br")),R.length>0&&M.appendChild(document.createTextNode(R))}),g.textContent="",g.appendChild(M),g.setAttribute("data-bf-para-edit",E.id),g.classList.add("bf-para-edited")}}function qn(t,i){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${i})`;let r=parseInt(o.slice(0,2),16),n=parseInt(o.slice(2,4),16),c=parseInt(o.slice(4,6),16);return`rgba(${r}, ${n}, ${c}, ${i})`}function Gn(t,i){if(te(t,"data-bf-ann"),!i||i==="[]")return;let o=[];try{let n=JSON.parse(i);Array.isArray(n)&&(o=n)}catch{return}if(o.length===0)return;let r=bt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let n of o){let c=(n.quoteExact||"").trim();if(c)for(let d=0;d<r.length;d++){let g=r[d],h=g.nodeValue||"",b=h.indexOf(c);if(b===-1)continue;let f=g.parentNode;if(!f)break;let E=document.createDocumentFragment(),k=b>0?document.createTextNode(h.slice(0,b)):null;k&&E.appendChild(k);let M=document.createElement("span");M.setAttribute("data-bf-ann",n.id),M.className=`bf-ann bf-ann-${n.style||"fill"}`,n.style==="underline"?(M.style.borderBottom=`2px solid ${n.colorHex||"#F59E0B"}`,M.style.paddingBottom="1px"):n.style==="strike"?(M.style.textDecoration="line-through",M.style.textDecorationColor=n.colorHex||"#F59E0B",M.style.textDecorationThickness="2px"):n.style==="wavy"?(M.style.textDecoration="underline wavy",M.style.textDecorationColor=n.colorHex||"#F59E0B"):(M.style.backgroundColor=qn(n.colorHex||"#FACC15",.34),M.style.borderRadius="3px",M.style.padding="0 1px"),n.note&&n.note.trim().length>0&&M.setAttribute("data-bf-has-note","1"),M.textContent=h.slice(b,b+c.length),E.appendChild(M);let v=b+c.length<h.length?document.createTextNode(h.slice(b+c.length)):null;v&&E.appendChild(v),f.replaceChild(E,g);let R=[];k&&k.nodeValue&&k.nodeValue.trim().length>0&&R.push(k),v&&v.nodeValue&&v.nodeValue.trim().length>0&&R.push(v),r.splice(d,1,...R);break}}}function Un(t,i,o){if(te(t,"data-bf-bionic"),te(t,"data-bf-firstword"),!i&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(n=>{let c=document.createTreeWalker(n,NodeFilter.SHOW_TEXT),d=[],g=c.nextNode();for(;g;){let b=g.parentElement;b&&g.nodeValue&&g.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&d.push(g),g=c.nextNode()}let h=!1;for(let b of d){let f=b.nodeValue||"",E=b.parentNode;if(!E)continue;let k=f.split(/(\s+)/),M=document.createDocumentFragment(),v=!1;for(let R of k){if(!R||/^\s+$/.test(R)){M.appendChild(document.createTextNode(R));continue}let O=R.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!h&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(R)){h=!0,v=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=R,M.appendChild(F);continue}if(i&&O){v=!0;let F=O[1],I=O[2],$=O[3],_=I.length<=3?1:Math.ceil(I.length*.48);F&&M.appendChild(document.createTextNode(F));let V=document.createElement("span");V.setAttribute("data-bf-bionic","1"),V.style.fontWeight="700",V.textContent=I.slice(0,_),M.appendChild(V),M.appendChild(document.createTextNode(I.slice(_)+$));continue}M.appendChild(document.createTextNode(R))}v&&E.replaceChild(M,b)}})}function Yn(t){He();for(let o of we)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function Xn(t,i,o){t.querySelectorAll("[style]").forEach(n=>{let c=n;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(o)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(i){let g=(c.style.color||"").trim().toLowerCase();(g==="black"||g==="#000"||g==="#000000"||g.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let d=(c.style.fontSize||"").trim().toLowerCase();(d==="0"||d==="0px"||d==="0pt"||d==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function Kn(t,i){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let n=r;if(!(n.hasAttribute("data-bf-ann")||n.hasAttribute("data-bf-bionic")||n.hasAttribute("data-bf-firstword"))&&!n.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(i){let c=Me.get(n);c&&(c.margin?n.style.setProperty("margin",c.margin):(c.marginTop&&n.style.setProperty("margin-top",c.marginTop),c.marginBottom&&n.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&n.style.setProperty("line-height",c.lineHeight),Me.delete(n))}else{if(Me.has(n)||Me.set(n,{lineHeight:n.style.getPropertyValue("line-height"),marginTop:n.style.getPropertyValue("margin-top"),marginBottom:n.style.getPropertyValue("margin-bottom"),marginLeft:n.style.getPropertyValue("margin-left"),marginRight:n.style.getPropertyValue("margin-right"),margin:n.style.getPropertyValue("margin")}),n.style.removeProperty("line-height"),n.style.getPropertyValue("margin")){let c=n.style.getPropertyValue("margin-left"),d=n.style.getPropertyValue("margin-right");n.style.removeProperty("margin"),c&&n.style.setProperty("margin-left",c),d&&n.style.setProperty("margin-right",d)}n.style.removeProperty("margin-top"),n.style.removeProperty("margin-bottom")}})}function xt(t){let i={...t};delete i.targetPage,delete i.scrollToEnd,Q=i,p+=1;let o=l;t.mode&&(l=t.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":t.mode);let r=document.documentElement,n=K(),c=On(),d=$n(),g=t.customFontsCss||"";g!==ee&&(d.textContent=g,ee=g);let h=!!(t.usePublisherStyles??!0);T!==h&&(Yn(h),T=h,B=null),ft!==h&&(An(),c.textContent="",B=null,pt(!1,h));let{vw:b,vh:f}=z(),E=Math.max(4,Number(t.marginHorizontalPx??24)),k=Math.max(4,Number(t.marginVerticalPx??24)),M=Math.max(4,Number(t.marginLeftPx??E)),v=Math.max(4,Number(t.marginRightPx??E)),R=Math.max(4,Number(t.marginTopPx??k)),O=Math.max(4,Number(t.marginBottomPx??k));W=Math.round((R+O)/2),U=M,Y=R,ie=O;let F=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),I=Math.max(.7,Math.min(2,Number(t.fontScale??1))),$=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),_=B??(B=ht()),V=st(F,I,$,_),j=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",oe=!!t.isEpubDefault,ve=Math.max(300,Math.min(800,Number(t.fontWeight??400))),oo=oe?null:rn(j),wt=an(ve,oo),Ye=!!(t.fontItalic??!1),Pt=!!(t.fontUnderline??!1),ro=!!(t.textShadow??!1),ao=!!(t.fontSmoothing??!0),io=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),so=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),lo=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),co=Number(t.condensePercent??100),Ct=t.textAlign||"epub-default",St=Ct!=="epub-default",pe=!!(t.preservePublisherTypography??(oe&&h)),uo=t.backgroundColor||"#F7F3EA",mo=t.textColor||"#231F1A",fo=t.linkColor||"#1D4ED8",me=!!(t.isDarkTheme??!1),Xe=!!(t.overridePublisherColors??!0),go=!!(t.hyphenation??!1),Tt=typeof t.indentFirstLineEm=="number"&&Number.isFinite(t.indentFirstLineEm)?Math.max(0,Math.min(3,t.indentFirstLineEm)):t.indentFirstLine?1.5:0,ho=!!(t.trimBlankLines??!1),po=!!(t.twoColumnOnWide??!1),Ke=!!(t.invertImageInDarkMode??!1),Je=!!(t.transparentImageBackground??!1),bo=!!(t.hasBackgroundTexture??!1),vt=Vt({viewportWidthPx:b,marginLeftPx:M,marginRightPx:v,twoColumnOnWide:po});r.style.setProperty("--bf-bg",uo),r.style.setProperty("--bf-fg",mo),r.style.setProperty("--bf-link",fo),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${V}px`),r.style.setProperty("--bf-font-weight",String(wt)),r.style.setProperty("--bf-line-height",String(io)),r.style.setProperty("--bf-para-gap",`${so}em`),r.style.setProperty("--bf-letter-spacing",`${lo}em`),r.style.setProperty("--bf-margin-h",`${E}px`),r.style.setProperty("--bf-margin-v",`${k}px`),r.style.setProperty("--bf-text-align",St?Ct:"start");let Le=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",H=qt({condensePercent:co,viewportWidthPx:b,marginLeftPx:M,marginRightPx:v,columnWidthPx:vt.columnWidthPx,columnGapPx:vt.columnGapPx,isColumnPaged:Le});Z=H.scale;let Lt=H.active?`transform: scaleX(${H.scale.toFixed(4)}) !important; transform-origin: left top !important;`:"",xo=H.active?`
      #bf-reader-content img:not(picture img):not(svg img):not(.dropcap img):not(.drop-cap img):not(.first-letter img):not(.ornament img):not(.asterism img):not(.dinkus img):not(.scene-break img),
      #bf-reader-content svg:not(svg svg):not(picture svg):not(.dropcap svg):not(.drop-cap svg):not(.first-letter svg):not(.ornament svg):not(.asterism svg):not(.dinkus svg):not(.scene-break svg),
      #bf-reader-content picture:not(.dropcap picture):not(.drop-cap picture):not(.first-letter picture):not(.ornament picture):not(.asterism picture):not(.dinkus picture):not(.scene-break picture),
      #bf-reader-content video:not(.dropcap video):not(.ornament video):not(.scene-break video),
      #bf-reader-content canvas:not(.dropcap canvas):not(.ornament canvas):not(.scene-break canvas) {
        transform: scaleX(${H.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
        min-width: 0 !important;
        max-width: ${H.mediaMaxWidthCss} !important;
      }
      #bf-reader-content > img,
      #bf-reader-content > svg,
      #bf-reader-content > picture,
      #bf-reader-content figure img:not(picture img):not(svg img),
      #bf-reader-content figure svg:not(svg svg):not(picture svg),
      #bf-reader-content figure picture,
      #bf-reader-content p > img:only-child,
      #bf-reader-content div > img:only-child,
      #bf-reader-content div > a > img:only-child,
      #bf-reader-content p > a > img:only-child {
        display: block !important;
        margin-left: auto !important;
        margin-right: auto !important;
      }
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter,
      #bf-reader-content .ornament,
      #bf-reader-content .asterism,
      #bf-reader-content .dinkus,
      #bf-reader-content .scene-break {
        transform: scaleX(${H.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
        min-width: 0 !important;
        max-width: ${H.mediaMaxWidthCss} !important;
      }
      #bf-reader-content .ornament,
      #bf-reader-content .asterism,
      #bf-reader-content .dinkus,
      #bf-reader-content .scene-break {
        margin-left: auto !important;
        margin-right: auto !important;
      }
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter {
        display: inline-block;
      }`:"";n.style.transform="",P&&(P.style.height=""),q="";let yo=Xe?`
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
      }`:"",kt=Le?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${b}px !important;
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
        padding: ${R}px ${H.layoutPaddingRightPx}px ${O}px ${H.layoutPaddingLeftPx}px !important;
        column-width: ${H.layoutColumnWidthPx}px !important;
        column-gap: ${H.layoutColumnGapPx}px !important;
        column-fill: auto !important;
        width: ${H.active?`${H.layoutContainerWidthPx}px`:"auto"} !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
        ${Lt}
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
        width: ${H.wrapperWidthPct}% !important;
        padding: ${R}px ${H.layoutPaddingRightPx}px ${O}px ${H.layoutPaddingLeftPx}px !important;
        overflow-x: hidden;
        ${Lt}
      }`,Eo=Math.max(160,Math.floor(f)-R-O-24),je=Le?`${H.layoutColumnWidthPx}px`:"100%",Rt=bo?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",be=oe?"":"font-family: var(--bf-font-family) !important;",At=cn(oe),ke="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let re=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(re)){let fe=typeof re[0]?.bodyFontFamilyCss=="string"?re[0].bodyFontFamilyCss:"";ke=dn(re,oe,fe)}}catch{ke=""}let Nt=St?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Ft=un(go),Mo=Ye?"font-style: italic !important;":"font-style: normal !important;",It=Ye?"font-style: italic !important;":"",Bt=Pt?"text-decoration: underline !important;":"text-decoration: none;",Ot=nn(ro,me),xe=on(ao),wo=Tt>0?`#bf-reader-content p { text-indent: ${Number(Tt.toFixed(2))}em !important; }`:"",Po=ho?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Co=Math.abs($-_)>.03?`font-size: ${($/_*100).toFixed(2)}%;`:"",So=hn($e),To=pn(be,It,Pt),vo=pe?`
      html {
        ${Co}
      }
      html, body {
        ${Rt}
        color: var(--bf-fg);
        ${xe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${kt}
      #bf-reader-content {
        ${xe}
      }
      ${So}
      ${At}
      ${Nt}
      ${Ft}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Ot}
      ${ke}
      `:`
      html, body {
        ${Rt}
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
      ${kt}
      #bf-reader-content {
        ${be}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${xe}
        ${Bt}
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
        ${Mo}
        ${Bt}
      }
      ${To}
      ${At}
      ${Nt}
      ${Ft}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${h?"":be}
        ${It}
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
      ${Ot}
      ${ke}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${vo}
      ${wo}
      ${Po}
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
        max-height: ${Eo}px !important;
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
      ${xo}
      ${yo}
    `;let $t=`${me}:${Xe}`;$t!==ce&&(Xn(n,me,Xe),ce=$t),gt!==pe&&(Kn(n,pe),gt=pe),Fn(V,$,_,pe);let Ze=t.paragraphEditsJson||"[]",Qe=t.glossaryJson||"[]",et=t.annotationsJson||"[]",_t=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Ht=Ze!==ct;Ht&&(te(n,"data-bf-bionic"),te(n,"data-bf-firstword"),te(n,"data-bf-ann"),te(n,"data-bf-glossary"),Vn(n,Ze),ct=Ze);let Wt=Ht||Qe!==de,Dt=Wt||et!==dt,Lo=Dt||_t!==ut;Wt&&(_n(n,Qe),de=Qe),Dt&&(Gn(n,et),dt=et),Lo&&(Un(n,!!t.bionicReading,!!t.highlightFirstWord),ut=_t);let tt=`${me}:${Je}:${Ke}`,zt=Je||me&&Ke;if(tt!==Oe&&(zt||mt)){Oe=tt,mt=zt;let re=p;Qt(n,{transparentImageBackground:Je,invertImageInDarkMode:Ke,isDarkTheme:me},()=>{if(re!==p)return;let fe=Re(G,D);ue(fe?Number.MAX_SAFE_INTEGER:x,!1,fe)})}else Oe=tt;!Le&&!t.scrollToEnd&&(o!==l||t.targetPage===0)&&window.scrollTo(0,0);let nt=document.fonts;if(!oe&&nt&&typeof nt.load=="function"){let re=j.split(",")[0]?.trim()||"Literata",fe=Ye?"italic ":"";nt.load(`${fe}${wt} ${V}px ${re}`).catch(()=>{})}Jn(p),jn(n,p)}function Jn(t){let i=document.fonts;!i||!i.ready||i.status==="loaded"||i.ready.then(()=>{if(t!==p)return;let o=Re(G,D);ue(o?Number.MAX_SAFE_INTEGER:x,!o,o),X("fontsSettled",{epoch:t})}).catch(()=>{})}function jn(t,i){t.querySelectorAll("img").forEach(r=>{let n=r;if(n.hasAttribute("decoding")||(n.decoding="async"),n.complete||n.dataset.bfLoadBound==="1")return;n.dataset.bfLoadBound="1";let c=()=>{if(i!==p)return;let d=Re(G,D);ue(d?Number.MAX_SAFE_INTEGER:x,!1,d)};n.addEventListener("load",c,{once:!0}),n.addEventListener("error",c,{once:!0})})}function ue(t,i=!1,o=!1,r){let n=performance.now(),{vw:c,vh:d}=z(),g=K(),h=Bn();h.style.display="none";let b=1,f=0,E=[],k=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=Z!==1?Gt(g.scrollWidth,c,Z):Math.max(c,document.documentElement.scrollWidth,g.scrollWidth);b=Ut(F,c),E=[];let I=o?Math.max(0,b-1):t??x;if(t===void 0&&!o&&r&&r.isConnected){let $=qe(r),_=Math.max(0,$.left+(window.scrollX||0));I=Math.floor((_+2)/c)}f=ae(I,b),h.style.display="block",h.style.left=`${Yt(b,c)}px`,window.scrollTo({left:f*c,top:0,behavior:"auto"})}else{let F=Math.max(d,document.documentElement.scrollHeight,g.scrollHeight);if(E=[],b=Math.max(1,Math.ceil(F/d)),o){let I=Math.max(0,F-d);window.scrollTo({top:I,left:0,behavior:"auto"}),f=Math.max(0,b-1)}else if(typeof t=="number"&&t>0){let I=ae(t,b),$=Math.max(0,F-d),_=I>=b-1?$:I*d;window.scrollTo({top:_,left:0,behavior:"auto"}),f=I}else f=ae(Math.round((window.scrollY||0)/d),b)}let M=`${l}:${b}:${Math.round(c*100)}x${Math.round(d*100)}:${E.length}:${E[E.length-1]??0}`;if(i&&M===q&&!o)return;q=M,u+=1,m=b,x=f;let v=Math.round((performance.now()-n)*100)/100,R=g.querySelector("p")||g,O=window.getComputedStyle(R);X("layout",{mode:l,layoutVersion:u,pageCount:m,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(d),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:v,layoutCacheHit:k,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),ne()}function Ce(t){let i=[],o=t,r=K();for(;o&&o!==r&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let n=o,c=n.parentNode.children,d=0;for(let g=0;g<c.length;g++)if(c[g]===n){d=g;break}i.unshift(`${n.tagName.toLowerCase()}[${d}]`)}o=o.parentNode}return i.join("/")||"root"}let Zn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Qn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function De(t,i,o){let r=t.querySelectorAll(Zn),n=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(o*.4,Y+4)),d=Math.max(4,Math.min(i*.4,U+4));for(let g=0;g<r.length;g++){let h=r[g],b=h.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&h.querySelector(Qn))continue;let f=h.getBoundingClientRect();if(!(f.width<=0||f.height<=0)){if(n){if(f.right>d&&f.left<i-4&&f.bottom>0&&f.top<o)return h}else if(f.bottom>c&&f.top<o-4)return h}}return null}function eo(){let t=K(),{vw:i,vh:o}=z(),r=Math.min(i-24,Math.max(48,U+16)),n=Math.min(o-24,Y+28),c="",d="root",g,h=De(t,i,o);if(h)d=Ce(h),h.id&&(g=h.id),c=(h.textContent||"").trim();else{let M=document.elementFromPoint(r,n);M&&M!==t&&t.contains(M)&&(d=Ce(M),M.id&&(g=M.id),c=(M.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),f=b.slice(0,64),E=b.slice(64,96),k=m<=1?0:Math.min(1,Math.max(0,x/(m-1)));if(l==="VERTICAL_SCROLL"){let M=Math.max(0,document.documentElement.scrollHeight-o);k=M<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/M))}return{elementPath:d,elementId:g,textOffset:0,quotePrefix:"",quoteExact:f,quoteSuffix:E,chapterProgress:k}}function ne(){N=eo();let{vw:t,vh:i}=z();X("location",{anchor:N,progressInChapter:N.chapterProgress,pageHint:{index:x,pageCount:m,layoutVersion:u,viewportWidth:Math.round(t),viewportHeight:Math.round(i)}})}function ze(t){let{vw:i,vh:o}=z();if(x=ae(t,m),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*i,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-o),n=x>=m-1?r:x*o;window.scrollTo({top:n,left:0,behavior:"auto"})}ne()}function to(t){if(!t||t==="root")return null;let i=K(),o=t.split("/").filter(Boolean);for(let r of o){let n=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!n)return null;let c=Number.parseInt(n[2],10),d=i.children[c];if(!d)return null;i=d}return i}function Ve(t){let i=(t||"").trim();if(!i)return null;let o=document.getElementById(i);if(o)return o;let r=i;try{r=decodeURIComponent(i)}catch{r=i}if(r!==i){let g=document.getElementById(r);if(g)return g}let n=document.getElementsByName(i)[0]||(r!==i?document.getElementsByName(r)[0]:void 0);if(n)return n;let c=r.toLowerCase(),d=document.querySelectorAll("[id], a[name]");for(let g=0;g<d.length;g++){let h=d[g],b=h.getAttribute("id");if(b&&b.toLowerCase()===c)return h;let f=h.getAttribute("name");if(f&&f.toLowerCase()===c)return h}return null}function qe(t){let i=t.getBoundingClientRect();if(i.width>0||i.height>0)return i;let o=t.getClientRects()[0];if(o&&(o.width>0||o.height>0))return o;let r=t.parentElement;for(;r&&r!==document.body;){let n=r.getBoundingClientRect();if(n.width>0||n.height>0)return n;r=r.parentElement}return i}function he(t,i="center",o){let{vw:r,vh:n}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=qe(t),d=Math.max(0,c.left+(window.scrollX||0)),g=ae(Math.floor((d+2)/r),m);ze(g)}else if(i==="start"){let c=Math.max(0,document.documentElement.scrollHeight-n),d=qe(t).top,g=typeof o=="number"&&Number.isFinite(o)?o:Math.max(0,Y),h=Kt({currentScrollY:window.scrollY||0,elementTopPx:d,desiredTopPx:g,maxScrollY:c});window.scrollTo({top:h,left:0,behavior:"auto"}),ne()}else t.scrollIntoView({behavior:"auto",block:"center"}),ne()}function no(t){let i=t.align==="start"?"start":"center",o=(t.fragment?Ve(t.fragment):null)||(t.elementId?Ve(t.elementId):null)||(t.elementPath?to(t.elementPath):null);if(!o){if(S=null,L=null,typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:n}=z(),c=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),ne()}else m>1&&ze(Math.round(t.chapterProgress*(m-1)));return}let r=i==="start"&&S&&S===o&&typeof L=="number"&&Number.isFinite(L)?L:void 0;S=null,L=null,he(o,i,r)}function Ge(t){try{let i=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!i||typeof i!="object"||Xt(s,i.sessionId))return;switch(i.type){case"applyStyle":{G=!!i.payload?.scrollToEnd,D=!1;let o=i.payload?.targetPage==null&&!G,{vw:r,vh:n}=z(),c=K(),d=l==="VERTICAL_SCROLL",g=d&&window.scrollY||0,h=d?Math.max(0,document.documentElement.scrollHeight-n):0,b=o?De(c,r,n):null,f=b&&d&&g>0?b.getBoundingClientRect().top:void 0;xt(i.payload||{});let E=l==="VERTICAL_SCROLL";if(o&&b&&b.isConnected&&E&&d&&g>0){let{vh:k}=z(),M=Math.max(0,document.documentElement.scrollHeight-k),v=f!==void 0?b.getBoundingClientRect().top-f:void 0,R=rt({oldScrollY:g,oldMaxScroll:h,newMaxScroll:M,anchorDeltaPx:v});window.scrollTo({top:R,left:0,behavior:"auto"}),S=b,L=f??null}else o&&b&&b.isConnected?(S=b,L=null):(S=null,L=null);ue(i.payload?.targetPage,!1,G,o?b:null);break}case"measure":ue(i.payload?.targetPage);break;case"goToPage":G=!1,ze(Number(i.payload?.index??0));break;case"goToEnd":{G=!0,D=!1;let{vh:o}=z(),r=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,m-1),ne();break}case"goToAnchor":no(i.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),X("selection",{active:!1,text:""});break}case"chapterEnter":{let o=K(),r=Math.max(150,Math.min(1200,Number(i.payload?.durationMs??320))),n=bn(l,i.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${n} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{X("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ge),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ge):window.BookFlowBridge.onmessage=Ge);let yt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',le=null;document.addEventListener("click",t=>{let i=t.target;if(!i)return;let o=i.closest("[data-bf-ann]");if(o){let v=o.getAttribute("data-bf-ann");if(v){X("annotationTapped",{id:v});return}}let r=i.closest("a[href]");if(!r)return;let n=r.getAttribute("href")||"",c=Sn(n,window.location.pathname||"");if(!c)return;let d=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,g=(r.textContent||"").trim(),h=Ve(c),f=!Cn(d)&&!!r.parentElement?.closest(yt),E=!!(h&&!h.closest(yt));if(wn(d,g,c,f,E)){t.preventDefault(),t.stopPropagation(),h?he(h):le&&le.isConnected&&he(le);return}if(Pn(d,g,c)&&h&&!f){t.preventDefault(),t.stopPropagation(),le=r;let v=h.closest("aside, li, p, div")||h,R=Pe(v,!1).slice(0,1600)||(v.textContent||"").trim().slice(0,1600),{vw:O,vh:F}=z(),I=ot(r.getBoundingClientRect(),O,F);X("footnoteTapped",{href:n,label:g||"Footnote",inlineHtml:R,bounds:I});return}h?(t.preventDefault(),t.stopPropagation(),he(h)):f&&le&&le.isConnected&&(t.preventDefault(),t.stopPropagation(),he(le))}),window.addEventListener("touchstart",()=>{D=!0,G=!1,S=null,L=null},{passive:!0});let Se=null,Et=-1;window.addEventListener("scroll",()=>{Se!==null&&window.clearTimeout(Se);let t=l==="VERTICAL_SCROLL"?200:120;Se=window.setTimeout(()=>{Se=null;let{vw:i,vh:o}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let r=ae(Math.round((window.scrollX||0)/i),m),n=r*i;Math.abs((window.scrollX||0)-n)>2&&window.scrollTo({left:n,top:0,behavior:"auto"}),r!==x&&(x=r,ne())}else if(l==="VERTICAL_SCROLL"){let r=Math.round(window.scrollY||0),n=ae(Math.round(r/o),m),c=n!==x;c&&(x=n),(c||Math.abs(r-Et)>=8)&&(Et=r,ne())}},t)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,B=null;let{vw:t,vh:i}=z(),o=K(),r=l==="VERTICAL_SCROLL",n=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-i):0,d=r&&n>0||!r&&x>0?De(o,t,i):null,g=r&&d?d.getBoundingClientRect().top:void 0;if(Q&&xt(Q),r&&n>0){let{vh:h}=z(),b=Math.max(0,document.documentElement.scrollHeight-h),f=d&&d.isConnected&&g!==void 0?d.getBoundingClientRect().top-g:void 0,E=rt({oldScrollY:n,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:f});window.scrollTo({top:E,left:0,behavior:"auto"})}ue(r||d?void 0:x,!d,!1,d)},80)},{passive:!0});let Ue=null;document.addEventListener("selectionchange",()=>{Ue!==null&&window.clearTimeout(Ue),Ue=window.setTimeout(()=>{let t=window.getSelection(),i=t?t.toString().trim():"";if(!i||!t||t.rangeCount===0){X("selection",{active:!1,text:""});return}let o=t.getRangeAt(0),r=o.getBoundingClientRect(),{vw:n,vh:c}=z(),d=ot(r,n,c),g=K(),h=Dn(g,o.commonAncestorContainer),b=null;if(h){let f=Ee.get(h),E=f?f.origText:Pe(h,!0),k=Pe(h,!1),M=f?f.elementPath:Ce(h);(E||k)&&(b={elementPath:M,originalText:E.slice(0,16e3),currentText:k.slice(0,16e3)})}X("selection",{active:!0,text:i.slice(0,1200),rect:d,paragraph:b})},90)});async function Mt(){K();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(i=>window.setTimeout(i,160))]),pt(),X("ready",{schema:a})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Mt()},{once:!0}):Mt()})();})();
