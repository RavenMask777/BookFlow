(()=>{function Gt(e){let a=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,s=Math.max(120,Math.round(a*1e3)/1e3),l=Math.max(0,Math.floor(e.marginLeftPx)),d=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&s>=700){let x=Math.max(16,l+d),f=Math.max(120,Math.round((s-l-d-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:f,columnGapPx:x,contentMaxWidthPx:f}}let h=Math.max(120,Math.round((s-l-d)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:h,columnGapPx:l+d,contentMaxWidthPx:h}}function Ut(e){let a=Number.isFinite(e.condensePercent)?Number(e.condensePercent):100,s=Math.min(125,Math.max(75,Math.round(a/5)*5)),l=s/100,d=1/l,h=s!==100,x=e.columnWidthPx+e.marginLeftPx+e.marginRightPx,f=Number.isFinite(e.viewportWidthPx)&&Number(e.viewportWidthPx)>0?Number(e.viewportWidthPx):x,y=h?Math.round(e.columnWidthPx*d*1e3)/1e3:e.columnWidthPx,M=h?Math.round(e.columnGapPx*d*1e3)/1e3:e.columnGapPx,P=h?Math.round(f*d*1e3)/1e3:f,C=h&&l<1?`${(l*100).toFixed(4)}%`:"100%";return{active:h,condensePercent:s,scale:l,invScale:d,wrapperWidthPct:h?Math.round(100/l*1e4)/1e4:100,layoutContainerWidthPx:P,layoutPaddingLeftPx:h?Math.round(e.marginLeftPx*d*1e3)/1e3:e.marginLeftPx,layoutPaddingRightPx:h?Math.round(e.marginRightPx*d*1e3)/1e3:e.marginRightPx,layoutColumnWidthPx:y,layoutColumnGapPx:M,mediaMaxWidthCss:C}}function Yt(e,a,s){let l=Math.max(1,Number.isFinite(a)?a:1),d=Number.isFinite(s)&&s>0?s:1,h=Number.isFinite(e)?e:l;return Math.max(l,Math.ceil(h*d))}function Xt(e,a){let s=Math.max(1,a),d=(Math.max(s,e)-2)/s;return Math.max(1,Math.ceil(d))}function Kt(e,a){let s=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),l=Math.max(1,Number.isFinite(a)?a:360);return Math.max(0,Math.round((s*l-1)*1e3)/1e3)}function Ae(e,a){return!!(e&&!a)}function ae(e,a){if(!Number.isFinite(e))return 0;let s=Math.max(0,a-1);return Math.min(s,Math.max(0,Math.round(e)))}function Jt(e,a){return!e||!a?!0:e!==a}function rt(e,a,s){let l=Math.max(1,a),d=Math.max(1,s),h=P=>Number.isFinite(P)?Math.min(1,Math.max(0,P)):0,x=h(e.left/l),f=Math.max(x,h(e.right/l)),y=h(e.top/d),M=Math.max(y,h(e.bottom/d));return{left:x,top:y,right:f,bottom:M}}function at(e){let a=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(a===0)return 0;let s=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(s===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let h=s+e.anchorDeltaPx;return Math.min(a,Math.max(0,Math.round(h)))}let l=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),d=Math.min(1,Math.max(0,s/l));return Math.min(a,Math.max(0,Math.round(d*a)))}function jt(e){let a=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(a===0)return 0;let s=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,l=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,d=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(a,Math.max(0,Math.round(s+(l-d))))}function Wo(e,a,s){if(a<4||s<4||e.length<a*s*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,d=0,h=0,x=0,f=0,y=Math.max(1,Math.floor(a/64)),M=Math.max(1,Math.floor(s/64)),P=Math.max(2,Math.floor(a*.04)),C=Math.max(2,Math.floor(s*.04));for(let W=0;W<s;W+=M)for(let X=0;X<a;X+=y){let K=(W*a+X)*4,ie=e[K],Q=e[K+1],ee=e[K+2];if(e[K+3]<20)continue;let D=Math.max(ie,Q,ee),te=Math.min(ie,Q,ee),T=D===0?0:(D-te)/D,B=.2126*ie+.7152*Q+.0722*ee;f++,T>.22&&B>45&&B<225&&x++,(X<P||X>=a-P||W<C||W>=s-C)&&(l++,B>=218&&(T<=.16||D-te<=16)?d++:B<=36&&(T<=.25||D-te<=18)&&h++)}if(l===0||f===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let A=d/l,N=h/l,S=x/f,L=A>=.78&&S<.35,U=N>=.78&&S<.35;return{isTextLikeLightBg:L,isTextLikeDarkBg:U,borderWhiteRatio:A,borderDarkRatio:N}}function Do(e){return e.isTextLikeLightBg}function zo(e,a){let s=new Uint8ClampedArray(e.length);for(let l=0;l<e.length;l+=4){let d=e[l],h=e[l+1],x=e[l+2],f=e[l+3];if(f===0){s[l]=0,s[l+1]=0,s[l+2]=0,s[l+3]=0;continue}let y=Math.max(d,h,x),M=Math.min(d,h,x),P=y-M,C=.2126*d+.7152*h+.0722*x,A=Math.max(255-d,255-h,255-x),N=f;if(a.transparentBg){if(A<=22&&P<=22)N=0;else if(A<85&&P<40){let S=(A-22)/63;N=Math.round(f*Math.min(1,Math.max(0,S)))}}if(a.targetDarkBg&&N>0)if(P<32){let S=Math.min(1,Math.max(0,(235-C)/215)),L=Math.round(135+S*106);d=L,h=L+2,x=Math.min(255,L+6)}else C<90&&(d=Math.min(255,Math.round(d*1.28+18)),h=Math.min(255,Math.round(h*1.28)),x=Math.min(255,Math.round(x*1.28)));s[l]=d,s[l+1]=h,s[l+2]=x,s[l+3]=N}return s}var Vo=24,Zt=12*1024*1024,j=new Map,ge=0;function Qt(e){if(e.startsWith("blob:")&&typeof URL<"u"&&typeof URL.revokeObjectURL=="function")try{URL.revokeObjectURL(e)}catch{}}function qo(e,a){let s=j.get(e);if(s!==void 0&&(ge=Math.max(0,ge-s.length),s!==a&&Qt(s),j.delete(e)),!(a.length>Zt)){for(;j.size>=Vo||ge+a.length>Zt&&j.size>0;){let l=j.keys().next().value;if(l===void 0)break;let d=j.get(l)||"";j.delete(l),Qt(d),ge=Math.max(0,ge-d.length)}j.set(e,a),ge+=a.length}}function Go(e){let a=2166136261;for(let s=0;s<e.length;s++)a^=e.charCodeAt(s),a=Math.imul(a,16777619);return(a>>>0).toString(36)}function Uo(e,a){return`${a.isDarkTheme?"D":"L"}_${a.transparentImageBackground?"T":"0"}_${a.invertImageInDarkMode?"I":"0"}_${Go(e)}_${e.length}`}function en(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}function Yo(e){return typeof e.toBlob=="function"&&typeof URL<"u"&&typeof URL.createObjectURL=="function"?new Promise(a=>{e.toBlob(s=>{a(s?URL.createObjectURL(s):e.toDataURL("image/png"))},"image/png")}):Promise.resolve(e.toDataURL("image/png"))}async function Xo(e,a){if(!e||!a.transparentImageBackground&&!(a.isDarkTheme&&a.invertImageInDarkMode))return{src:e,mode:"original"};if(en(e))return{src:e,mode:"original"};if(!a.transparentImageBackground)return{src:e,mode:a.isDarkTheme&&a.invertImageInDarkMode?"css-invert":"original"};let s=Uo(e,a),l=j.get(s);if(l!==void 0)return j.delete(s),j.set(s,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let d=await new Promise((N,S)=>{let L=new Image;/^https?:/i.test(e)&&(L.crossOrigin="anonymous"),L.onload=()=>N(L),L.onerror=()=>S(new Error("Image load error")),L.src=e}),h=d.naturalWidth,x=d.naturalHeight;if(h<8||x<8||h>2400||x>2400||h*x>4e6)return{src:e,mode:"original"};let f=Math.min(h,64),y=Math.min(x,64),M=document.createElement("canvas");M.width=f,M.height=y;let P=M.getContext("2d",{willReadFrequently:!0});if(!P)return{src:e,mode:"original"};P.drawImage(d,0,0,f,y);let C=P.getImageData(0,0,f,y),A=Wo(C.data,f,y);if(Do(A)){let N=document.createElement("canvas");N.width=h,N.height=x;let S=N.getContext("2d",{willReadFrequently:!0});if(!S)return{src:e,mode:"original"};S.drawImage(d,0,0);let L=S.getImageData(0,0,h,x),U=zo(L.data,{targetDarkBg:a.isDarkTheme,transparentBg:!0,sourceBgMode:"light"});L.data.set(U),S.putImageData(L,0,0);let W=await Yo(N);return qo(s,W),{src:W,mode:"transparent-text"}}return a.isDarkTheme&&a.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Ne=0;function tn(e,a,s){Ne+=1;let l=Ne,d=Array.from(e.querySelectorAll("img"));if(d.length===0)return;let h=a.transparentImageBackground||a.isDarkTheme&&a.invertImageInDarkMode,x=0;for(let f of d){if(f.hasAttribute("decoding")||(f.decoding="async"),f.getAttribute("data-bf-cover")==="true"||f.closest(".bf-cover-page")){f.removeAttribute("data-bf-invert"),f.removeAttribute("data-bf-processed");continue}let y=f.getAttribute("data-bf-orig-src")||f.getAttribute("src")||"";if(!y)continue;if(f.hasAttribute("data-bf-orig-src")||f.setAttribute("data-bf-orig-src",y),!h||en(y)){f.getAttribute("src")!==y&&f.setAttribute("src",y),f.removeAttribute("data-bf-invert"),f.removeAttribute("data-bf-processed");continue}let M=f.dataset.bfResolvedUrl||f.currentSrc||f.src||y;M&&!M.startsWith("data:image/png")&&!M.startsWith("blob:")&&(f.dataset.bfResolvedUrl=M);let P=f.dataset.bfResolvedUrl||y;x+=1,Xo(P,a).then(C=>{l!==Ne||!e.contains(f)||(C.mode==="transparent-text"?(f.removeAttribute("data-bf-invert"),f.setAttribute("data-bf-processed","transparent"),f.setAttribute("src",C.src)):C.mode==="css-invert"?(f.removeAttribute("data-bf-processed"),f.getAttribute("src")!==y&&f.setAttribute("src",y),f.setAttribute("data-bf-invert","true")):(f.removeAttribute("data-bf-invert"),f.removeAttribute("data-bf-processed"),f.getAttribute("src")!==y&&f.setAttribute("src",y)))}).finally(()=>{x-=1,x===0&&l===Ne&&s&&s()})}}function Ko(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Jo=/[\p{L}\p{N}_]/u;function Fe(e){return!!e&&Jo.test(e)}function nn(e){return!Array.isArray(e)||e.length===0?[]:e.map((s,l)=>({rule:s,index:l})).filter(({rule:s})=>!!(s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0)).sort((s,l)=>{let d=l.rule.originalTerm.length-s.rule.originalTerm.length;return d!==0?d:s.index-l.index}).map(({rule:s})=>({rule:s,wholeWord:s.wholeWord!==!1,startsWord:Fe(s.originalTerm[0]),endsWord:Fe(s.originalTerm[s.originalTerm.length-1]),regex:new RegExp(Ko(s.originalTerm),s.caseSensitive?"g":"gi")}))}function on(e,a){if(!e||a.length===0)return[{text:e,ruleId:null,originalText:null}];let s=new Array(a.length);for(let h=0;h<a.length;h++)s[h]={start:-1,end:-1,matchedText:""};let l=[],d=0;for(;d<e.length;){let h=-1,x=-1,f=null,y="";for(let M=0;M<a.length;M++){let P=s[M];if(P.start===-2)continue;let C=a[M];if(P.start<d){C.regex.lastIndex=d;let A=C.regex.exec(e),N=!1;for(;A;){let S=A.index,L=S+A[0].length;if(C.wholeWord){let U=!C.startsWord||S===0||!Fe(e[S-1]),W=!C.endsWord||L>=e.length||!Fe(e[L]);if(!U||!W){C.regex.lastIndex=S+1,A=C.regex.exec(e);continue}}P.start=S,P.end=L,P.matchedText=A[0],N=!0;break}if(!N){P.start=-2;continue}}(h===-1||P.start<h||P.start===h&&P.end-P.start>x-h)&&(h=P.start,x=P.end,f=C.rule,y=P.matchedText)}if(f===null||h===-1){if(d===0)return[{text:e,ruleId:null,originalText:null}];l.push({text:e.slice(d),ruleId:null,originalText:null});break}h>d&&l.push({text:e.slice(d,h),ruleId:null,originalText:null}),l.push({text:f.replacementTerm??"",ruleId:f.id,originalText:y}),d=Math.max(x,h+1)}return l.length>0?l:[{text:e,ruleId:null,originalText:null}]}function lt(e,a,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),h=Math.max(.7,Math.min(2,Number.isFinite(a)?a:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),f=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(x-f)>.03?x/f:1;return Math.round(d*h*y*10)/10}function rn(e,a){return e?`#bf-reader-content { text-shadow: ${a?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function an(e,a=e){return`text-rendering: auto; font-kerning: normal; ${a?"font-variant-ligatures: common-ligatures contextual;":"font-variant-ligatures: none;"} ${e?"font-optical-sizing: auto;":"font-optical-sizing: none;"}`}function sn(e){let a=(e||"").trim().toLowerCase();return a==="clamp"?"clamp":a==="off"?"off":"original"}function ln(e){return e==="off"?`
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter,
      #bf-reader-content .initial-cap,
      #bf-reader-content p::first-letter {
        float: none !important;
        font-size: inherit !important;
        line-height: inherit !important;
        margin: 0 !important;
        padding: 0 !important;
        font-weight: inherit !important;
        height: auto !important;
      }`:e==="clamp"?`
      #bf-reader-content .dropcap,
      #bf-reader-content .drop-cap,
      #bf-reader-content .first-letter,
      #bf-reader-content .initial-cap {
        font-size: clamp(1em, 2.5em, 44px) !important;
        line-height: 0.9 !important;
        max-height: 2.6em !important;
        margin-right: 0.08em !important;
      }
      #bf-reader-content p::first-letter {
        font-size: clamp(1em, 2.5em, 44px) !important;
        line-height: 0.9 !important;
      }`:""}var jo=/^[\s]*[“"‘'「『«„]/;function cn(e){return e?jo.test(e):!1}function un(e,a,s){return e?a||s?"#bf-reader-content p, #bf-reader-content blockquote { hanging-punctuation: first allow-end last; }":`
    #bf-reader-content p, #bf-reader-content blockquote {
      hanging-punctuation: first allow-end last;
    }
    #bf-reader-content p[data-bf-hang-quote="1"],
    #bf-reader-content blockquote[data-bf-hang-quote="1"] {
      text-indent: -0.44em !important;
      padding-left: 0.44em !important;
    }`:""}var Zo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function dn(e){if(!e)return null;let a=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let s of Zo)if(s.pattern.test(a))return s.weights;return null}function mn(e,a){let s=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!a||a.length===0)return s;let l=a[0],d=Math.abs(s-l);for(let h=1;h<a.length;h++){let x=a[h],f=Math.abs(s-x);(f<d||f===d&&x<l)&&(l=x,d=f)}return l}function fn(e){if(!e)return!1;let a=/text-shadow\s*:\s*([^;!}]+)/gi,s=a.exec(e);for(;s;){let l=s[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;s=a.exec(e)}return!1}function st(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Qo=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function gn(e,a,s){if(s)return!1;let l=st(e),d=st(a);return l==="epub-default"?!0:d==="epub-default"?l==="left":l===d}function pn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function it(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function er(e){let a=String(e||"").replace(/\s+/g," ").trim();if(!a||/[{};<>]/.test(a)||a.startsWith("@"))return null;let s=a.toLowerCase();if(s==="html"||s===":root")return null;if(s==="body"||s==="html body")return"html body #bf-reader-content";if(a.includes("#bf-reader-content"))return a;let l=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,x,f,y]=l;return y?`${x} ${f} #bf-reader-content ${y.trim()}`:`${x} ${f} #bf-reader-content`}let d=a.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(d){let[,x,f]=d;return f?`html ${x} #bf-reader-content ${f.trim()}`:`html ${x} #bf-reader-content`}let h=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(h){let[,x,f]=h;return f?`${x} body #bf-reader-content ${f.trim()}`:`${x} body #bf-reader-content`}return`html body #bf-reader-content ${a}`}function hn(e,a,s){if(!Array.isArray(e)||e.length===0)return"";let l=it(s),d=[],h=new Set;for(let M of e){if(!M||!Array.isArray(M.selectors)||M.selectors.length===0)continue;let P="";if(M.mode==="keep"){if(a||M.isBodyRole)continue;P=it(M.originalFontFamilyCss)}else M.mode==="body"?P=a?l:"var(--bf-font-family)":M.mode==="replace"&&(P=it(M.fontFamilyCss));if(!P)continue;let C=new Set,A=[];for(let N of M.selectors){let S=er(N);S&&!C.has(S)&&(C.add(S),A.push(S),M.isBodyRole||h.add(S.toLowerCase()))}A.length!==0&&d.push({rule:M,scoped:A,targetValue:P})}let x=[],f=[];for(let M of d){let P=M.rule.isBodyRole?M.scoped.filter(A=>!h.has(A.toLowerCase())):M.scoped;if(P.length===0)continue;let C=`${P.join(`,
      `)} {
        font-family: ${M.targetValue} !important;
      }`;M.rule.isBodyRole?x.push(C):f.push(C)}let y=[...x,...f];return y.length===0?"":`
      ${y.join(`
      `)}`}function bn(e){let a=e?"auto":"none",s=Qo;return`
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
      }`}function Ee(e){if(e.length===0)return 0;let a=[...e].sort((d,h)=>d.value-h.value),s=a.reduce((d,h)=>d+Math.max(1,h.weight),0),l=0;for(let d of a)if(l+=Math.max(1,d.weight),l>=s/2)return d.value;return a[a.length-1].value}function xn(e,a=1,s=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),d=e.reduce((T,B)=>T+Math.max(0,B.chars),0);if(e.length===0||d<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:s,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let h=e.filter(T=>Number.isFinite(T.fontSizePx)&&T.fontSizePx>0).map(T=>({value:T.fontSizePx/l,weight:Math.max(1,T.chars)})),x=h.length>0?Ee(h):18,f=Math.max(10,Math.min(36,Math.round(x))),y=e.filter(T=>Number.isFinite(T.fontWeight)&&T.fontWeight>0).map(T=>({value:T.fontWeight,weight:Math.max(1,T.chars)})),M=y.length>0?Ee(y):400,P=Math.max(300,Math.min(800,Math.round(M/100)*100)),C=0,A=0,N=0,S={},L=[],U=[],W=[];for(let T of e){let B=Math.max(1,T.chars);T.isItalic&&(C+=B),T.isUnderline&&(A+=B),T.hyphenAuto&&(N+=B);let ce=st(T.textAlign);S[ce]=(S[ce]??0)+B;let ue=Math.max(8,T.fontSizePx);T.lineHeightPx!==null&&Number.isFinite(T.lineHeightPx)&&T.lineHeightPx>0?L.push({value:T.lineHeightPx/ue,weight:B}):L.push({value:1.5,weight:B}),Number.isFinite(T.marginBottomPx)&&T.marginBottomPx>=0&&U.push({value:T.marginBottomPx/ue,weight:B}),Number.isFinite(T.letterSpacingPx)&&W.push({value:T.letterSpacingPx/ue,weight:B})}let X=L.length>0?Ee(L):1.7,K=Math.max(1.1,Math.min(2.6,Math.round(X*20)/20)),ie=U.length>0?Ee(U):1.15,Q=Math.max(0,Math.min(2.2,Math.round(ie*20)/20)),ee=W.length>0?Ee(W):0,Y=Math.max(-.04,Math.min(.24,Math.round(ee*100)/100)),D="epub-default",te=0;for(let[T,B]of Object.entries(S))B>te&&(D=T,te=B);return{hasProse:!0,fontSizePx:f,fontWeight:P,fontItalic:C>d*.6,fontUnderline:A>d*.6,textShadow:s,lineHeight:K,paragraphSpacingEm:Q,letterSpacingEm:Y,textAlign:D,hyphenation:N>d*.5}}var ct=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Be=`:root #bf-page-frame #bf-reader-content div${ct}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,tr=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,nr=new Set(["p","li","dd","dt","td","blockquote","div"]);function yn(e,a,s=1,l=1){let d=Math.max(10,Math.min(36,Number.isFinite(a)?a:18)),h=lt(d,1,s,l),x=Number.isFinite(e)?e:h;return Math.round((x-h)*10)/10}function Oe(e,a,s=1,l=1,d=8,h=96){let x=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),f=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),M=Math.abs(f-y)>.03?f/y:1,P=Number.isFinite(a)?a:0,C=Math.max(d,Math.min(h,x*M+P));return Math.round(C*10)/10}function En(e,a){let s=(e.tagName||"").toLowerCase();if(!nr.has(s)||s==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&tr.test(e.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(a)?a:18));return!(e.origCssPx>=l+1.25||e.origCssPx<=l-1.25&&e.textLength<240)}function wn(e){return e?`
      :root #bf-page-frame #bf-reader-content p,
      ${Be},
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
      }`:""}function Mn(e,a,s){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Be} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${e}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${a}
        ${s?"text-decoration: underline !important;":""}
      }`}function Pn(e,a){return e==="VERTICAL_SCROLL"?a?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":a?"bfChapterEnterNext":"bfChapterEnterPrev"}function Ie(e){return(e||"").replace(/\s+/g," ").trim()}function Cn(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function Sn(e,a,s,l,d){let h=Ie(s);if(!h||!Array.isArray(e)||e.length===0)return null;let x=null,f=null;for(let y of e)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Ie(y.originalText)===h){if(y.elementPath&&y.elementPath!=="root"&&a&&y.elementPath===a)return y;!x&&typeof d=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===d?x=y:!f&&typeof y.occurrenceIndex!="number"&&(f=y)}return x||f}var or=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,Tn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,vn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,rr=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function Ln(e,a,s,l,d){if((e||"").toLowerCase().includes("backlink"))return!0;let x=(a||"").trim();return x.length>0&&Tn.test(x)||s&&vn.test(s)?!0:!!(l&&d)}function kn(e,a,s){let l=(e||"").toLowerCase();if(l.includes("backlink"))return!1;let d=(a||"").trim();return d.length>0&&Tn.test(d)||s&&vn.test(s)?!1:l.includes("noteref")||l.includes("footnote")||d.length>0&&d.length<=6&&or.test(d)?!0:rr.test(s||"")}function Rn(e){let a=(e||"").toLowerCase();return!a||a.includes("backlink")?!1:/(?:^|\s)(?:noteref|doc-noteref)(?:\s|$)/.test(a)}function An(e,a=""){let s=(e||"").trim();if(!s)return null;let l=s.indexOf("#");if(l<0)return null;let d=s.slice(l+1).trim();if(!d)return null;let h=s.slice(0,l).trim();if(!h)return d;if(/^[a-z][a-z0-9+.-]*:/i.test(h))return null;let x=M=>{try{return decodeURIComponent(M)}catch{return M}},f=x(h).replace(/\\/g,"/").replace(/^\.\//,""),y=x(a).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+f.toLowerCase())||y.toLowerCase()===f.toLowerCase())return d;if(!f.includes("/")){let M=y.split("/").pop()||"";if(M&&M.toLowerCase()===f.toLowerCase())return d}return null}var ar=new Set(["small","sup","sub","font"]);function Nn(e,a,s,l){let d=(e||"").toLowerCase();return!ar.has(d)||l?!1:d==="sup"||d==="sub"?s>=60||a>=2&&s>=25:a>=3&&s>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let a=1,s=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",d=0,h=0,x=0,f=1,y=null,M=null,P=null,C=null,A=null,N=null,S=null,L=null,U="",W=24,X=24,K=24,ie=24,Q=1,ee=null,Y=!1,D=!1,te="",T=null,B=null,ce="",ue="[]",ut="[]",dt="[]",mt="false:false",$e="false:false:false",ft=!1,_e=!0,se=18,gt=null,pt=null,pe=new WeakMap,He=[],we=new WeakMap,Me=[];function z(){let t=window.visualViewport,i=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(i?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(i?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,r)}}function q(t,i){try{let o=JSON.stringify({schema:a,sessionId:s,type:t,payload:i});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function We(){if(Me.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(i=>{let o=i;o.tagName.toLowerCase()==="style"&&Me.push({el:o,text:o.textContent||""})})}function ht(){try{let t=document.body||document.documentElement;if(!t)return 1;let i=document.createElement("span");i.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),i.textContent="M",t.appendChild(i);let o=Number.parseFloat(window.getComputedStyle(i).fontSize||"100");t.removeChild(i);let r=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let Fn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",In=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Bn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function On(t,i){let o=[],r=t,n=0;for(;r&&r!==i&&n<3;){typeof r.className=="string"&&r.className&&o.push(r.className),r.id&&o.push(r.id);let c=r.getAttribute("role");c&&o.push(c);let u=r.getAttribute("epub:type");u&&o.push(u),r=r.parentElement,n+=1}return o.join(" ")}function $n(){for(let t of He)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function _n(t,i,o,r){let n=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),c=[],u=new WeakMap,p=t.querySelectorAll(Fn),g=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let b=0;b<p.length;b++){let m=p[b];if(m.hasAttribute("data-bf-glossary")||m.hasAttribute("data-bf-ann")||m.hasAttribute("data-bf-bionic")||m.hasAttribute("data-bf-firstword")||m.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let E=m.tagName.toLowerCase(),k=window.getComputedStyle(m),w=Number.parseFloat(k.fontSize||"");if(!Number.isFinite(w)||w<1)continue;let v=Math.round(w/n*100)/100,R=m.style.getPropertyValue("font-size"),O=m.style.getPropertyPriority("font-size"),F=!!R;if(In.has(E)){let I=!m.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!m.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(E==="p"||E==="li"||E==="dd"||E==="blockquote"||E==="div"&&I)&&gn(k.textAlign,g,!1)?m.setAttribute("data-bf-align-body","1"):m.removeAttribute("data-bf-align-body");let $=(m.textContent||"").replace(/\s+/g," ").trim().length,_=On(m,t),V=En({tagName:E,origCssPx:v,textLength:$,hasExplicitInlineFontSize:F,semanticHints:_,isLeafBlock:I},o),Z=!V&&v<o?8:9;u.set(m,v),c.push({el:m,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:V,minPx:Z})}else{let I=o,$=m.parentElement;for(;$&&$!==t;){let ve=u.get($);if(ve!==void 0){I=ve;break}$=$.parentElement}let _=`${typeof m.className=="string"?m.className:""} ${m.id||""} ${m.getAttribute("role")||""} ${m.getAttribute("epub:type")||""}`,V=Bn.test(_),Z=E==="small"||E==="sub"||E==="sup";if(!Z&&!F&&!V&&Math.abs(v-I)<.75)continue;let re=v<o||Z?8:9;u.set(m,v),c.push({el:m,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:!1,minPx:re})}}He=c,gt=r}function Hn(t,i,o,r){let n=yn(t,se,i,o),c=r&&Math.abs(n)<.05;for(let u of He){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-se)>=.4){let b=Oe(se,0,i,o,u.minPx,96);u.el.style.setProperty("font-size",`${b}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&_e&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-se)>=.5){let b=Oe(u.origCssPx,0,i,o,u.minPx,96);u.el.style.setProperty("font-size",`${b}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let p=u.isUnifiedProse?se:u.origCssPx,g=Oe(p,n,i,o,u.minPx,96);u.el.style.setProperty("font-size",`${g}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function bt(t=!0,i=!0){let o=J();We();let r=ht(),n=Me.some(b=>fn(b.text));if(!n){let b=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),m=Math.min(40,b.length);for(let E=0;E<m;E++){let k=window.getComputedStyle(b[E]).textShadow;if(k&&k!=="none"){n=!0;break}}}let c=[],u=o.querySelectorAll("p, li, blockquote, dd");for(let b=0;b<u.length&&c.length<24;b++){let m=u[b];(m.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(m)}if(c.length<24){let b=o.querySelectorAll(`div${ct}`);for(let m=0;m<b.length&&c.length<24;m++){let E=b[m];if(E.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(E.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(E)}}let p=c.map(b=>{let m=window.getComputedStyle(b),E=(b.textContent||"").replace(/\s+/g," ").trim().length,k=Number.parseFloat(m.fontSize||"18")||18,w=Number.parseInt(m.fontWeight||"400",10)||400,v=m.fontStyle==="italic"||m.fontStyle==="oblique",O=(m.textDecorationLine||m.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(m.lineHeight||""),I=Number.isFinite(F)&&F>0?F:null,$=Number.parseFloat(m.marginBottom||"0")||0,_=Number.parseFloat(m.letterSpacing||"0"),V=Number.isFinite(_)?_:0,Z=(m.hyphens||m.webkitHyphens||"").toLowerCase();return{chars:E,fontSizePx:k,fontWeight:w,isItalic:v,isUnderline:O,lineHeightPx:I,marginBottomPx:$,letterSpacingPx:V,textAlign:m.textAlign||"start",hyphenAuto:Z==="auto"}}),g=xn(p,r,n);_e=g.hasProse,se=g.fontSizePx,_n(o,r,se,i),t&&q("epubCss",{hasProse:g.hasProse,fontSizePx:g.fontSizePx,fontWeight:g.fontWeight,fontItalic:g.fontItalic,fontUnderline:g.fontUnderline,textShadow:g.textShadow,lineHeight:g.lineHeight,paragraphSpacingEm:g.paragraphSpacingEm,letterSpacingEm:g.letterSpacingEm,textAlign:g.textAlign,hyphenation:g.hyphenation,zoomScale:r})}function J(){if(C&&document.body.contains(C))return P=document.getElementById("bf-page-frame"),C;let t=document.getElementById("bf-reader-content");if(t)return C=t,t.classList.add("bookflow-reader-prose"),P=document.getElementById("bf-page-frame"),t;let i=document.createElement("div");i.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return i.appendChild(o),document.body.appendChild(i),P=i,C=o,Wn(o),We(),o}function Wn(t){let i=t.querySelectorAll("p, li, dd, dt, blockquote"),o=[];for(let n=0;n<i.length;n++){let c=i[n];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let p=c.children[0],g=p.tagName.toLowerCase();if(g!=="small"&&g!=="sup"&&g!=="sub"&&g!=="font")continue;let b=(p.textContent||"").replace(/\s+/g," ").trim().length;b<Math.floor(u*.92)||o.push({el:p,tag:g,len:b})}let r=0;for(;r<o.length;){let n=o[r].tag,c=r+1,u=o[r].len;for(;c<o.length&&o[c].tag===n;)o[c].len>u&&(u=o[c].len),c++;if(Nn(n,c-r,u,!1))for(let p=r;p<c;p++){let g=o[p].el,b=g.parentNode;if(b){for(;g.firstChild;)b.insertBefore(g.firstChild,g);b.removeChild(g)}}r=c}}function Dn(){if(A&&A.parentNode===document.body)return A;let t=document.getElementById("bf-end-spacer");if(t)return A=t,t;let i=document.createElement("div");return i.id="bf-end-spacer",i.setAttribute("aria-hidden","true"),i.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(i),A=i,i}function zn(){if(y&&y.parentNode)return y;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),y=t,t}function Vn(){if(M&&M.parentNode)return M;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),M=t,t}function ne(t,i){let o=t.querySelectorAll(`span[${i}]`);o.length!==0&&(o.forEach(r=>{let n=r.parentNode;if(n){if(i==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){n.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)n.insertBefore(r.firstChild,r);n.removeChild(r)}}),t.normalize())}function xt(t,i){let o=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),n=r.nextNode();for(;n;){let c=n.parentElement;c&&n.nodeValue&&n.nodeValue.trim().length>0&&!c.closest(i)&&o.push(n),n=r.nextNode()}return o}function qn(t,i){if(ne(t,"data-bf-glossary"),!i||i==="[]")return;let o=[];try{let c=JSON.parse(i);Array.isArray(c)&&(o=c)}catch{return}let r=nn(o);if(r.length===0)return;let n=xt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of n){let u=c.nodeValue||"",p=on(u,r);if(p.length===1&&p[0].ruleId===null)continue;let g=c.parentNode;if(!g)continue;let b=document.createDocumentFragment();for(let m of p)if(m.ruleId===null)m.text&&b.appendChild(document.createTextNode(m.text));else{let E=document.createElement("span");E.setAttribute("data-bf-glossary",m.ruleId),E.setAttribute("data-bf-orig",m.originalText??""),E.className="bf-glossary-term",E.textContent=m.text,b.appendChild(E)}g.replaceChild(b,c)}}let Gn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",De="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Pe(t,i){let o=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let n=r,c=n.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(i&&n.hasAttribute("data-bf-glossary"))return n.getAttribute("data-bf-orig")??(n.textContent||"");let u="";for(let p=0;p<n.childNodes.length;p++)u+=o(n.childNodes[p]);return u};return o(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Un(t){let i=[],o=t.querySelectorAll(Gn);for(let r=0;r<o.length;r++){let n=o[r];n===t||n.closest("script, style, svg")||n.querySelector(De)||i.push(n)}return i}function Yn(t,i){let o=i;for(;o&&o!==t&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE){let r=o,n=r.tagName.toLowerCase();if((n==="p"||n==="blockquote"||n==="li"||n==="dd"||n==="dt"||/^h[1-6]$/.test(n))&&!r.querySelector(De)||n==="div"&&!r.querySelector(De))return r}o=o.parentNode}return null}function Xn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(o=>{let r=o,n=pe.get(r);n&&(r.innerHTML=n.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function Kn(t,i){if(Xn(t),!i||i==="[]")return;let o=[];try{let p=JSON.parse(i);Array.isArray(p)&&(o=p)}catch{return}let r=o.filter(p=>!!(p&&p.enabled!==!1&&p.originalText));if(r.length===0)return;let n=Un(t),c=new Set,u=new Map;for(let p of n){let g=pe.get(p);if(!g){if(g={origHtml:p.innerHTML,origText:Pe(p,!0),elementPath:Ce(p)},!g.origText)continue;pe.set(p,g)}let b=Ie(g.origText),m=u.get(b)??0;u.set(b,m+1);let E=Sn(r,g.elementPath,g.origText,c,m);if(!E)continue;c.add(E.id);let k=Cn(E.editedText),w=document.createDocumentFragment();k.split(`
`).forEach((R,O)=>{O>0&&w.appendChild(document.createElement("br")),R.length>0&&w.appendChild(document.createTextNode(R))}),p.textContent="",p.appendChild(w),p.setAttribute("data-bf-para-edit",E.id),p.classList.add("bf-para-edited")}}function Jn(t,i){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${i})`;let r=parseInt(o.slice(0,2),16),n=parseInt(o.slice(2,4),16),c=parseInt(o.slice(4,6),16);return`rgba(${r}, ${n}, ${c}, ${i})`}function jn(t,i){if(ne(t,"data-bf-ann"),!i||i==="[]")return;let o=[];try{let n=JSON.parse(i);Array.isArray(n)&&(o=n)}catch{return}if(o.length===0)return;let r=xt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let n of o){let c=(n.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let p=r[u],g=p.nodeValue||"",b=g.indexOf(c);if(b===-1)continue;let m=p.parentNode;if(!m)break;let E=document.createDocumentFragment(),k=b>0?document.createTextNode(g.slice(0,b)):null;k&&E.appendChild(k);let w=document.createElement("span");w.setAttribute("data-bf-ann",n.id),w.className=`bf-ann bf-ann-${n.style||"fill"}`,n.style==="underline"?(w.style.borderBottom=`2px solid ${n.colorHex||"#F59E0B"}`,w.style.paddingBottom="1px"):n.style==="strike"?(w.style.textDecoration="line-through",w.style.textDecorationColor=n.colorHex||"#F59E0B",w.style.textDecorationThickness="2px"):n.style==="wavy"?(w.style.textDecoration="underline wavy",w.style.textDecorationColor=n.colorHex||"#F59E0B"):(w.style.backgroundColor=Jn(n.colorHex||"#FACC15",.34),w.style.borderRadius="3px",w.style.padding="0 1px"),n.note&&n.note.trim().length>0&&w.setAttribute("data-bf-has-note","1"),w.textContent=g.slice(b,b+c.length),E.appendChild(w);let v=b+c.length<g.length?document.createTextNode(g.slice(b+c.length)):null;v&&E.appendChild(v),m.replaceChild(E,p);let R=[];k&&k.nodeValue&&k.nodeValue.trim().length>0&&R.push(k),v&&v.nodeValue&&v.nodeValue.trim().length>0&&R.push(v),r.splice(u,1,...R);break}}}function Zn(t,i,o){if(ne(t,"data-bf-bionic"),ne(t,"data-bf-firstword"),!i&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(n=>{let c=document.createTreeWalker(n,NodeFilter.SHOW_TEXT),u=[],p=c.nextNode();for(;p;){let b=p.parentElement;b&&p.nodeValue&&p.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(p),p=c.nextNode()}let g=!1;for(let b of u){let m=b.nodeValue||"",E=b.parentNode;if(!E)continue;let k=m.split(/(\s+)/),w=document.createDocumentFragment(),v=!1;for(let R of k){if(!R||/^\s+$/.test(R)){w.appendChild(document.createTextNode(R));continue}let O=R.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!g&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(R)){g=!0,v=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=R,w.appendChild(F);continue}if(i&&O){v=!0;let F=O[1],I=O[2],$=O[3],_=I.length<=3?1:Math.ceil(I.length*.48);F&&w.appendChild(document.createTextNode(F));let V=document.createElement("span");V.setAttribute("data-bf-bionic","1"),V.style.fontWeight="700",V.textContent=I.slice(0,_),w.appendChild(V),w.appendChild(document.createTextNode(I.slice(_)+$));continue}w.appendChild(document.createTextNode(R))}v&&E.replaceChild(w,b)}})}function Qn(t){We();for(let o of Me)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function eo(t,i,o){t.querySelectorAll("[style]").forEach(n=>{let c=n;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(o)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(i){let p=(c.style.color||"").trim().toLowerCase();(p==="black"||p==="#000"||p==="#000000"||p.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function to(t,i){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let n=r;if(!(n.hasAttribute("data-bf-ann")||n.hasAttribute("data-bf-bionic")||n.hasAttribute("data-bf-firstword"))&&!n.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(i){let c=we.get(n);c&&(c.margin?n.style.setProperty("margin",c.margin):(c.marginTop&&n.style.setProperty("margin-top",c.marginTop),c.marginBottom&&n.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&n.style.setProperty("line-height",c.lineHeight),we.delete(n))}else{if(we.has(n)||we.set(n,{lineHeight:n.style.getPropertyValue("line-height"),marginTop:n.style.getPropertyValue("margin-top"),marginBottom:n.style.getPropertyValue("margin-bottom"),marginLeft:n.style.getPropertyValue("margin-left"),marginRight:n.style.getPropertyValue("margin-right"),margin:n.style.getPropertyValue("margin")}),n.style.removeProperty("line-height"),n.style.getPropertyValue("margin")){let c=n.style.getPropertyValue("margin-left"),u=n.style.getPropertyValue("margin-right");n.style.removeProperty("margin"),c&&n.style.setProperty("margin-left",c),u&&n.style.setProperty("margin-right",u)}n.style.removeProperty("margin-top"),n.style.removeProperty("margin-bottom")}})}function yt(t){let i={...t};delete i.targetPage,delete i.scrollToEnd,ee=i,h+=1;let o=l;t.mode&&(l=t.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":t.mode);let r=document.documentElement,n=J(),c=zn(),u=Vn(),p=t.customFontsCss||"";p!==te&&(u.textContent=p,te=p);let g=!!(t.usePublisherStyles??!0);T!==g&&(Qn(g),T=g,B=null),gt!==g&&($n(),c.textContent="",B=null,bt(!1,g));let{vw:b,vh:m}=z(),E=Math.max(4,Number(t.marginHorizontalPx??24)),k=Math.max(4,Number(t.marginVerticalPx??24)),w=Math.max(4,Number(t.marginLeftPx??E)),v=Math.max(4,Number(t.marginRightPx??E)),R=Math.max(4,Number(t.marginTopPx??k)),O=Math.max(4,Number(t.marginBottomPx??k));W=Math.round((R+O)/2),X=w,K=R,ie=O;let F=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),I=Math.max(.7,Math.min(2,Number(t.fontScale??1))),$=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),_=B??(B=ht()),V=lt(F,I,$,_),Z=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",re=!!t.isEpubDefault,ve=Math.max(300,Math.min(800,Number(t.fontWeight??400))),co=re?null:dn(Z),Pt=mn(ve,co),Xe=!!(t.fontItalic??!1),Ct=!!(t.fontUnderline??!1),uo=!!(t.textShadow??!1),mo=!!(t.fontSmoothing??!0),fo=!!(t.fontLigatures??!0),go=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),po=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),ho=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),bo=Math.max(-.05,Math.min(.6,Number(t.wordSpacingEm??0))),xo=Number(t.condensePercent??100),St=!!(t.hangingPunctuation??!1),yo=sn(t.dropCapMode),Tt=t.textAlign||"epub-default",vt=Tt!=="epub-default",be=!!(t.preservePublisherTypography??(re&&g)),Eo=t.backgroundColor||"#F7F3EA",wo=t.textColor||"#231F1A",Mo=t.linkColor||"#1D4ED8",me=!!(t.isDarkTheme??!1),Ke=!!(t.overridePublisherColors??!0),Po=!!(t.hyphenation??!1),Le=typeof t.indentFirstLineEm=="number"&&Number.isFinite(t.indentFirstLineEm)?Math.max(0,Math.min(3,t.indentFirstLineEm)):t.indentFirstLine?1.5:0,Co=!!(t.trimBlankLines??!1),So=!!(t.twoColumnOnWide??!1),Je=!!(t.invertImageInDarkMode??!1),je=!!(t.transparentImageBackground??!1),To=!!(t.hasBackgroundTexture??!1),Lt=Gt({viewportWidthPx:b,marginLeftPx:w,marginRightPx:v,twoColumnOnWide:So});r.style.setProperty("--bf-bg",Eo),r.style.setProperty("--bf-fg",wo),r.style.setProperty("--bf-link",Mo),r.style.setProperty("--bf-font-family",Z),r.style.setProperty("--bf-font-size",`${V}px`),r.style.setProperty("--bf-font-weight",String(Pt)),r.style.setProperty("--bf-line-height",String(go)),r.style.setProperty("--bf-para-gap",`${po}em`),r.style.setProperty("--bf-letter-spacing",`${ho}em`),r.style.setProperty("--bf-word-spacing",`${bo}em`),r.style.setProperty("--bf-margin-h",`${E}px`),r.style.setProperty("--bf-margin-v",`${k}px`),r.style.setProperty("--bf-text-align",vt?Tt:"start");let ke=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",H=Ut({condensePercent:xo,viewportWidthPx:b,marginLeftPx:w,marginRightPx:v,columnWidthPx:Lt.columnWidthPx,columnGapPx:Lt.columnGapPx,isColumnPaged:ke});Q=H.scale;let kt=H.active?`transform: scaleX(${H.scale.toFixed(4)}) !important; transform-origin: left top !important;`:"",vo=H.active?`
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
      }`:"";n.style.transform="",P&&(P.style.height=""),U="";let Lo=Ke?`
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
      }`:"",Rt=ke?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${b}px !important;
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
        padding: ${R}px ${H.layoutPaddingRightPx}px ${O}px ${H.layoutPaddingLeftPx}px !important;
        column-width: ${H.layoutColumnWidthPx}px !important;
        column-gap: ${H.layoutColumnGapPx}px !important;
        column-fill: auto !important;
        width: ${H.active?`${H.layoutContainerWidthPx}px`:"auto"} !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
        ${kt}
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
        ${kt}
      }`,ko=Math.max(160,Math.floor(m)-R-O-24),Ze=ke?`${H.layoutColumnWidthPx}px`:"100%",At=To?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",xe=re?"":"font-family: var(--bf-font-family) !important;",Nt=pn(re),Re="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let G=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(G)){let fe=typeof G[0]?.bodyFontFamilyCss=="string"?G[0].bodyFontFamilyCss:"";Re=hn(G,re,fe)}}catch{Re=""}let Ft=vt?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",It=bn(Po),Ro=Xe?"font-style: italic !important;":"font-style: normal !important;",Bt=Xe?"font-style: italic !important;":"",Ot=Ct?"text-decoration: underline !important;":"text-decoration: none;",$t=rn(uo,me),ye=an(mo,fo),_t=typeof CSS<"u"&&typeof CSS.supports=="function"&&CSS.supports("hanging-punctuation","first"),Ao=un(St,_t,Le>.001),No=ln(yo);St&&!_t&&Le<=.001?n.querySelectorAll("p, blockquote").forEach(G=>{cn(G.textContent||"")?G.setAttribute("data-bf-hang-quote","1"):G.removeAttribute("data-bf-hang-quote")}):n.querySelectorAll("[data-bf-hang-quote]").forEach(G=>{G.removeAttribute("data-bf-hang-quote")});let Fo=Le>0?`#bf-reader-content p { text-indent: ${Number(Le.toFixed(2))}em !important; }`:"",Io=Co?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Bo=Math.abs($-_)>.03?`font-size: ${($/_*100).toFixed(2)}%;`:"",Oo=wn(_e),$o=Mn(xe,Bt,Ct),_o=be?`
      html {
        ${Bo}
      }
      html, body {
        ${At}
        color: var(--bf-fg);
        ${ye}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Rt}
      #bf-reader-content {
        ${ye}
      }
      ${Oo}
      ${Nt}
      ${Ft}
      ${It}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${$t}
      ${Re}
      `:`
      html, body {
        ${At}
        color: var(--bf-fg);
        ${xe}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        word-spacing: var(--bf-word-spacing);
        ${ye}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Rt}
      #bf-reader-content {
        ${xe}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        word-spacing: var(--bf-word-spacing);
        ${ye}
        ${Ot}
      }
      #bf-reader-content p,
      ${Be},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${xe}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        word-spacing: var(--bf-word-spacing) !important;
        ${ye}
        ${Ro}
        ${Ot}
      }
      ${$o}
      ${Nt}
      ${Ft}
      ${It}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${g?"":xe}
        ${Bt}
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
      ${$t}
      ${Re}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${_o}
      ${Fo}
      ${Io}
      ${Ao}
      ${No}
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
        max-width: ${Ze} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${ko}px !important;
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
        max-width: ${Ze} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Ze} !important;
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
      ${vo}
      ${Lo}
    `;let Ht=`${me}:${Ke}`;Ht!==ce&&(eo(n,me,Ke),ce=Ht),pt!==be&&(to(n,be),pt=be),Hn(V,$,_,be);let Qe=t.paragraphEditsJson||"[]",et=t.glossaryJson||"[]",tt=t.annotationsJson||"[]",Wt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Dt=Qe!==ut;Dt&&(ne(n,"data-bf-bionic"),ne(n,"data-bf-firstword"),ne(n,"data-bf-ann"),ne(n,"data-bf-glossary"),Kn(n,Qe),ut=Qe);let zt=Dt||et!==ue,Vt=zt||tt!==dt,Ho=Vt||Wt!==mt;zt&&(qn(n,et),ue=et),Vt&&(jn(n,tt),dt=tt),Ho&&(Zn(n,!!t.bionicReading,!!t.highlightFirstWord),mt=Wt);let nt=`${me}:${je}:${Je}`,qt=je||me&&Je;if(nt!==$e&&(qt||ft)){$e=nt,ft=qt;let G=h;tn(n,{transparentImageBackground:je,invertImageInDarkMode:Je,isDarkTheme:me},()=>{if(G!==h)return;let fe=Ae(Y,D);de(fe?Number.MAX_SAFE_INTEGER:x,!1,fe)})}else $e=nt;!ke&&!t.scrollToEnd&&(o!==l||t.targetPage===0)&&window.scrollTo(0,0);let ot=document.fonts;if(!re&&ot&&typeof ot.load=="function"){let G=Z.split(",")[0]?.trim()||"Literata",fe=Xe?"italic ":"";ot.load(`${fe}${Pt} ${V}px ${G}`).catch(()=>{})}no(h),oo(n,h)}function no(t){let i=document.fonts;!i||!i.ready||i.status==="loaded"||i.ready.then(()=>{if(t!==h)return;let o=Ae(Y,D);de(o?Number.MAX_SAFE_INTEGER:x,!o,o),q("fontsSettled",{epoch:t})}).catch(()=>{})}function oo(t,i){t.querySelectorAll("img").forEach(r=>{let n=r;if(n.hasAttribute("decoding")||(n.decoding="async"),n.complete||n.dataset.bfLoadBound==="1")return;n.dataset.bfLoadBound="1";let c=()=>{if(i!==h)return;let u=Ae(Y,D);de(u?Number.MAX_SAFE_INTEGER:x,!1,u)};n.addEventListener("load",c,{once:!0}),n.addEventListener("error",c,{once:!0})})}function de(t,i=!1,o=!1,r){let n=performance.now(),{vw:c,vh:u}=z(),p=J(),g=Dn();g.style.display="none";let b=1,m=0,E=[],k=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=Q!==1?Yt(p.scrollWidth,c,Q):Math.max(c,document.documentElement.scrollWidth,p.scrollWidth);b=Xt(F,c),E=[];let I=o?Math.max(0,b-1):t??x;if(t===void 0&&!o&&r&&r.isConnected){let $=Ge(r),_=Math.max(0,$.left+(window.scrollX||0));I=Math.floor((_+2)/c)}m=ae(I,b),g.style.display="block",g.style.left=`${Kt(b,c)}px`,window.scrollTo({left:m*c,top:0,behavior:"auto"})}else{let F=Math.max(u,document.documentElement.scrollHeight,p.scrollHeight);if(E=[],b=Math.max(1,Math.ceil(F/u)),o){let I=Math.max(0,F-u);window.scrollTo({top:I,left:0,behavior:"auto"}),m=Math.max(0,b-1)}else if(typeof t=="number"&&t>0){let I=ae(t,b),$=Math.max(0,F-u),_=I>=b-1?$:I*u;window.scrollTo({top:_,left:0,behavior:"auto"}),m=I}else m=ae(Math.round((window.scrollY||0)/u),b)}let w=`${l}:${b}:${Math.round(c*100)}x${Math.round(u*100)}:${E.length}:${E[E.length-1]??0}`;if(i&&w===U&&!o)return;U=w,d+=1,f=b,x=m;let v=Math.round((performance.now()-n)*100)/100,R=p.querySelector("p")||p,O=window.getComputedStyle(R);q("layout",{mode:l,layoutVersion:d,pageCount:f,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:v,layoutCacheHit:k,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),oe()}function Ce(t){let i=[],o=t,r=J();for(;o&&o!==r&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let n=o,c=n.parentNode.children,u=0;for(let p=0;p<c.length;p++)if(c[p]===n){u=p;break}i.unshift(`${n.tagName.toLowerCase()}[${u}]`)}o=o.parentNode}return i.join("/")||"root"}let ro="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",ao="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function ze(t,i,o){let r=t.querySelectorAll(ro),n=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(o*.4,K+4)),u=Math.max(4,Math.min(i*.4,X+4));for(let p=0;p<r.length;p++){let g=r[p],b=g.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&g.querySelector(ao))continue;let m=g.getBoundingClientRect();if(!(m.width<=0||m.height<=0)){if(n){if(m.right>u&&m.left<i-4&&m.bottom>0&&m.top<o)return g}else if(m.bottom>c&&m.top<o-4)return g}}return null}function io(){let t=J(),{vw:i,vh:o}=z(),r=Math.min(i-24,Math.max(48,X+16)),n=Math.min(o-24,K+28),c="",u="root",p,g=ze(t,i,o);if(g)u=Ce(g),g.id&&(p=g.id),c=(g.textContent||"").trim();else{let w=document.elementFromPoint(r,n);w&&w!==t&&t.contains(w)&&(u=Ce(w),w.id&&(p=w.id),c=(w.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),m=b.slice(0,64),E=b.slice(64,96),k=f<=1?0:Math.min(1,Math.max(0,x/(f-1)));if(l==="VERTICAL_SCROLL"){let w=Math.max(0,document.documentElement.scrollHeight-o);k=w<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/w))}return{elementPath:u,elementId:p,textOffset:0,quotePrefix:"",quoteExact:m,quoteSuffix:E,chapterProgress:k}}function oe(){N=io();let{vw:t,vh:i}=z();q("location",{anchor:N,progressInChapter:N.chapterProgress,pageHint:{index:x,pageCount:f,layoutVersion:d,viewportWidth:Math.round(t),viewportHeight:Math.round(i)}})}function Ve(t){let{vw:i,vh:o}=z();if(x=ae(t,f),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*i,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-o),n=x>=f-1?r:x*o;window.scrollTo({top:n,left:0,behavior:"auto"})}oe()}function so(t){if(!t||t==="root")return null;let i=J(),o=t.split("/").filter(Boolean);for(let r of o){let n=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!n)return null;let c=Number.parseInt(n[2],10),u=i.children[c];if(!u)return null;i=u}return i}function qe(t){let i=(t||"").trim();if(!i)return null;let o=document.getElementById(i);if(o)return o;let r=i;try{r=decodeURIComponent(i)}catch{r=i}if(r!==i){let p=document.getElementById(r);if(p)return p}let n=document.getElementsByName(i)[0]||(r!==i?document.getElementsByName(r)[0]:void 0);if(n)return n;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let p=0;p<u.length;p++){let g=u[p],b=g.getAttribute("id");if(b&&b.toLowerCase()===c)return g;let m=g.getAttribute("name");if(m&&m.toLowerCase()===c)return g}return null}function Ge(t){let i=t.getBoundingClientRect();if(i.width>0||i.height>0)return i;let o=t.getClientRects()[0];if(o&&(o.width>0||o.height>0))return o;let r=t.parentElement;for(;r&&r!==document.body;){let n=r.getBoundingClientRect();if(n.width>0||n.height>0)return n;r=r.parentElement}return i}function he(t,i="center",o){let{vw:r,vh:n}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=Ge(t),u=Math.max(0,c.left+(window.scrollX||0)),p=ae(Math.floor((u+2)/r),f);Ve(p)}else if(i==="start"){let c=Math.max(0,document.documentElement.scrollHeight-n),u=Ge(t).top,p=typeof o=="number"&&Number.isFinite(o)?o:Math.max(0,K),g=jt({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:p,maxScrollY:c});window.scrollTo({top:g,left:0,behavior:"auto"}),oe()}else t.scrollIntoView({behavior:"auto",block:"center"}),oe()}function lo(t){let i=t.align==="start"?"start":"center",o=(t.fragment?qe(t.fragment):null)||(t.elementId?qe(t.elementId):null)||(t.elementPath?so(t.elementPath):null);if(!o){if(S=null,L=null,typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:n}=z(),c=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),oe()}else f>1&&Ve(Math.round(t.chapterProgress*(f-1)));return}let r=i==="start"&&S&&S===o&&typeof L=="number"&&Number.isFinite(L)?L:void 0;S=null,L=null,he(o,i,r)}function Ue(t){try{let i=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!i||typeof i!="object"||Jt(s,i.sessionId))return;switch(i.type){case"applyStyle":{Y=!!i.payload?.scrollToEnd,D=!1;let o=i.payload?.targetPage==null&&!Y,{vw:r,vh:n}=z(),c=J(),u=l==="VERTICAL_SCROLL",p=u&&window.scrollY||0,g=u?Math.max(0,document.documentElement.scrollHeight-n):0,b=o?ze(c,r,n):null,m=b&&u&&p>0?b.getBoundingClientRect().top:void 0;yt(i.payload||{});let E=l==="VERTICAL_SCROLL";if(o&&b&&b.isConnected&&E&&u&&p>0){let{vh:k}=z(),w=Math.max(0,document.documentElement.scrollHeight-k),v=m!==void 0?b.getBoundingClientRect().top-m:void 0,R=at({oldScrollY:p,oldMaxScroll:g,newMaxScroll:w,anchorDeltaPx:v});window.scrollTo({top:R,left:0,behavior:"auto"}),S=b,L=m??null}else o&&b&&b.isConnected?(S=b,L=null):(S=null,L=null);de(i.payload?.targetPage,!1,Y,o?b:null);break}case"measure":de(i.payload?.targetPage);break;case"goToPage":Y=!1,Ve(Number(i.payload?.index??0));break;case"goToEnd":{Y=!0,D=!1;let{vh:o}=z(),r=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,f-1),oe();break}case"goToAnchor":lo(i.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),q("selection",{active:!1,text:""});break}case"chapterEnter":{let o=J(),r=Math.max(150,Math.min(1200,Number(i.payload?.durationMs??320))),n=Pn(l,i.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${n} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{q("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ue),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ue):window.BookFlowBridge.onmessage=Ue);let Et='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',le=null;document.addEventListener("click",t=>{let i=t.target;if(!i)return;let o=i.closest("[data-bf-ann]");if(o){let v=o.getAttribute("data-bf-ann");if(v){q("annotationTapped",{id:v});return}}let r=i.closest("a[href]");if(!r)return;let n=r.getAttribute("href")||"",c=An(n,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,p=(r.textContent||"").trim(),g=qe(c),m=!Rn(u)&&!!r.parentElement?.closest(Et),E=!!(g&&!g.closest(Et));if(Ln(u,p,c,m,E)){t.preventDefault(),t.stopPropagation(),g?he(g):le&&le.isConnected&&he(le);return}if(kn(u,p,c)&&g&&!m){t.preventDefault(),t.stopPropagation(),le=r;let v=g.closest("aside, li, p, div")||g,R=Pe(v,!1).slice(0,1600)||(v.textContent||"").trim().slice(0,1600),{vw:O,vh:F}=z(),I=rt(r.getBoundingClientRect(),O,F);q("footnoteTapped",{href:n,label:p||"Footnote",inlineHtml:R,bounds:I});return}g?(t.preventDefault(),t.stopPropagation(),he(g)):m&&le&&le.isConnected&&(t.preventDefault(),t.stopPropagation(),he(le))}),document.addEventListener("contextmenu",t=>{let i=window.getSelection();if(i&&i.toString().trim().length>0)return;let o=t.target,r=o?.closest("[data-bf-glossary]");if(r&&r.closest("#bf-reader-content")){t.preventDefault(),t.stopPropagation(),q("editProvenance",{kind:"glossary",id:r.getAttribute("data-bf-glossary")||"",original:(r.getAttribute("data-bf-orig")||"").slice(0,320),current:(r.textContent||"").slice(0,320)});return}let n=o?.closest("[data-bf-para-edit]");if(n&&n.closest("#bf-reader-content")){t.preventDefault(),t.stopPropagation();let m=pe.get(n);q("editProvenance",{kind:"paragraph",id:n.getAttribute("data-bf-para-edit")||"",original:(m?.origText||"").slice(0,640),current:(n.textContent||"").slice(0,640)});return}let c=o?.closest("img");if(!c||!c.closest("#bf-reader-content"))return;let u=c.getAttribute("data-bf-orig-src")||c.currentSrc||c.getAttribute("src")||"";if(!u)return;t.preventDefault(),t.stopPropagation();let g=c.closest("figure")?.querySelector("figcaption")?.textContent?.trim()||"",b=(c.getAttribute("alt")||"").trim();q("imageLongPressed",{src:u.slice(0,1024),alt:b.slice(0,320),caption:g.slice(0,640)})}),window.addEventListener("touchstart",()=>{D=!0,Y=!1,S=null,L=null},{passive:!0});let Se=null,wt=-1;window.addEventListener("scroll",()=>{Se!==null&&window.clearTimeout(Se);let t=l==="VERTICAL_SCROLL"?200:120;Se=window.setTimeout(()=>{Se=null;let{vw:i,vh:o}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let r=ae(Math.round((window.scrollX||0)/i),f),n=r*i;Math.abs((window.scrollX||0)-n)>2&&window.scrollTo({left:n,top:0,behavior:"auto"}),r!==x&&(x=r,oe())}else if(l==="VERTICAL_SCROLL"){let r=Math.round(window.scrollY||0),n=ae(Math.round(r/o),f),c=n!==x;c&&(x=n),(c||Math.abs(r-wt)>=8)&&(wt=r,oe())}},t)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,B=null;let{vw:t,vh:i}=z(),o=J(),r=l==="VERTICAL_SCROLL",n=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-i):0,u=r&&n>0||!r&&x>0?ze(o,t,i):null,p=r&&u?u.getBoundingClientRect().top:void 0;if(ee&&yt(ee),r&&n>0){let{vh:g}=z(),b=Math.max(0,document.documentElement.scrollHeight-g),m=u&&u.isConnected&&p!==void 0?u.getBoundingClientRect().top-p:void 0,E=at({oldScrollY:n,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:m});window.scrollTo({top:E,left:0,behavior:"auto"})}de(r||u?void 0:x,!u,!1,u)},80)},{passive:!0});let Ye=null;document.addEventListener("selectionchange",()=>{Ye!==null&&window.clearTimeout(Ye),Ye=window.setTimeout(()=>{let t=window.getSelection(),i=t?t.toString().trim():"";if(!i||!t||t.rangeCount===0){q("selection",{active:!1,text:""});return}let o=t.getRangeAt(0),r=o.getBoundingClientRect(),{vw:n,vh:c}=z(),u=rt(r,n,c),p=J(),g=Yn(p,o.commonAncestorContainer),b=null;if(g){let m=pe.get(g),E=m?m.origText:Pe(g,!0),k=Pe(g,!1),w=m?m.elementPath:Ce(g);(E||k)&&(b={elementPath:w,originalText:E.slice(0,16e3),currentText:k.slice(0,16e3)})}q("selection",{active:!0,text:i.slice(0,1200),rect:u,paragraph:b})},90)});async function Mt(){J();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(i=>window.setTimeout(i,160))]),bt(),q("ready",{schema:a})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Mt()},{once:!0}):Mt()})();})();
