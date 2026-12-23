(()=>{function Zt(e){let a=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,s=Math.max(120,Math.round(a*1e3)/1e3),l=Math.max(0,Math.floor(e.marginLeftPx)),u=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&s>=700){let x=Math.max(16,l+u),m=Math.max(120,Math.round((s-l-u-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:m,columnGapPx:x,contentMaxWidthPx:m}}let h=Math.max(120,Math.round((s-l-u)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:h,columnGapPx:l+u,contentMaxWidthPx:h}}function Qt(e){let a=Number.isFinite(e.condensePercent)?Number(e.condensePercent):100,s=Math.min(125,Math.max(75,Math.round(a/5)*5)),l=s/100,u=1/l,h=s!==100,x=e.columnWidthPx+e.marginLeftPx+e.marginRightPx,m=Number.isFinite(e.viewportWidthPx)&&Number(e.viewportWidthPx)>0?Number(e.viewportWidthPx):x,y=h?Math.round(e.columnWidthPx*u*1e3)/1e3:e.columnWidthPx,M=h?Math.round(e.columnGapPx*u*1e3)/1e3:e.columnGapPx,P=h?Math.round(m*u*1e3)/1e3:m,C=h&&l<1?`${(l*100).toFixed(4)}%`:"100%";return{active:h,condensePercent:s,scale:l,invScale:u,wrapperWidthPct:h?Math.round(100/l*1e4)/1e4:100,layoutContainerWidthPx:P,layoutPaddingLeftPx:h?Math.round(e.marginLeftPx*u*1e3)/1e3:e.marginLeftPx,layoutPaddingRightPx:h?Math.round(e.marginRightPx*u*1e3)/1e3:e.marginRightPx,layoutColumnWidthPx:y,layoutColumnGapPx:M,mediaMaxWidthCss:C}}function en(e,a,s){let l=Math.max(1,Number.isFinite(a)?a:1),u=Number.isFinite(s)&&s>0?s:1,h=Number.isFinite(e)?e:l;return Math.max(l,Math.ceil(h*u))}function tn(e,a){let s=Math.max(1,a),u=(Math.max(s,e)-2)/s;return Math.max(1,Math.ceil(u))}function nn(e,a){let s=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),l=Math.max(1,Number.isFinite(a)?a:360);return Math.max(0,Math.round((s*l-1)*1e3)/1e3)}function Ne(e,a){return!!(e&&!a)}function ie(e,a){if(!Number.isFinite(e))return 0;let s=Math.max(0,a-1);return Math.min(s,Math.max(0,Math.round(e)))}function on(e,a){return!e||!a?!0:e!==a}function lt(e,a,s){let l=Math.max(1,a),u=Math.max(1,s),h=P=>Number.isFinite(P)?Math.min(1,Math.max(0,P)):0,x=h(e.left/l),m=Math.max(x,h(e.right/l)),y=h(e.top/u),M=Math.max(y,h(e.bottom/u));return{left:x,top:y,right:m,bottom:M}}function ct(e){let a=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(a===0)return 0;let s=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(s===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let h=s+e.anchorDeltaPx;return Math.min(a,Math.max(0,Math.round(h)))}let l=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),u=Math.min(1,Math.max(0,s/l));return Math.min(a,Math.max(0,Math.round(u*a)))}function rn(e){let a=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(a===0)return 0;let s=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,l=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,u=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(a,Math.max(0,Math.round(s+(l-u))))}function Uo(e,a,s){if(a<4||s<4||e.length<a*s*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,u=0,h=0,x=0,m=0,y=Math.max(1,Math.floor(a/64)),M=Math.max(1,Math.floor(s/64)),P=Math.max(2,Math.floor(a*.04)),C=Math.max(2,Math.floor(s*.04));for(let D=0;D<s;D+=M)for(let K=0;K<a;K+=y){let J=(D*a+K)*4,se=e[J],ee=e[J+1],te=e[J+2];if(e[J+3]<20)continue;let z=Math.max(se,ee,te),ne=Math.min(se,ee,te),T=z===0?0:(z-ne)/z,B=.2126*se+.7152*ee+.0722*te;m++,T>.22&&B>45&&B<225&&x++,(K<P||K>=a-P||D<C||D>=s-C)&&(l++,B>=218&&(T<=.16||z-ne<=16)?u++:B<=36&&(T<=.25||z-ne<=18)&&h++)}if(l===0||m===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let A=u/l,N=h/l,S=x/m,L=A>=.78&&S<.35,Y=N>=.78&&S<.35;return{isTextLikeLightBg:L,isTextLikeDarkBg:Y,borderWhiteRatio:A,borderDarkRatio:N}}function Yo(e){return e.isTextLikeLightBg}function Xo(e,a){let s=new Uint8ClampedArray(e.length);for(let l=0;l<e.length;l+=4){let u=e[l],h=e[l+1],x=e[l+2],m=e[l+3];if(m===0){s[l]=0,s[l+1]=0,s[l+2]=0,s[l+3]=0;continue}let y=Math.max(u,h,x),M=Math.min(u,h,x),P=y-M,C=.2126*u+.7152*h+.0722*x,A=Math.max(255-u,255-h,255-x),N=m;if(a.transparentBg){if(A<=22&&P<=22)N=0;else if(A<85&&P<40){let S=(A-22)/63;N=Math.round(m*Math.min(1,Math.max(0,S)))}}if(a.targetDarkBg&&N>0)if(P<32){let S=Math.min(1,Math.max(0,(235-C)/215)),L=Math.round(135+S*106);u=L,h=L+2,x=Math.min(255,L+6)}else C<90&&(u=Math.min(255,Math.round(u*1.28+18)),h=Math.min(255,Math.round(h*1.28)),x=Math.min(255,Math.round(x*1.28)));s[l]=u,s[l+1]=h,s[l+2]=x,s[l+3]=N}return s}var Ko=24,an=12*1024*1024,Z=new Map,ge=0;function sn(e){if(e.startsWith("blob:")&&typeof URL<"u"&&typeof URL.revokeObjectURL=="function")try{URL.revokeObjectURL(e)}catch{}}function Jo(e,a){let s=Z.get(e);if(s!==void 0&&(ge=Math.max(0,ge-s.length),s!==a&&sn(s),Z.delete(e)),!(a.length>an)){for(;Z.size>=Ko||ge+a.length>an&&Z.size>0;){let l=Z.keys().next().value;if(l===void 0)break;let u=Z.get(l)||"";Z.delete(l),sn(u),ge=Math.max(0,ge-u.length)}Z.set(e,a),ge+=a.length}}function jo(e){let a=2166136261;for(let s=0;s<e.length;s++)a^=e.charCodeAt(s),a=Math.imul(a,16777619);return(a>>>0).toString(36)}function Zo(e,a){return`${a.isDarkTheme?"D":"L"}_${a.transparentImageBackground?"T":"0"}_${a.invertImageInDarkMode?"I":"0"}_${jo(e)}_${e.length}`}function ln(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}function Qo(e){return typeof e.toBlob=="function"&&typeof URL<"u"&&typeof URL.createObjectURL=="function"?new Promise(a=>{e.toBlob(s=>{a(s?URL.createObjectURL(s):e.toDataURL("image/png"))},"image/png")}):Promise.resolve(e.toDataURL("image/png"))}async function er(e,a){if(!e||!a.transparentImageBackground&&!(a.isDarkTheme&&a.invertImageInDarkMode))return{src:e,mode:"original"};if(ln(e))return{src:e,mode:"original"};if(!a.transparentImageBackground)return{src:e,mode:a.isDarkTheme&&a.invertImageInDarkMode?"css-invert":"original"};let s=Zo(e,a),l=Z.get(s);if(l!==void 0)return Z.delete(s),Z.set(s,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let u=await new Promise((N,S)=>{let L=new Image;/^https?:/i.test(e)&&(L.crossOrigin="anonymous"),L.onload=()=>N(L),L.onerror=()=>S(new Error("Image load error")),L.src=e}),h=u.naturalWidth,x=u.naturalHeight;if(h<8||x<8||h>2400||x>2400||h*x>4e6)return{src:e,mode:"original"};let m=Math.min(h,64),y=Math.min(x,64),M=document.createElement("canvas");M.width=m,M.height=y;let P=M.getContext("2d",{willReadFrequently:!0});if(!P)return{src:e,mode:"original"};P.drawImage(u,0,0,m,y);let C=P.getImageData(0,0,m,y),A=Uo(C.data,m,y);if(Yo(A)){let N=document.createElement("canvas");N.width=h,N.height=x;let S=N.getContext("2d",{willReadFrequently:!0});if(!S)return{src:e,mode:"original"};S.drawImage(u,0,0);let L=S.getImageData(0,0,h,x),Y=Xo(L.data,{targetDarkBg:a.isDarkTheme,transparentBg:!0,sourceBgMode:"light"});L.data.set(Y),S.putImageData(L,0,0);let D=await Qo(N);return Jo(s,D),{src:D,mode:"transparent-text"}}return a.isDarkTheme&&a.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Fe=0;function cn(e,a,s){Fe+=1;let l=Fe,u=Array.from(e.querySelectorAll("img"));if(u.length===0)return;let h=a.transparentImageBackground||a.isDarkTheme&&a.invertImageInDarkMode,x=0;for(let m of u){if(m.hasAttribute("decoding")||(m.decoding="async"),m.getAttribute("data-bf-cover")==="true"||m.closest(".bf-cover-page")){m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let y=m.getAttribute("data-bf-orig-src")||m.getAttribute("src")||"";if(!y)continue;if(m.hasAttribute("data-bf-orig-src")||m.setAttribute("data-bf-orig-src",y),!h||ln(y)){m.getAttribute("src")!==y&&m.setAttribute("src",y),m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let M=m.dataset.bfResolvedUrl||m.currentSrc||m.src||y;M&&!M.startsWith("data:image/png")&&!M.startsWith("blob:")&&(m.dataset.bfResolvedUrl=M);let P=m.dataset.bfResolvedUrl||y;x+=1,er(P,a).then(C=>{l!==Fe||!e.contains(m)||(C.mode==="transparent-text"?(m.removeAttribute("data-bf-invert"),m.setAttribute("data-bf-processed","transparent"),m.setAttribute("src",C.src)):C.mode==="css-invert"?(m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y),m.setAttribute("data-bf-invert","true")):(m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y)))}).finally(()=>{x-=1,x===0&&l===Fe&&s&&s()})}}function tr(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var nr=/[\p{L}\p{N}_]/u;function Ie(e){return!!e&&nr.test(e)}function dn(e){return!Array.isArray(e)||e.length===0?[]:e.map((s,l)=>({rule:s,index:l})).filter(({rule:s})=>!!(s&&s.enabled!==!1&&s.originalTerm&&s.originalTerm.length>0)).sort((s,l)=>{let u=l.rule.originalTerm.length-s.rule.originalTerm.length;return u!==0?u:s.index-l.index}).map(({rule:s})=>({rule:s,wholeWord:s.wholeWord!==!1,startsWord:Ie(s.originalTerm[0]),endsWord:Ie(s.originalTerm[s.originalTerm.length-1]),regex:new RegExp(tr(s.originalTerm),s.caseSensitive?"g":"gi")}))}function un(e,a){if(!e||a.length===0)return[{text:e,ruleId:null,originalText:null}];let s=new Array(a.length);for(let h=0;h<a.length;h++)s[h]={start:-1,end:-1,matchedText:""};let l=[],u=0;for(;u<e.length;){let h=-1,x=-1,m=null,y="";for(let M=0;M<a.length;M++){let P=s[M];if(P.start===-2)continue;let C=a[M];if(P.start<u){C.regex.lastIndex=u;let A=C.regex.exec(e),N=!1;for(;A;){let S=A.index,L=S+A[0].length;if(C.wholeWord){let Y=!C.startsWord||S===0||!Ie(e[S-1]),D=!C.endsWord||L>=e.length||!Ie(e[L]);if(!Y||!D){C.regex.lastIndex=S+1,A=C.regex.exec(e);continue}}P.start=S,P.end=L,P.matchedText=A[0],N=!0;break}if(!N){P.start=-2;continue}}(h===-1||P.start<h||P.start===h&&P.end-P.start>x-h)&&(h=P.start,x=P.end,m=C.rule,y=P.matchedText)}if(m===null||h===-1){if(u===0)return[{text:e,ruleId:null,originalText:null}];l.push({text:e.slice(u),ruleId:null,originalText:null});break}h>u&&l.push({text:e.slice(u,h),ruleId:null,originalText:null}),l.push({text:m.replacementTerm??"",ruleId:m.id,originalText:y}),u=Math.max(x,h+1)}return l.length>0?l:[{text:e,ruleId:null,originalText:null}]}function ft(e,a,s=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),h=Math.max(.7,Math.min(2,Number.isFinite(a)?a:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),m=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(x-m)>.03?x/m:1;return Math.round(u*h*y*10)/10}function fn(e,a){return e?`#bf-reader-content { text-shadow: ${a?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function mn(e,a=e){return`text-rendering: auto; font-kerning: normal; ${a?"font-variant-ligatures: common-ligatures contextual;":"font-variant-ligatures: none;"} ${e?"font-optical-sizing: auto;":"font-optical-sizing: none;"}`}function gn(e){let a=(e||"").trim().toLowerCase();return a==="clamp"?"clamp":a==="off"?"off":"original"}function pn(e){return e==="off"?`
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
      #bf-reader-content .drop_cap,
      #bf-reader-content .first-letter,
      #bf-reader-content .initial-cap,
      #bf-reader-content .has-dropcap,
      #bf-reader-content p.dropcap::first-letter,
      #bf-reader-content p.drop-cap::first-letter,
      #bf-reader-content p.drop_cap::first-letter,
      #bf-reader-content p.first-letter::first-letter,
      #bf-reader-content p.initial-cap::first-letter,
      #bf-reader-content p.has-dropcap::first-letter,
      #bf-reader-content p[data-bf-dropcap="1"]::first-letter {
        font-size: clamp(1.8em, 2.2em, 44px) !important;
        line-height: 0.9 !important;
        max-height: 2.6em !important;
        margin-right: 0.08em !important;
      }`:""}var or=/^[\s]*[“"‘'「『«„]/;function hn(e){return e?or.test(e):!1}function bn(e,a,s){return e?a||s?"#bf-reader-content p, #bf-reader-content blockquote { hanging-punctuation: first allow-end last; }":`
    #bf-reader-content p, #bf-reader-content blockquote {
      hanging-punctuation: first allow-end last;
    }
    #bf-reader-content p[data-bf-hang-quote="1"],
    #bf-reader-content blockquote[data-bf-hang-quote="1"] {
      text-indent: -0.44em !important;
      padding-left: 0.44em !important;
    }`:""}var rr=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function xn(e){if(!e)return null;let a=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let s of rr)if(s.pattern.test(a))return s.weights;return null}function yn(e,a){let s=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!a||a.length===0)return s;let l=a[0],u=Math.abs(s-l);for(let h=1;h<a.length;h++){let x=a[h],m=Math.abs(s-x);(m<u||m===u&&x<l)&&(l=x,u=m)}return l}function En(e){if(!e)return!1;let a=/text-shadow\s*:\s*([^;!}]+)/gi,s=a.exec(e);for(;s;){let l=s[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;s=a.exec(e)}return!1}function ut(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var ar=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function wn(e,a,s){if(s)return!1;let l=ut(e),u=ut(a);return l==="epub-default"?!0:u==="epub-default"?l==="left":l===u}function Mn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function dt(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function ir(e){let a=String(e||"").replace(/\s+/g," ").trim();if(!a||/[{};<>]/.test(a)||a.startsWith("@"))return null;let s=a.toLowerCase();if(s==="html"||s===":root")return null;if(s==="body"||s==="html body")return"html body #bf-reader-content";if(a.includes("#bf-reader-content"))return a;let l=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,x,m,y]=l;return y?`${x} ${m} #bf-reader-content ${y.trim()}`:`${x} ${m} #bf-reader-content`}let u=a.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(u){let[,x,m]=u;return m?`html ${x} #bf-reader-content ${m.trim()}`:`html ${x} #bf-reader-content`}let h=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(h){let[,x,m]=h;return m?`${x} body #bf-reader-content ${m.trim()}`:`${x} body #bf-reader-content`}return`html body #bf-reader-content ${a}`}function Pn(e,a,s){if(!Array.isArray(e)||e.length===0)return"";let l=dt(s),u=[],h=new Set;for(let M of e){if(!M||!Array.isArray(M.selectors)||M.selectors.length===0)continue;let P="";if(M.mode==="keep"){if(a||M.isBodyRole)continue;P=dt(M.originalFontFamilyCss)}else M.mode==="body"?P=a?l:"var(--bf-font-family)":M.mode==="replace"&&(P=dt(M.fontFamilyCss));if(!P)continue;let C=new Set,A=[];for(let N of M.selectors){let S=ir(N);S&&!C.has(S)&&(C.add(S),A.push(S),M.isBodyRole||h.add(S.toLowerCase()))}A.length!==0&&u.push({rule:M,scoped:A,targetValue:P})}let x=[],m=[];for(let M of u){let P=M.rule.isBodyRole?M.scoped.filter(A=>!h.has(A.toLowerCase())):M.scoped;if(P.length===0)continue;let C=`${P.join(`,
      `)} {
        font-family: ${M.targetValue} !important;
      }`;M.rule.isBodyRole?x.push(C):m.push(C)}let y=[...x,...m];return y.length===0?"":`
      ${y.join(`
      `)}`}function Cn(e){let a=e?"auto":"none",s=ar;return`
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
      }`}function Ee(e){if(e.length===0)return 0;let a=[...e].sort((u,h)=>u.value-h.value),s=a.reduce((u,h)=>u+Math.max(1,h.weight),0),l=0;for(let u of a)if(l+=Math.max(1,u.weight),l>=s/2)return u.value;return a[a.length-1].value}function Sn(e,a=1,s=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),u=e.reduce((T,B)=>T+Math.max(0,B.chars),0);if(e.length===0||u<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:s,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let h=e.filter(T=>Number.isFinite(T.fontSizePx)&&T.fontSizePx>0).map(T=>({value:T.fontSizePx/l,weight:Math.max(1,T.chars)})),x=h.length>0?Ee(h):18,m=Math.max(10,Math.min(36,Math.round(x))),y=e.filter(T=>Number.isFinite(T.fontWeight)&&T.fontWeight>0).map(T=>({value:T.fontWeight,weight:Math.max(1,T.chars)})),M=y.length>0?Ee(y):400,P=Math.max(300,Math.min(800,Math.round(M/100)*100)),C=0,A=0,N=0,S={},L=[],Y=[],D=[];for(let T of e){let B=Math.max(1,T.chars);T.isItalic&&(C+=B),T.isUnderline&&(A+=B),T.hyphenAuto&&(N+=B);let de=ut(T.textAlign);S[de]=(S[de]??0)+B;let ue=Math.max(8,T.fontSizePx);T.lineHeightPx!==null&&Number.isFinite(T.lineHeightPx)&&T.lineHeightPx>0?L.push({value:T.lineHeightPx/ue,weight:B}):L.push({value:1.5,weight:B}),Number.isFinite(T.marginBottomPx)&&T.marginBottomPx>=0&&Y.push({value:T.marginBottomPx/ue,weight:B}),Number.isFinite(T.letterSpacingPx)&&D.push({value:T.letterSpacingPx/ue,weight:B})}let K=L.length>0?Ee(L):1.7,J=Math.max(1.1,Math.min(2.6,Math.round(K*20)/20)),se=Y.length>0?Ee(Y):1.15,ee=Math.max(0,Math.min(2.2,Math.round(se*20)/20)),te=D.length>0?Ee(D):0,X=Math.max(-.04,Math.min(.24,Math.round(te*100)/100)),z="epub-default",ne=0;for(let[T,B]of Object.entries(S))B>ne&&(z=T,ne=B);return{hasProse:!0,fontSizePx:m,fontWeight:P,fontItalic:C>u*.6,fontUnderline:A>u*.6,textShadow:s,lineHeight:J,paragraphSpacingEm:ee,letterSpacingEm:X,textAlign:z,hyphenation:N>u*.5}}var mt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Oe=`:root #bf-page-frame #bf-reader-content div${mt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,sr=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,lr=new Set(["p","li","dd","dt","td","blockquote","div"]);function Tn(e,a,s=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(a)?a:18)),h=ft(u,1,s,l),x=Number.isFinite(e)?e:h;return Math.round((x-h)*10)/10}function $e(e,a,s=1,l=1,u=8,h=96){let x=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),m=Math.max(.75,Math.min(1.35,Number.isFinite(s)?s:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),M=Math.abs(m-y)>.03?m/y:1,P=Number.isFinite(a)?a:0,C=Math.max(u,Math.min(h,x*M+P));return Math.round(C*10)/10}function vn(e,a){let s=(e.tagName||"").toLowerCase();if(!lr.has(s)||s==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&sr.test(e.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(a)?a:18));return!(e.origCssPx>=l+1.25||e.origCssPx<=l-1.25&&e.textLength<240)}function Ln(e){return e?`
      :root #bf-page-frame #bf-reader-content p,
      ${Oe},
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
      }`:""}function kn(e,a,s){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Oe} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${e}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${a}
        ${s?"text-decoration: underline !important;":""}
      }`}function Rn(e,a){return e==="VERTICAL_SCROLL"?a?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":a?"bfChapterEnterNext":"bfChapterEnterPrev"}function Be(e){return(e||"").replace(/\s+/g," ").trim()}function An(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function Nn(e,a,s,l,u){let h=Be(s);if(!h||!Array.isArray(e)||e.length===0)return null;let x=null,m=null;for(let y of e)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Be(y.originalText)===h){if(y.elementPath&&y.elementPath!=="root"&&a&&y.elementPath===a)return y;!x&&typeof u=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===u?x=y:!m&&typeof y.occurrenceIndex!="number"&&(m=y)}return x||m}var cr=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,Fn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,In=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,dr=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function Bn(e,a,s,l,u){if((e||"").toLowerCase().includes("backlink"))return!0;let x=(a||"").trim();return x.length>0&&Fn.test(x)||s&&In.test(s)?!0:!!(l&&u)}function On(e,a,s){let l=(e||"").toLowerCase();if(l.includes("backlink"))return!1;let u=(a||"").trim();return u.length>0&&Fn.test(u)||s&&In.test(s)?!1:l.includes("noteref")||l.includes("footnote")||u.length>0&&u.length<=6&&cr.test(u)?!0:dr.test(s||"")}function $n(e){let a=(e||"").toLowerCase();return!a||a.includes("backlink")?!1:/(?:^|\s)(?:noteref|doc-noteref)(?:\s|$)/.test(a)}function _n(e,a=""){let s=(e||"").trim();if(!s)return null;let l=s.indexOf("#");if(l<0)return null;let u=s.slice(l+1).trim();if(!u)return null;let h=s.slice(0,l).trim();if(!h)return u;if(/^[a-z][a-z0-9+.-]*:/i.test(h))return null;let x=M=>{try{return decodeURIComponent(M)}catch{return M}},m=x(h).replace(/\\/g,"/").replace(/^\.\//,""),y=x(a).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+m.toLowerCase())||y.toLowerCase()===m.toLowerCase())return u;if(!m.includes("/")){let M=y.split("/").pop()||"";if(M&&M.toLowerCase()===m.toLowerCase())return u}return null}var ur=new Set(["small","sup","sub","font"]);function Hn(e,a,s,l){let u=(e||"").toLowerCase();return!ur.has(u)||l?!1:u==="sup"||u==="sub"?s>=60||a>=2&&s>=25:a>=3&&s>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let a=1,s=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",u=0,h=0,x=0,m=1,y=null,M=null,P=null,C=null,A=null,N=null,S=null,L=null,Y="",D=24,K=24,J=24,se=24,ee=1,te=null,X=!1,z=!1,ne="",T=null,B=null,de="",ue="[]",gt="[]",pt="[]",ht="false:false",_e="false:false:false",bt=!1,He=!0,le=18,xt=null,yt=null,pe=new WeakMap,We=[],we=new WeakMap,Me=[];function V(){let t=window.visualViewport,i=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(i?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(i?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,r)}}function U(t,i){try{let o=JSON.stringify({schema:a,sessionId:s,type:t,payload:i});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function De(){if(Me.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(i=>{let o=i;o.tagName.toLowerCase()==="style"&&Me.push({el:o,text:o.textContent||""})})}function Et(){try{let t=document.body||document.documentElement;if(!t)return 1;let i=document.createElement("span");i.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),i.textContent="M",t.appendChild(i);let o=Number.parseFloat(window.getComputedStyle(i).fontSize||"100");t.removeChild(i);let r=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let Wn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Dn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),zn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function Vn(t,i){let o=[],r=t,n=0;for(;r&&r!==i&&n<3;){typeof r.className=="string"&&r.className&&o.push(r.className),r.id&&o.push(r.id);let c=r.getAttribute("role");c&&o.push(c);let d=r.getAttribute("epub:type");d&&o.push(d),r=r.parentElement,n+=1}return o.join(" ")}function qn(){for(let t of We)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function Gn(t,i,o,r){let n=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),c=[],d=new WeakMap,p=t.querySelectorAll(Wn),g=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let b=0;b<p.length;b++){let f=p[b];if(f.hasAttribute("data-bf-glossary")||f.hasAttribute("data-bf-ann")||f.hasAttribute("data-bf-bionic")||f.hasAttribute("data-bf-firstword")||f.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let E=f.tagName.toLowerCase(),k=window.getComputedStyle(f),w=Number.parseFloat(k.fontSize||"");if(!Number.isFinite(w)||w<1)continue;let v=Math.round(w/n*100)/100,R=f.style.getPropertyValue("font-size"),O=f.style.getPropertyPriority("font-size"),F=!!R;if(Dn.has(E)){let I=!f.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!f.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(E==="p"||E==="li"||E==="dd"||E==="blockquote"||E==="div"&&I)&&wn(k.textAlign,g,!1)?f.setAttribute("data-bf-align-body","1"):f.removeAttribute("data-bf-align-body");let $=(f.textContent||"").replace(/\s+/g," ").trim().length,H=Vn(f,t),q=vn({tagName:E,origCssPx:v,textLength:$,hasExplicitInlineFontSize:F,semanticHints:H,isLeafBlock:I},o),Q=!q&&v<o?8:9;d.set(f,v),c.push({el:f,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:q,minPx:Q})}else{let I=o,$=f.parentElement;for(;$&&$!==t;){let ve=d.get($);if(ve!==void 0){I=ve;break}$=$.parentElement}let H=`${typeof f.className=="string"?f.className:""} ${f.id||""} ${f.getAttribute("role")||""} ${f.getAttribute("epub:type")||""}`,q=zn.test(H),Q=E==="small"||E==="sub"||E==="sup";if(!Q&&!F&&!q&&Math.abs(v-I)<.75)continue;let ae=v<o||Q?8:9;d.set(f,v),c.push({el:f,tagName:E,origCssPx:v,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:!1,minPx:ae})}}We=c,xt=r}function Un(t,i,o,r){let n=Tn(t,le,i,o),c=r&&Math.abs(n)<.05;for(let d of We){if(!d.el.isConnected)continue;if(c){if(d.isUnifiedProse&&Math.abs(d.origCssPx-le)>=.4){let b=$e(le,0,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else if(!d.isUnifiedProse&&He&&(d.tagName==="p"||d.tagName==="li"||d.tagName==="dd"||d.tagName==="dt"||d.tagName==="td"||d.tagName==="blockquote"||d.tagName==="div")&&Math.abs(d.origCssPx-le)>=.5){let b=$e(d.origCssPx,0,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else d.el.hasAttribute("data-bf-fs-shifted")&&(d.origInlineFontSize?d.el.style.setProperty("font-size",d.origInlineFontSize,d.origInlinePriority||""):d.el.style.removeProperty("font-size"),d.el.removeAttribute("data-bf-fs-shifted"));continue}let p=d.isUnifiedProse?le:d.origCssPx,g=$e(p,n,i,o,d.minPx,96);d.el.style.setProperty("font-size",`${g}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}}function wt(t=!0,i=!0){let o=j();De();let r=Et(),n=Me.some(b=>En(b.text));if(!n){let b=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),f=Math.min(40,b.length);for(let E=0;E<f;E++){let k=window.getComputedStyle(b[E]).textShadow;if(k&&k!=="none"){n=!0;break}}}let c=[],d=o.querySelectorAll("p, li, blockquote, dd");for(let b=0;b<d.length&&c.length<24;b++){let f=d[b];(f.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(f)}if(c.length<24){let b=o.querySelectorAll(`div${mt}`);for(let f=0;f<b.length&&c.length<24;f++){let E=b[f];if(E.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(E.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(E)}}let p=c.map(b=>{let f=window.getComputedStyle(b),E=(b.textContent||"").replace(/\s+/g," ").trim().length,k=Number.parseFloat(f.fontSize||"18")||18,w=Number.parseInt(f.fontWeight||"400",10)||400,v=f.fontStyle==="italic"||f.fontStyle==="oblique",O=(f.textDecorationLine||f.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(f.lineHeight||""),I=Number.isFinite(F)&&F>0?F:null,$=Number.parseFloat(f.marginBottom||"0")||0,H=Number.parseFloat(f.letterSpacing||"0"),q=Number.isFinite(H)?H:0,Q=(f.hyphens||f.webkitHyphens||"").toLowerCase();return{chars:E,fontSizePx:k,fontWeight:w,isItalic:v,isUnderline:O,lineHeightPx:I,marginBottomPx:$,letterSpacingPx:q,textAlign:f.textAlign||"start",hyphenAuto:Q==="auto"}}),g=Sn(p,r,n);He=g.hasProse,le=g.fontSizePx,Gn(o,r,le,i),t&&U("epubCss",{hasProse:g.hasProse,fontSizePx:g.fontSizePx,fontWeight:g.fontWeight,fontItalic:g.fontItalic,fontUnderline:g.fontUnderline,textShadow:g.textShadow,lineHeight:g.lineHeight,paragraphSpacingEm:g.paragraphSpacingEm,letterSpacingEm:g.letterSpacingEm,textAlign:g.textAlign,hyphenation:g.hyphenation,zoomScale:r})}function j(){if(C&&document.body.contains(C))return P=document.getElementById("bf-page-frame"),C;let t=document.getElementById("bf-reader-content");if(t)return C=t,t.classList.add("bookflow-reader-prose"),P=document.getElementById("bf-page-frame"),t;let i=document.createElement("div");i.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return i.appendChild(o),document.body.appendChild(i),P=i,C=o,Yn(o),De(),o}function Yn(t){let i=t.querySelectorAll("p, li, dd, dt, blockquote"),o=[];for(let n=0;n<i.length;n++){let c=i[n];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let d=(c.textContent||"").replace(/\s+/g," ").trim().length;if(d<12||c.children.length!==1)continue;let p=c.children[0],g=p.tagName.toLowerCase();if(g!=="small"&&g!=="sup"&&g!=="sub"&&g!=="font")continue;let b=(p.textContent||"").replace(/\s+/g," ").trim().length;b<Math.floor(d*.92)||o.push({el:p,tag:g,len:b})}let r=0;for(;r<o.length;){let n=o[r].tag,c=r+1,d=o[r].len;for(;c<o.length&&o[c].tag===n;)o[c].len>d&&(d=o[c].len),c++;if(Hn(n,c-r,d,!1))for(let p=r;p<c;p++){let g=o[p].el,b=g.parentNode;if(b){for(;g.firstChild;)b.insertBefore(g.firstChild,g);b.removeChild(g)}}r=c}}function Xn(){if(A&&A.parentNode===document.body)return A;let t=document.getElementById("bf-end-spacer");if(t)return A=t,t;let i=document.createElement("div");return i.id="bf-end-spacer",i.setAttribute("aria-hidden","true"),i.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(i),A=i,i}function Kn(){if(y&&y.parentNode)return y;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),y=t,t}function Jn(){if(M&&M.parentNode)return M;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),M=t,t}function oe(t,i){let o=t.querySelectorAll(`span[${i}]`);o.length!==0&&(o.forEach(r=>{let n=r.parentNode;if(n){if(i==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){n.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)n.insertBefore(r.firstChild,r);n.removeChild(r)}}),t.normalize())}function Mt(t,i){let o=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),n=r.nextNode();for(;n;){let c=n.parentElement;c&&n.nodeValue&&n.nodeValue.trim().length>0&&!c.closest(i)&&o.push(n),n=r.nextNode()}return o}function jn(t,i){if(oe(t,"data-bf-glossary"),!i||i==="[]")return;let o=[];try{let c=JSON.parse(i);Array.isArray(c)&&(o=c)}catch{return}let r=dn(o);if(r.length===0)return;let n=Mt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of n){let d=c.nodeValue||"",p=un(d,r);if(p.length===1&&p[0].ruleId===null)continue;let g=c.parentNode;if(!g)continue;let b=document.createDocumentFragment();for(let f of p)if(f.ruleId===null)f.text&&b.appendChild(document.createTextNode(f.text));else{let E=document.createElement("span");E.setAttribute("data-bf-glossary",f.ruleId),E.setAttribute("data-bf-orig",f.originalText??""),E.className="bf-glossary-term",E.textContent=f.text,b.appendChild(E)}g.replaceChild(b,c)}}let Zn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",ze="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Pe(t,i){let o=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let n=r,c=n.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(i&&n.hasAttribute("data-bf-glossary"))return n.getAttribute("data-bf-orig")??(n.textContent||"");let d="";for(let p=0;p<n.childNodes.length;p++)d+=o(n.childNodes[p]);return d};return o(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Qn(t){let i=[],o=t.querySelectorAll(Zn);for(let r=0;r<o.length;r++){let n=o[r];n===t||n.closest("script, style, svg")||n.querySelector(ze)||i.push(n)}return i}function eo(t,i){let o=i;for(;o&&o!==t&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE){let r=o,n=r.tagName.toLowerCase();if((n==="p"||n==="blockquote"||n==="li"||n==="dd"||n==="dt"||/^h[1-6]$/.test(n))&&!r.querySelector(ze)||n==="div"&&!r.querySelector(ze))return r}o=o.parentNode}return null}function to(t){t.querySelectorAll("[data-bf-para-edit]").forEach(o=>{let r=o,n=pe.get(r);n&&(r.innerHTML=n.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function no(t,i){if(to(t),!i||i==="[]")return;let o=[];try{let p=JSON.parse(i);Array.isArray(p)&&(o=p)}catch{return}let r=o.filter(p=>!!(p&&p.enabled!==!1&&p.originalText));if(r.length===0)return;let n=Qn(t),c=new Set,d=new Map;for(let p of n){let g=pe.get(p);if(!g){if(g={origHtml:p.innerHTML,origText:Pe(p,!0),elementPath:Ce(p)},!g.origText)continue;pe.set(p,g)}let b=Be(g.origText),f=d.get(b)??0;d.set(b,f+1);let E=Nn(r,g.elementPath,g.origText,c,f);if(!E)continue;c.add(E.id);let k=An(E.editedText),w=document.createDocumentFragment();k.split(`
`).forEach((R,O)=>{O>0&&w.appendChild(document.createElement("br")),R.length>0&&w.appendChild(document.createTextNode(R))}),p.textContent="",p.appendChild(w),p.setAttribute("data-bf-para-edit",E.id),p.classList.add("bf-para-edited")}}function oo(t,i){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${i})`;let r=parseInt(o.slice(0,2),16),n=parseInt(o.slice(2,4),16),c=parseInt(o.slice(4,6),16);return`rgba(${r}, ${n}, ${c}, ${i})`}function ro(t,i){if(oe(t,"data-bf-ann"),!i||i==="[]")return;let o=[];try{let n=JSON.parse(i);Array.isArray(n)&&(o=n)}catch{return}if(o.length===0)return;let r=Mt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let n of o){let c=(n.quoteExact||"").trim();if(c)for(let d=0;d<r.length;d++){let p=r[d],g=p.nodeValue||"",b=g.indexOf(c);if(b===-1)continue;let f=p.parentNode;if(!f)break;let E=document.createDocumentFragment(),k=b>0?document.createTextNode(g.slice(0,b)):null;k&&E.appendChild(k);let w=document.createElement("span");w.setAttribute("data-bf-ann",n.id),w.className=`bf-ann bf-ann-${n.style||"fill"}`,n.style==="underline"?(w.style.borderBottom=`2px solid ${n.colorHex||"#F59E0B"}`,w.style.paddingBottom="1px"):n.style==="strike"?(w.style.textDecoration="line-through",w.style.textDecorationColor=n.colorHex||"#F59E0B",w.style.textDecorationThickness="2px"):n.style==="wavy"?(w.style.textDecoration="underline wavy",w.style.textDecorationColor=n.colorHex||"#F59E0B"):(w.style.backgroundColor=oo(n.colorHex||"#FACC15",.34),w.style.borderRadius="3px",w.style.padding="0 1px"),n.note&&n.note.trim().length>0&&w.setAttribute("data-bf-has-note","1"),w.textContent=g.slice(b,b+c.length),E.appendChild(w);let v=b+c.length<g.length?document.createTextNode(g.slice(b+c.length)):null;v&&E.appendChild(v),f.replaceChild(E,p);let R=[];k&&k.nodeValue&&k.nodeValue.trim().length>0&&R.push(k),v&&v.nodeValue&&v.nodeValue.trim().length>0&&R.push(v),r.splice(d,1,...R);break}}}function ao(t,i,o){if(oe(t,"data-bf-bionic"),oe(t,"data-bf-firstword"),!i&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(n=>{let c=document.createTreeWalker(n,NodeFilter.SHOW_TEXT),d=[],p=c.nextNode();for(;p;){let b=p.parentElement;b&&p.nodeValue&&p.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&d.push(p),p=c.nextNode()}let g=!1;for(let b of d){let f=b.nodeValue||"",E=b.parentNode;if(!E)continue;let k=f.split(/(\s+)/),w=document.createDocumentFragment(),v=!1;for(let R of k){if(!R||/^\s+$/.test(R)){w.appendChild(document.createTextNode(R));continue}let O=R.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!g&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(R)){g=!0,v=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=R,w.appendChild(F);continue}if(i&&O){v=!0;let F=O[1],I=O[2],$=O[3],H=I.length<=3?1:Math.ceil(I.length*.48);F&&w.appendChild(document.createTextNode(F));let q=document.createElement("span");q.setAttribute("data-bf-bionic","1"),q.style.fontWeight="700",q.textContent=I.slice(0,H),w.appendChild(q),w.appendChild(document.createTextNode(I.slice(H)+$));continue}w.appendChild(document.createTextNode(R))}v&&E.replaceChild(w,b)}})}function io(t){De();for(let o of Me)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function so(t,i,o){t.querySelectorAll("[style]").forEach(n=>{let c=n;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(o)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(i){let p=(c.style.color||"").trim().toLowerCase();(p==="black"||p==="#000"||p==="#000000"||p.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let d=(c.style.fontSize||"").trim().toLowerCase();(d==="0"||d==="0px"||d==="0pt"||d==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function lo(t,i){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let n=r;if(!(n.hasAttribute("data-bf-ann")||n.hasAttribute("data-bf-bionic")||n.hasAttribute("data-bf-firstword"))&&!n.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(i){let c=we.get(n);c&&(c.margin?n.style.setProperty("margin",c.margin):(c.marginTop&&n.style.setProperty("margin-top",c.marginTop),c.marginBottom&&n.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&n.style.setProperty("line-height",c.lineHeight),we.delete(n))}else{if(we.has(n)||we.set(n,{lineHeight:n.style.getPropertyValue("line-height"),marginTop:n.style.getPropertyValue("margin-top"),marginBottom:n.style.getPropertyValue("margin-bottom"),marginLeft:n.style.getPropertyValue("margin-left"),marginRight:n.style.getPropertyValue("margin-right"),margin:n.style.getPropertyValue("margin")}),n.style.removeProperty("line-height"),n.style.getPropertyValue("margin")){let c=n.style.getPropertyValue("margin-left"),d=n.style.getPropertyValue("margin-right");n.style.removeProperty("margin"),c&&n.style.setProperty("margin-left",c),d&&n.style.setProperty("margin-right",d)}n.style.removeProperty("margin-top"),n.style.removeProperty("margin-bottom")}})}function Pt(t){let i={...t};delete i.targetPage,delete i.scrollToEnd,te=i,h+=1;let o=l;t.mode&&(l=t.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":t.mode);let r=document.documentElement,n=j(),c=Kn(),d=Jn(),p=t.customFontsCss||"";p!==ne&&(d.textContent=p,ne=p);let g=!!(t.usePublisherStyles??!0);T!==g&&(io(g),T=g,B=null),xt!==g&&(qn(),c.textContent="",B=null,wt(!1,g));let{vw:b,vh:f}=V(),E=Math.max(4,Number(t.marginHorizontalPx??24)),k=Math.max(4,Number(t.marginVerticalPx??24)),w=Math.max(4,Number(t.marginLeftPx??E)),v=Math.max(4,Number(t.marginRightPx??E)),R=Math.max(4,Number(t.marginTopPx??k)),O=Math.max(4,Number(t.marginBottomPx??k));D=Math.round((R+O)/2),K=w,J=R,se=O;let F=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),I=Math.max(.7,Math.min(2,Number(t.fontScale??1))),$=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),H=B??(B=Et()),q=ft(F,I,$,H),Q=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",ae=!!t.isEpubDefault,ve=Math.max(300,Math.min(800,Number(t.fontWeight??400))),bo=ae?null:xn(Q),vt=yn(ve,bo),Ke=!!(t.fontItalic??!1),Lt=!!(t.fontUnderline??!1),xo=!!(t.textShadow??!1),yo=!!(t.fontSmoothing??!0),Eo=!!(t.fontLigatures??!0),wo=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),Mo=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),Po=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Co=Math.max(-.05,Math.min(.6,Number(t.wordSpacingEm??0))),So=Number(t.condensePercent??100),kt=!!(t.hangingPunctuation??!1),Rt=gn(t.dropCapMode),At=t.textAlign||"epub-default",Nt=At!=="epub-default",be=!!(t.preservePublisherTypography??(ae&&g)),To=t.backgroundColor||"#F7F3EA",vo=t.textColor||"#231F1A",Lo=t.linkColor||"#1D4ED8",me=!!(t.isDarkTheme??!1),Je=!!(t.overridePublisherColors??!0),ko=!!(t.hyphenation??!1),Le=typeof t.indentFirstLineEm=="number"&&Number.isFinite(t.indentFirstLineEm)?Math.max(0,Math.min(3,t.indentFirstLineEm)):t.indentFirstLine?1.5:0,Ro=!!(t.trimBlankLines??!1),Ao=!!(t.twoColumnOnWide??!1),je=!!(t.invertImageInDarkMode??!1),Ze=!!(t.transparentImageBackground??!1),No=!!(t.hasBackgroundTexture??!1),Ft=Zt({viewportWidthPx:b,marginLeftPx:w,marginRightPx:v,twoColumnOnWide:Ao});r.style.setProperty("--bf-bg",To),r.style.setProperty("--bf-fg",vo),r.style.setProperty("--bf-link",Lo),r.style.setProperty("--bf-font-family",Q),r.style.setProperty("--bf-font-size",`${q}px`),r.style.setProperty("--bf-font-weight",String(vt)),r.style.setProperty("--bf-line-height",String(wo)),r.style.setProperty("--bf-para-gap",`${Mo}em`),r.style.setProperty("--bf-letter-spacing",`${Po}em`),r.style.setProperty("--bf-word-spacing",`${Co}em`),r.style.setProperty("--bf-margin-h",`${E}px`),r.style.setProperty("--bf-margin-v",`${k}px`),r.style.setProperty("--bf-text-align",Nt?At:"start");let ke=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",W=Qt({condensePercent:So,viewportWidthPx:b,marginLeftPx:w,marginRightPx:v,columnWidthPx:Ft.columnWidthPx,columnGapPx:Ft.columnGapPx,isColumnPaged:ke});ee=W.scale;let It=W.active?`transform: scaleX(${W.scale.toFixed(4)}) !important; transform-origin: left top !important;`:"",Fo=W.active?`
      #bf-reader-content img:not(picture img):not(svg img):not(.dropcap img):not(.drop-cap img):not(.first-letter img):not(.ornament img):not(.asterism img):not(.dinkus img):not(.scene-break img),
      #bf-reader-content svg:not(svg svg):not(picture svg):not(.dropcap svg):not(.drop-cap svg):not(.first-letter svg):not(.ornament svg):not(.asterism svg):not(.dinkus svg):not(.scene-break svg),
      #bf-reader-content picture:not(.dropcap picture):not(.drop-cap picture):not(.first-letter picture):not(.ornament picture):not(.asterism picture):not(.dinkus picture):not(.scene-break picture),
      #bf-reader-content video:not(.dropcap video):not(.ornament video):not(.scene-break video),
      #bf-reader-content canvas:not(.dropcap canvas):not(.ornament canvas):not(.scene-break canvas) {
        transform: scaleX(${W.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
        min-width: 0 !important;
        max-width: ${W.mediaMaxWidthCss} !important;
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
        transform: scaleX(${W.invScale.toFixed(4)}) !important;
        transform-origin: center center !important;
        min-width: 0 !important;
        max-width: ${W.mediaMaxWidthCss} !important;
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
      }`:"";n.style.transform="",P&&(P.style.height=""),Y="";let Io=Je?`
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
      }`:"",Bt=ke?`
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
        padding: ${R}px ${W.layoutPaddingRightPx}px ${O}px ${W.layoutPaddingLeftPx}px !important;
        column-width: ${W.layoutColumnWidthPx}px !important;
        column-gap: ${W.layoutColumnGapPx}px !important;
        column-fill: auto !important;
        width: ${W.active?`${W.layoutContainerWidthPx}px`:"auto"} !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
        ${It}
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
        width: ${W.wrapperWidthPct}% !important;
        padding: ${R}px ${W.layoutPaddingRightPx}px ${O}px ${W.layoutPaddingLeftPx}px !important;
        overflow-x: hidden;
        ${It}
      }`,Bo=Math.max(160,Math.floor(f)-R-O-24),Qe=ke?`${W.layoutColumnWidthPx}px`:"100%",Ot=No?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",xe=ae?"":"font-family: var(--bf-font-family) !important;",$t=Mn(ae),Re="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let _=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(_)){let G=typeof _[0]?.bodyFontFamilyCss=="string"?_[0].bodyFontFamilyCss:"";Re=Pn(_,ae,G)}}catch{Re=""}let _t=Nt?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Ht=Cn(ko),Oo=Ke?"font-style: italic !important;":"font-style: normal !important;",Wt=Ke?"font-style: italic !important;":"",Dt=Lt?"text-decoration: underline !important;":"text-decoration: none;",zt=fn(xo,me),ye=mn(yo,Eo),Vt=typeof CSS<"u"&&typeof CSS.supports=="function"&&CSS.supports("hanging-punctuation","first"),$o=bn(kt,Vt,Le>.001),_o=pn(Rt);if(Rt==="clamp"){let _=[];try{for(let G=0;G<document.styleSheets.length;G++){let Jt=document.styleSheets[G];if((Jt.ownerNode?.id||"").startsWith("bf-"))continue;let at=Jt.cssRules;if(at)for(let it=0;it<at.length;it++){let st=at[it].selectorText;!st||!/first-letter/i.test(st)||st.split(",").forEach(jt=>{if(!/first-letter/i.test(jt))return;let Ae=jt.replace(/::?first-letter/gi,"").trim();Ae&&Ae.toLowerCase()!=="p"&&Ae!=="*"&&_.push(Ae)})}}}catch{}if(n.querySelectorAll("p[data-bf-dropcap]").forEach(G=>G.removeAttribute("data-bf-dropcap")),_.length>0)try{n.querySelectorAll(_.join(",")).forEach(G=>{G.tagName==="P"&&G.setAttribute("data-bf-dropcap","1")})}catch{}}else n.querySelectorAll("p[data-bf-dropcap]").forEach(_=>_.removeAttribute("data-bf-dropcap"));kt&&!Vt&&Le<=.001?n.querySelectorAll("p, blockquote").forEach(_=>{hn(_.textContent||"")?_.setAttribute("data-bf-hang-quote","1"):_.removeAttribute("data-bf-hang-quote")}):n.querySelectorAll("[data-bf-hang-quote]").forEach(_=>{_.removeAttribute("data-bf-hang-quote")});let Ho=Le>0?`#bf-reader-content p { text-indent: ${Number(Le.toFixed(2))}em !important; }`:"",Wo=Ro?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Do=Math.abs($-H)>.03?`font-size: ${($/H*100).toFixed(2)}%;`:"",zo=Ln(He),Vo=kn(xe,Wt,Lt),qo=be?`
      html {
        ${Do}
      }
      html, body {
        ${Ot}
        color: var(--bf-fg);
        ${ye}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Bt}
      #bf-reader-content {
        ${ye}
      }
      ${zo}
      ${$t}
      ${_t}
      ${Ht}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${zt}
      ${Re}
      `:`
      html, body {
        ${Ot}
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
      ${Bt}
      #bf-reader-content {
        ${xe}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        word-spacing: var(--bf-word-spacing);
        ${ye}
        ${Dt}
      }
      #bf-reader-content p,
      ${Oe},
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
        ${Oo}
        ${Dt}
      }
      ${Vo}
      ${$t}
      ${_t}
      ${Ht}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${g?"":xe}
        ${Wt}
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
      ${zt}
      ${Re}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${qo}
      ${Ho}
      ${Wo}
      ${$o}
      ${_o}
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
        max-width: ${Qe} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Bo}px !important;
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
        max-width: ${Qe} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Qe} !important;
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
      ${Fo}
      ${Io}
    `;let qt=`${me}:${Je}`;qt!==de&&(so(n,me,Je),de=qt),yt!==be&&(lo(n,be),yt=be),Un(q,$,H,be);let et=t.paragraphEditsJson||"[]",tt=t.glossaryJson||"[]",nt=t.annotationsJson||"[]",Gt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Ut=et!==gt;Ut&&(oe(n,"data-bf-bionic"),oe(n,"data-bf-firstword"),oe(n,"data-bf-ann"),oe(n,"data-bf-glossary"),no(n,et),gt=et);let Yt=Ut||tt!==ue,Xt=Yt||nt!==pt,Go=Xt||Gt!==ht;Yt&&(jn(n,tt),ue=tt),Xt&&(ro(n,nt),pt=nt),Go&&(ao(n,!!t.bionicReading,!!t.highlightFirstWord),ht=Gt);let ot=`${me}:${Ze}:${je}`,Kt=Ze||me&&je;if(ot!==_e&&(Kt||bt)){_e=ot,bt=Kt;let _=h;cn(n,{transparentImageBackground:Ze,invertImageInDarkMode:je,isDarkTheme:me},()=>{if(_!==h)return;let G=Ne(X,z);fe(G?Number.MAX_SAFE_INTEGER:x,!1,G)})}else _e=ot;!ke&&!t.scrollToEnd&&(o!==l||t.targetPage===0)&&window.scrollTo(0,0);let rt=document.fonts;if(!ae&&rt&&typeof rt.load=="function"){let _=Q.split(",")[0]?.trim()||"Literata",G=Ke?"italic ":"";rt.load(`${G}${vt} ${q}px ${_}`).catch(()=>{})}co(h),uo(n,h)}function co(t){let i=document.fonts;!i||!i.ready||i.status==="loaded"||i.ready.then(()=>{if(t!==h)return;let o=Ne(X,z);fe(o?Number.MAX_SAFE_INTEGER:x,!o,o),U("fontsSettled",{epoch:t})}).catch(()=>{})}function uo(t,i){t.querySelectorAll("img").forEach(r=>{let n=r;if(n.hasAttribute("decoding")||(n.decoding="async"),n.complete||n.dataset.bfLoadBound==="1")return;n.dataset.bfLoadBound="1";let c=()=>{if(i!==h)return;let d=Ne(X,z);fe(d?Number.MAX_SAFE_INTEGER:x,!1,d)};n.addEventListener("load",c,{once:!0}),n.addEventListener("error",c,{once:!0})})}function fe(t,i=!1,o=!1,r){let n=performance.now(),{vw:c,vh:d}=V(),p=j(),g=Xn();g.style.display="none";let b=1,f=0,E=[],k=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=ee!==1?en(p.scrollWidth,c,ee):Math.max(c,document.documentElement.scrollWidth,p.scrollWidth);b=tn(F,c),E=[];let I=o?Math.max(0,b-1):t??x;if(t===void 0&&!o&&r&&r.isConnected){let $=Ue(r),H=Math.max(0,$.left+(window.scrollX||0));I=Math.floor((H+2)/c)}f=ie(I,b),g.style.display="block",g.style.left=`${nn(b,c)}px`,window.scrollTo({left:f*c,top:0,behavior:"auto"})}else{let F=Math.max(d,document.documentElement.scrollHeight,p.scrollHeight);if(E=[],b=Math.max(1,Math.ceil(F/d)),o){let I=Math.max(0,F-d);window.scrollTo({top:I,left:0,behavior:"auto"}),f=Math.max(0,b-1)}else if(typeof t=="number"&&t>0){let I=ie(t,b),$=Math.max(0,F-d),H=I>=b-1?$:I*d;window.scrollTo({top:H,left:0,behavior:"auto"}),f=I}else f=ie(Math.round((window.scrollY||0)/d),b)}let w=`${l}:${b}:${Math.round(c*100)}x${Math.round(d*100)}:${E.length}:${E[E.length-1]??0}`;if(i&&w===Y&&!o)return;Y=w,u+=1,m=b,x=f;let v=Math.round((performance.now()-n)*100)/100,R=p.querySelector("p")||p,O=window.getComputedStyle(R);U("layout",{mode:l,layoutVersion:u,pageCount:m,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(d),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:E,measureMs:v,layoutCacheHit:k,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),re()}function Ce(t){let i=[],o=t,r=j();for(;o&&o!==r&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let n=o,c=n.parentNode.children,d=0;for(let p=0;p<c.length;p++)if(c[p]===n){d=p;break}i.unshift(`${n.tagName.toLowerCase()}[${d}]`)}o=o.parentNode}return i.join("/")||"root"}let fo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",mo="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function Ve(t,i,o){let r=t.querySelectorAll(fo),n=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(o*.4,J+4)),d=Math.max(4,Math.min(i*.4,K+4));for(let p=0;p<r.length;p++){let g=r[p],b=g.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&g.querySelector(mo))continue;let f=g.getBoundingClientRect();if(!(f.width<=0||f.height<=0)){if(n){if(f.right>d&&f.left<i-4&&f.bottom>0&&f.top<o)return g}else if(f.bottom>c&&f.top<o-4)return g}}return null}function go(){let t=j(),{vw:i,vh:o}=V(),r=Math.min(i-24,Math.max(48,K+16)),n=Math.min(o-24,J+28),c="",d="root",p,g=Ve(t,i,o);if(g)d=Ce(g),g.id&&(p=g.id),c=(g.textContent||"").trim();else{let w=document.elementFromPoint(r,n);w&&w!==t&&t.contains(w)&&(d=Ce(w),w.id&&(p=w.id),c=(w.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),f=b.slice(0,64),E=b.slice(64,96),k=m<=1?0:Math.min(1,Math.max(0,x/(m-1)));if(l==="VERTICAL_SCROLL"){let w=Math.max(0,document.documentElement.scrollHeight-o);k=w<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/w))}return{elementPath:d,elementId:p,textOffset:0,quotePrefix:"",quoteExact:f,quoteSuffix:E,chapterProgress:k}}function re(){N=go();let{vw:t,vh:i}=V();U("location",{anchor:N,progressInChapter:N.chapterProgress,pageHint:{index:x,pageCount:m,layoutVersion:u,viewportWidth:Math.round(t),viewportHeight:Math.round(i)}})}function qe(t){let{vw:i,vh:o}=V();if(x=ie(t,m),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*i,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-o),n=x>=m-1?r:x*o;window.scrollTo({top:n,left:0,behavior:"auto"})}re()}function po(t){if(!t||t==="root")return null;let i=j(),o=t.split("/").filter(Boolean);for(let r of o){let n=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!n)return null;let c=Number.parseInt(n[2],10),d=i.children[c];if(!d)return null;i=d}return i}function Ge(t){let i=(t||"").trim();if(!i)return null;let o=document.getElementById(i);if(o)return o;let r=i;try{r=decodeURIComponent(i)}catch{r=i}if(r!==i){let p=document.getElementById(r);if(p)return p}let n=document.getElementsByName(i)[0]||(r!==i?document.getElementsByName(r)[0]:void 0);if(n)return n;let c=r.toLowerCase(),d=document.querySelectorAll("[id], a[name]");for(let p=0;p<d.length;p++){let g=d[p],b=g.getAttribute("id");if(b&&b.toLowerCase()===c)return g;let f=g.getAttribute("name");if(f&&f.toLowerCase()===c)return g}return null}function Ue(t){let i=t.getBoundingClientRect();if(i.width>0||i.height>0)return i;let o=t.getClientRects()[0];if(o&&(o.width>0||o.height>0))return o;let r=t.parentElement;for(;r&&r!==document.body;){let n=r.getBoundingClientRect();if(n.width>0||n.height>0)return n;r=r.parentElement}return i}function he(t,i="center",o){let{vw:r,vh:n}=V();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=Ue(t),d=Math.max(0,c.left+(window.scrollX||0)),p=ie(Math.floor((d+2)/r),m);qe(p)}else if(i==="start"){let c=Math.max(0,document.documentElement.scrollHeight-n),d=Ue(t).top,p=typeof o=="number"&&Number.isFinite(o)?o:Math.max(0,J),g=rn({currentScrollY:window.scrollY||0,elementTopPx:d,desiredTopPx:p,maxScrollY:c});window.scrollTo({top:g,left:0,behavior:"auto"}),re()}else t.scrollIntoView({behavior:"auto",block:"center"}),re()}function ho(t){let i=t.align==="start"?"start":"center",o=(t.fragment?Ge(t.fragment):null)||(t.elementId?Ge(t.elementId):null)||(t.elementPath?po(t.elementPath):null);if(!o){if(S=null,L=null,typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:n}=V(),c=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),re()}else m>1&&qe(Math.round(t.chapterProgress*(m-1)));return}let r=i==="start"&&S&&S===o&&typeof L=="number"&&Number.isFinite(L)?L:void 0;S=null,L=null,he(o,i,r)}function Ye(t){try{let i=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!i||typeof i!="object"||on(s,i.sessionId))return;switch(i.type){case"applyStyle":{X=!!i.payload?.scrollToEnd,z=!1;let o=i.payload?.targetPage==null&&!X,{vw:r,vh:n}=V(),c=j(),d=l==="VERTICAL_SCROLL",p=d&&window.scrollY||0,g=d?Math.max(0,document.documentElement.scrollHeight-n):0,b=o?Ve(c,r,n):null,f=b&&d&&p>0?b.getBoundingClientRect().top:void 0;Pt(i.payload||{});let E=l==="VERTICAL_SCROLL";if(o&&b&&b.isConnected&&E&&d&&p>0){let{vh:k}=V(),w=Math.max(0,document.documentElement.scrollHeight-k),v=f!==void 0?b.getBoundingClientRect().top-f:void 0,R=ct({oldScrollY:p,oldMaxScroll:g,newMaxScroll:w,anchorDeltaPx:v});window.scrollTo({top:R,left:0,behavior:"auto"}),S=b,L=f??null}else o&&b&&b.isConnected?(S=b,L=null):(S=null,L=null);fe(i.payload?.targetPage,!1,X,o?b:null);break}case"measure":fe(i.payload?.targetPage);break;case"goToPage":X=!1,qe(Number(i.payload?.index??0));break;case"goToEnd":{X=!0,z=!1;let{vh:o}=V(),r=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,m-1),re();break}case"goToAnchor":ho(i.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),U("selection",{active:!1,text:""});break}case"chapterEnter":{let o=j(),r=Math.max(150,Math.min(1200,Number(i.payload?.durationMs??320))),n=Rn(l,i.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${n} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{U("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ye),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ye):window.BookFlowBridge.onmessage=Ye);let Ct='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',ce=null;document.addEventListener("click",t=>{let i=t.target;if(!i)return;let o=i.closest("[data-bf-ann]");if(o){let v=o.getAttribute("data-bf-ann");if(v){U("annotationTapped",{id:v});return}}let r=i.closest("a[href]");if(!r)return;let n=r.getAttribute("href")||"",c=_n(n,window.location.pathname||"");if(!c)return;let d=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,p=(r.textContent||"").trim(),g=Ge(c),f=!$n(d)&&!!r.parentElement?.closest(Ct),E=!!(g&&!g.closest(Ct));if(Bn(d,p,c,f,E)){t.preventDefault(),t.stopPropagation(),g?he(g):ce&&ce.isConnected&&he(ce);return}if(On(d,p,c)&&g&&!f){t.preventDefault(),t.stopPropagation(),ce=r;let v=g.closest("aside, li, p, div")||g,R=Pe(v,!1).slice(0,1600)||(v.textContent||"").trim().slice(0,1600),{vw:O,vh:F}=V(),I=lt(r.getBoundingClientRect(),O,F);U("footnoteTapped",{href:n,label:p||"Footnote",inlineHtml:R,bounds:I});return}g?(t.preventDefault(),t.stopPropagation(),he(g)):f&&ce&&ce.isConnected&&(t.preventDefault(),t.stopPropagation(),he(ce))}),document.addEventListener("contextmenu",t=>{let i=window.getSelection();if(i&&i.toString().trim().length>0)return;let o=t.target,r=o?.closest("[data-bf-glossary]");if(r&&r.closest("#bf-reader-content")){t.preventDefault(),t.stopPropagation(),U("editProvenance",{kind:"glossary",id:r.getAttribute("data-bf-glossary")||"",original:(r.getAttribute("data-bf-orig")||"").slice(0,320),current:(r.textContent||"").slice(0,320)});return}let n=o?.closest("[data-bf-para-edit]");if(n&&n.closest("#bf-reader-content")){t.preventDefault(),t.stopPropagation();let f=pe.get(n);U("editProvenance",{kind:"paragraph",id:n.getAttribute("data-bf-para-edit")||"",original:(f?.origText||"").slice(0,640),current:(n.textContent||"").slice(0,640)});return}let c=o?.closest("img");if(!c||!c.closest("#bf-reader-content"))return;let d=c.getAttribute("data-bf-orig-src")||c.currentSrc||c.getAttribute("src")||"";if(!d)return;t.preventDefault(),t.stopPropagation();let g=c.closest("figure")?.querySelector("figcaption")?.textContent?.trim()||"",b=(c.getAttribute("alt")||"").trim();U("imageLongPressed",{src:d.slice(0,1024),alt:b.slice(0,320),caption:g.slice(0,640)})}),window.addEventListener("touchstart",()=>{z=!0,X=!1,S=null,L=null},{passive:!0});let Se=null,St=-1;window.addEventListener("scroll",()=>{Se!==null&&window.clearTimeout(Se);let t=l==="VERTICAL_SCROLL"?200:120;Se=window.setTimeout(()=>{Se=null;let{vw:i,vh:o}=V();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let r=ie(Math.round((window.scrollX||0)/i),m),n=r*i;Math.abs((window.scrollX||0)-n)>2&&window.scrollTo({left:n,top:0,behavior:"auto"}),r!==x&&(x=r,re())}else if(l==="VERTICAL_SCROLL"){let r=Math.round(window.scrollY||0),n=ie(Math.round(r/o),m),c=n!==x;c&&(x=n),(c||Math.abs(r-St)>=8)&&(St=r,re())}},t)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,B=null;let{vw:t,vh:i}=V(),o=j(),r=l==="VERTICAL_SCROLL",n=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-i):0,d=r&&n>0||!r&&x>0?Ve(o,t,i):null,p=r&&d?d.getBoundingClientRect().top:void 0;if(te&&Pt(te),r&&n>0){let{vh:g}=V(),b=Math.max(0,document.documentElement.scrollHeight-g),f=d&&d.isConnected&&p!==void 0?d.getBoundingClientRect().top-p:void 0,E=ct({oldScrollY:n,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:f});window.scrollTo({top:E,left:0,behavior:"auto"})}fe(r||d?void 0:x,!d,!1,d)},80)},{passive:!0});let Xe=null;document.addEventListener("selectionchange",()=>{Xe!==null&&window.clearTimeout(Xe),Xe=window.setTimeout(()=>{let t=window.getSelection(),i=t?t.toString().trim():"";if(!i||!t||t.rangeCount===0){U("selection",{active:!1,text:""});return}let o=t.getRangeAt(0),r=o.getBoundingClientRect(),{vw:n,vh:c}=V(),d=lt(r,n,c),p=j(),g=eo(p,o.commonAncestorContainer),b=null;if(g){let f=pe.get(g),E=f?f.origText:Pe(g,!0),k=Pe(g,!1),w=f?f.elementPath:Ce(g);(E||k)&&(b={elementPath:w,originalText:E.slice(0,16e3),currentText:k.slice(0,16e3)})}U("selection",{active:!0,text:i.slice(0,1200),rect:d,paragraph:b})},90)});async function Tt(){j();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(i=>window.setTimeout(i,160))]),wt(),U("ready",{schema:a})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Tt()},{once:!0}):Tt()})();})();
