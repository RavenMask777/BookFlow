(()=>{function Be(e,u,c){let l=Math.max(1,Math.floor(u)),f=Math.max(l,Math.ceil(c));if(e.length===0){let E=[0];for(let M=l;M<f;M+=l)E.push(M);return E}let x=!0,h=[],g=-1/0,w=-1/0;for(let E=0;E<e.length;E++){let M=e[E];if(!Number.isFinite(M.top)||!Number.isFinite(M.bottom))continue;let S=M.top<0?0:M.top,R=M.bottom;R<=S||((S<g||S===g&&R<w)&&(x=!1),g=S,w=R,h.push(S===M.top?M:{top:S,bottom:R}))}x||h.sort((E,M)=>E.top-M.top||E.bottom-M.bottom);let P=[0],T=0;for(let E=0;E<h.length;E++){let M=h[E];if(!(M.bottom<=T))for(;M.bottom>T+l;){let S=M.top>T+4?Math.floor(M.top):T+l;if(S<=T||S>=f)break;P.push(S),T=S}}for(;P[P.length-1]+l<f-2;)P.push(P[P.length-1]+l);return P}function Ie(e){let u=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,c=Math.max(120,Math.round(u*1e3)/1e3),l=Math.max(0,Math.floor(e.marginLeftPx)),f=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&c>=700){let h=Math.max(16,l+f),g=Math.max(120,Math.round((c-l-f-h)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:g,columnGapPx:h,contentMaxWidthPx:g}}let x=Math.max(120,Math.round((c-l-f)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:l+f,contentMaxWidthPx:x}}function Oe(e,u){let c=Math.max(1,u),f=(Math.max(c,e)-2)/c;return Math.max(1,Math.ceil(f))}function _e(e,u){let c=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),l=Math.max(1,Number.isFinite(u)?u:360);return Math.max(0,Math.round((c*l-1)*1e3)/1e3)}function vt(e,u){return!!(e&&!u)}function tt(e,u){if(!Number.isFinite(e))return 0;let c=Math.max(0,u-1);return Math.min(c,Math.max(0,Math.round(e)))}function po(e,u=1){if(!Number.isFinite(e)||e===0)return 0;let c=Number.isFinite(u)&&u>0?Math.min(8,Math.max(.5,u)):1;return Math.round(Math.round(e*c)/c*1e4)/1e4}function Fe(e,u=1){if(!Number.isFinite(e)||e<=0)return"none";let c=po(e,u);return c<=0?"none":`translateY(-${c}px)`}function He(e,u){return!e||!u?!0:e!==u}function Qt(e,u,c){let l=Math.max(1,u),f=Math.max(1,c),x=T=>Number.isFinite(T)?Math.min(1,Math.max(0,T)):0,h=x(e.left/l),g=Math.max(h,x(e.right/l)),w=x(e.top/f),P=Math.max(w,x(e.bottom/f));return{left:h,top:w,right:g,bottom:P}}function $e(e){let u=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(u===0)return 0;let c=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(c===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let x=c+e.anchorDeltaPx;return Math.min(u,Math.max(0,Math.round(x)))}let l=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),f=Math.min(1,Math.max(0,c/l));return Math.min(u,Math.max(0,Math.round(f*u)))}function bo(e,u,c){if(u<4||c<4||e.length<u*c*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,f=0,x=0,h=0,g=0,w=Math.max(1,Math.floor(u/64)),P=Math.max(1,Math.floor(c/64)),T=Math.max(2,Math.floor(u*.04)),E=Math.max(2,Math.floor(c*.04));for(let D=0;D<c;D+=P)for(let U=0;U<u;U+=w){let z=(D*u+U)*4,J=e[z],j=e[z+1],$=e[z+2];if(e[z+3]<20)continue;let Y=Math.max(J,j,$),Q=Math.min(J,j,$),v=Y===0?0:(Y-Q)/Y,O=.2126*J+.7152*j+.0722*$;g++,v>.22&&O>45&&O<225&&h++,(U<T||U>=u-T||D<E||D>=c-E)&&(l++,O>=218&&(v<=.16||Y-Q<=16)?f++:O<=36&&(v<=.25||Y-Q<=18)&&x++)}if(l===0||g===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let M=f/l,S=x/l,R=h/g,I=M>=.78&&R<.35,G=S>=.78&&R<.35;return{isTextLikeLightBg:I,isTextLikeDarkBg:G,borderWhiteRatio:M,borderDarkRatio:S}}function xo(e,u){let c=new Uint8ClampedArray(e.length);for(let l=0;l<e.length;l+=4){let f=e[l],x=e[l+1],h=e[l+2],g=e[l+3];if(g===0){c[l]=0,c[l+1]=0,c[l+2]=0,c[l+3]=0;continue}let w=Math.max(f,x,h),P=Math.min(f,x,h),T=w-P,E=.2126*f+.7152*x+.0722*h;if(u.sourceBgMode==="light"){let M=Math.max(255-f,255-x,255-h),S=g;if(u.transparentBg){if(M<=22&&T<=22)S=0;else if(M<85&&T<40){let R=(M-22)/63;S=Math.round(g*Math.min(1,Math.max(0,R)))}}if(u.targetDarkBg&&S>0)if(T<32){let R=Math.min(1,Math.max(0,(235-E)/215)),I=Math.round(135+R*106);f=I,x=I+2,h=Math.min(255,I+6)}else E<90&&(f=Math.min(255,Math.round(f*1.28+18)),x=Math.min(255,Math.round(x*1.28)),h=Math.min(255,Math.round(h*1.28)));c[l]=f,c[l+1]=x,c[l+2]=h,c[l+3]=S}else{let M=Math.max(f,x,h),S=g;if(u.transparentBg){if(M<=24&&T<=22)S=0;else if(M<80&&T<38){let R=(M-24)/56;S=Math.round(g*Math.min(1,Math.max(0,R)))}}if(!u.targetDarkBg&&S>0&&T<32){let R=Math.min(1,Math.max(0,(E-20)/215)),I=Math.round(110-R*88);f=I,x=I,h=I}c[l]=f,c[l+1]=x,c[l+2]=h,c[l+3]=S}}return c}var yo=24,De=12*1024*1024,X=new Map,mt=0;function Eo(e,u){let c=X.get(e);if(c!==void 0&&(mt=Math.max(0,mt-c.length),X.delete(e)),!(u.length>De)){for(;X.size>=yo||mt+u.length>De&&X.size>0;){let l=X.keys().next().value;if(l===void 0)break;let f=X.get(l)||"";X.delete(l),mt=Math.max(0,mt-f.length)}X.set(e,u),mt+=u.length}}function Mo(e){let u=2166136261;for(let c=0;c<e.length;c++)u^=e.charCodeAt(c),u=Math.imul(u,16777619);return(u>>>0).toString(36)}function wo(e,u){return`${u.isDarkTheme?"D":"L"}_${u.transparentImageBackground?"T":"0"}_${u.invertImageInDarkMode?"I":"0"}_${Mo(e)}_${e.length}`}function We(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}async function To(e,u){if(!e||!u.transparentImageBackground&&!(u.isDarkTheme&&u.invertImageInDarkMode))return{src:e,mode:"original"};if(We(e))return{src:e,mode:"original"};let c=wo(e,u),l=X.get(c);if(l!==void 0)return X.delete(c),X.set(c,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let f=await new Promise((E,M)=>{let S=new Image;/^https?:/i.test(e)&&(S.crossOrigin="anonymous"),S.onload=()=>E(S),S.onerror=()=>M(new Error("Image load error")),S.src=e}),x=f.naturalWidth,h=f.naturalHeight;if(x<8||h<8||x>2400||h>2400||x*h>4e6)return{src:e,mode:"original"};let g=document.createElement("canvas");g.width=x,g.height=h;let w=g.getContext("2d",{willReadFrequently:!0});if(!w)return{src:e,mode:"original"};w.drawImage(f,0,0);let P=w.getImageData(0,0,x,h),T=bo(P.data,x,h);if(u.transparentImageBackground&&(T.isTextLikeLightBg||T.isTextLikeDarkBg)){let E=xo(P.data,{targetDarkBg:u.isDarkTheme,transparentBg:!0,sourceBgMode:T.isTextLikeLightBg?"light":"dark"});P.data.set(E),w.putImageData(P,0,0);let M=g.toDataURL("image/png");return Eo(c,M),{src:M,mode:"transparent-text"}}return u.isDarkTheme&&u.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Lt=0;function ze(e,u,c){Lt+=1;let l=Lt,f=Array.from(e.querySelectorAll("img"));if(f.length===0)return;let x=u.transparentImageBackground||u.isDarkTheme&&u.invertImageInDarkMode,h=0;for(let g of f){if(g.getAttribute("data-bf-cover")==="true"||g.closest(".bf-cover-page")){g.removeAttribute("data-bf-invert"),g.removeAttribute("data-bf-processed");continue}let w=g.getAttribute("data-bf-orig-src")||g.getAttribute("src")||"";if(!w)continue;if(g.hasAttribute("data-bf-orig-src")||g.setAttribute("data-bf-orig-src",w),!x||We(w)){g.getAttribute("src")!==w&&g.setAttribute("src",w),g.removeAttribute("data-bf-invert"),g.removeAttribute("data-bf-processed");continue}let P=g.dataset.bfResolvedUrl||g.currentSrc||g.src||w;P&&!P.startsWith("data:image/png")&&(g.dataset.bfResolvedUrl=P);let T=g.dataset.bfResolvedUrl||w;h+=1,To(T,u).then(E=>{l!==Lt||!e.contains(g)||(E.mode==="transparent-text"?(g.removeAttribute("data-bf-invert"),g.setAttribute("data-bf-processed","transparent"),g.setAttribute("src",E.src)):E.mode==="css-invert"?(g.removeAttribute("data-bf-processed"),g.getAttribute("src")!==w&&g.setAttribute("src",w),g.setAttribute("data-bf-invert","true")):(g.removeAttribute("data-bf-invert"),g.removeAttribute("data-bf-processed"),g.getAttribute("src")!==w&&g.setAttribute("src",w)))}).finally(()=>{h-=1,h===0&&l===Lt&&c&&c()})}}function Co(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Po=/[\p{L}\p{N}_]/u;function kt(e){return!!e&&Po.test(e)}function qe(e){return!Array.isArray(e)||e.length===0?[]:e.map((c,l)=>({rule:c,index:l})).filter(({rule:c})=>!!(c&&c.enabled!==!1&&c.originalTerm&&c.originalTerm.length>0)).sort((c,l)=>{let f=l.rule.originalTerm.length-c.rule.originalTerm.length;return f!==0?f:c.index-l.index}).map(({rule:c})=>({rule:c,wholeWord:c.wholeWord!==!1,startsWord:kt(c.originalTerm[0]),endsWord:kt(c.originalTerm[c.originalTerm.length-1]),regex:new RegExp(Co(c.originalTerm),c.caseSensitive?"g":"gi")}))}function Ge(e,u){if(!e||u.length===0)return[{text:e,ruleId:null,originalText:null}];let c=new Array(u.length);for(let x=0;x<u.length;x++)c[x]={start:-1,end:-1,matchedText:""};let l=[],f=0;for(;f<e.length;){let x=-1,h=-1,g=null,w="";for(let P=0;P<u.length;P++){let T=c[P];if(T.start===-2)continue;let E=u[P];if(T.start<f){E.regex.lastIndex=f;let M=E.regex.exec(e),S=!1;for(;M;){let R=M.index,I=R+M[0].length;if(E.wholeWord){let G=!E.startsWord||R===0||!kt(e[R-1]),D=!E.endsWord||I>=e.length||!kt(e[I]);if(!G||!D){E.regex.lastIndex=R+1,M=E.regex.exec(e);continue}}T.start=R,T.end=I,T.matchedText=M[0],S=!0;break}if(!S){T.start=-2;continue}}(x===-1||T.start<x||T.start===x&&T.end-T.start>h-x)&&(x=T.start,h=T.end,g=E.rule,w=T.matchedText)}if(g===null||x===-1){if(f===0)return[{text:e,ruleId:null,originalText:null}];l.push({text:e.slice(f),ruleId:null,originalText:null});break}x>f&&l.push({text:e.slice(f,x),ruleId:null,originalText:null}),l.push({text:g.replacementTerm??"",ruleId:g.id,originalText:w}),f=Math.max(h,x+1)}return l.length>0?l:[{text:e,ruleId:null,originalText:null}]}function te(e,u,c=1,l=1){let f=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),x=Math.max(.7,Math.min(2,Number.isFinite(u)?u:1)),h=Math.max(.75,Math.min(1.35,Number.isFinite(c)?c:1)),g=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),w=Math.abs(h-g)>.03?h/g:1;return Math.round(f*x*w*10)/10}function Ue(e,u){return e?`#bf-reader-content { text-shadow: ${u?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function Ye(e){return e?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var So=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function Ke(e){if(!e)return null;let u=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let c of So)if(c.pattern.test(u))return c.weights;return null}function Xe(e,u){let c=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!u||u.length===0)return c;let l=u[0],f=Math.abs(c-l);for(let x=1;x<u.length;x++){let h=u[x],g=Math.abs(c-h);(g<f||g===f&&h<l)&&(l=h,f=g)}return l}function Je(e){if(!e)return!1;let u=/text-shadow\s*:\s*([^;!}]+)/gi,c=u.exec(e);for(;c;){let l=c[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;c=u.exec(e)}return!1}function vo(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function pt(e){if(e.length===0)return 0;let u=[...e].sort((f,x)=>f.value-x.value),c=u.reduce((f,x)=>f+Math.max(1,x.weight),0),l=0;for(let f of u)if(l+=Math.max(1,f.weight),l>=c/2)return f.value;return u[u.length-1].value}function je(e,u=1,c=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(u)?u:1)),f=e.reduce((v,O)=>v+Math.max(0,O.chars),0);if(e.length===0||f<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:c,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let x=e.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/l,weight:Math.max(1,v.chars)})),h=x.length>0?pt(x):18,g=Math.max(10,Math.min(36,Math.round(h))),w=e.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),P=w.length>0?pt(w):400,T=Math.max(300,Math.min(800,Math.round(P/100)*100)),E=0,M=0,S=0,R={},I=[],G=[],D=[];for(let v of e){let O=Math.max(1,v.chars);v.isItalic&&(E+=O),v.isUnderline&&(M+=O),v.hyphenAuto&&(S+=O);let st=vo(v.textAlign);R[st]=(R[st]??0)+O;let lt=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?I.push({value:v.lineHeightPx/lt,weight:O}):I.push({value:1.5,weight:O}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&G.push({value:v.marginBottomPx/lt,weight:O}),Number.isFinite(v.letterSpacingPx)&&D.push({value:v.letterSpacingPx/lt,weight:O})}let U=I.length>0?pt(I):1.7,z=Math.max(1.1,Math.min(2.6,Math.round(U*20)/20)),J=G.length>0?pt(G):1.15,j=Math.max(0,Math.min(2.2,Math.round(J*20)/20)),$=D.length>0?pt(D):0,Z=Math.max(-.04,Math.min(.24,Math.round($*100)/100)),Y="epub-default",Q=0;for(let[v,O]of Object.entries(R))O>Q&&(Y=v,Q=O);return{hasProse:!0,fontSizePx:g,fontWeight:T,fontItalic:E>f*.6,fontUnderline:M>f*.6,textShadow:c,lineHeight:z,paragraphSpacingEm:j,letterSpacingEm:Z,textAlign:Y,hyphenation:S>f*.5}}var ee=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Rt=`:root #bf-page-frame #bf-reader-content div${ee}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Lo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,ko=new Set(["p","li","dd","dt","td","blockquote","div"]);function Ze(e,u,c=1,l=1){let f=Math.max(10,Math.min(36,Number.isFinite(u)?u:18)),x=te(f,1,c,l),h=Number.isFinite(e)?e:x;return Math.round((h-x)*10)/10}function At(e,u,c=1,l=1,f=8,x=96){let h=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),g=Math.max(.75,Math.min(1.35,Number.isFinite(c)?c:1)),w=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),P=Math.abs(g-w)>.03?g/w:1,T=Number.isFinite(u)?u:0,E=Math.max(f,Math.min(x,h*P+T));return Math.round(E*10)/10}function Qe(e,u){let c=(e.tagName||"").toLowerCase();if(!ko.has(c)||c==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&Lo.test(e.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(u)?u:18));return!(e.origCssPx>=l+1.25||e.origCssPx<=l-1.25&&e.textLength<240)}function tn(e){return e?`
      :root #bf-page-frame #bf-reader-content p,
      ${Rt},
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
      }`:""}function en(e,u,c){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Rt} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${e}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${u}
        ${c?"text-decoration: underline !important;":""}
      }`}function nn(e,u){return e==="VERTICAL_SCROLL"?u?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":u?"bfChapterEnterNext":"bfChapterEnterPrev"}function Ve(e){return(e||"").replace(/\s+/g," ").trim()}function on(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function rn(e,u,c,l){let f=Ve(c);if(!f||!Array.isArray(e)||e.length===0)return null;let x=null;for(let h of e)if(!(!h||h.enabled===!1)&&!(l&&l.has(h.id))&&Ve(h.originalText)===f){if(h.elementPath&&u&&h.elementPath===u)return h;x||(x=h)}return x}var Ro=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,an=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,sn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Ao=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function ln(e,u,c,l,f){if((e||"").toLowerCase().includes("backlink"))return!0;let h=(u||"").trim();return h.length>0&&an.test(h)||c&&sn.test(c)?!0:!!(l&&f)}function cn(e,u,c){let l=(e||"").toLowerCase();if(l.includes("backlink"))return!1;let f=(u||"").trim();return f.length>0&&an.test(f)||c&&sn.test(c)?!1:l.includes("noteref")||l.includes("footnote")||f.length>0&&f.length<=6&&Ro.test(f)?!0:Ao.test(c||"")}function un(e,u=""){let c=(e||"").trim();if(!c)return null;let l=c.indexOf("#");if(l<0)return null;let f=c.slice(l+1).trim();if(!f)return null;let x=c.slice(0,l).trim();if(!x)return f;if(/^[a-z][a-z0-9+.-]*:/i.test(x))return null;let h=P=>{try{return decodeURIComponent(P)}catch{return P}},g=h(x).replace(/\\/g,"/").replace(/^\.\//,""),w=h(u).replace(/\\/g,"/");if(!w)return null;if(w.toLowerCase().endsWith("/"+g.toLowerCase())||w.toLowerCase()===g.toLowerCase())return f;if(!g.includes("/")){let P=w.split("/").pop()||"";if(P&&P.toLowerCase()===g.toLowerCase())return f}return null}var No=new Set(["small","sup","sub","font"]);function mn(e,u,c,l){let f=(e||"").toLowerCase();return!No.has(f)||l?!1:f==="sup"||f==="sub"?c>=60||u>=2&&c>=25:u>=3&&c>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let u=1,c=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",f=0,x=0,h=0,g=1,w=[0],P=null,T=null,E=null,M=null,S=null,R=null,I=null,G="",D=24,U=24,z=24,J=24,j=null,$=!1,Z=!1,Y="",Q=null,v=null,O="",st="[]",lt="[]",ne="[]",oe="false:false",Nt="false:false:false",re=!1,Bt=!0,nt=18,ae=null,ie=null,bt=new WeakMap,It=[],xt=new WeakMap,yt=[];function W(){let t=window.visualViewport,a=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),n=(a?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function K(t,a){try{let n=JSON.stringify({schema:u,sessionId:c,type:t,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function Ot(){if(yt.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&yt.push({el:n,text:n.textContent||""})})}function se(){try{let t=document.body||document.documentElement;if(!t)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",t.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");t.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let dn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",fn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),hn=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function gn(t,a){let n=[],r=t,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let s=r.getAttribute("role");s&&n.push(s);let i=r.getAttribute("epub:type");i&&n.push(i),r=r.parentElement,o+=1}return n.join(" ")}function pn(){for(let t of It)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function bn(t,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),s=[],i=new WeakMap,b=t.querySelectorAll(dn);for(let m=0;m<b.length;m++){let d=b[m];if(d.hasAttribute("data-bf-glossary")||d.hasAttribute("data-bf-ann")||d.hasAttribute("data-bf-bionic")||d.hasAttribute("data-bf-firstword")||d.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let p=d.tagName.toLowerCase(),C=window.getComputedStyle(d),L=Number.parseFloat(C.fontSize||"");if(!Number.isFinite(L)||L<1)continue;let y=Math.round(L/o*100)/100,N=d.style.getPropertyValue("font-size"),k=d.style.getPropertyPriority("font-size"),A=!!N;if(fn.has(p)){let B=!d.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img"),_=(d.textContent||"").replace(/\s+/g," ").trim().length,q=gn(d,t),F=Qe({tagName:p,origCssPx:y,textLength:_,hasExplicitInlineFontSize:A,semanticHints:q,isLeafBlock:B},n),H=!F&&y<n?8:9;i.set(d,y),s.push({el:d,tagName:p,origCssPx:y,origInlineFontSize:N,origInlinePriority:k,isUnifiedProse:F,minPx:H})}else{let B=n,_=d.parentElement;for(;_&&_!==t;){let it=i.get(_);if(it!==void 0){B=it;break}_=_.parentElement}let q=`${typeof d.className=="string"?d.className:""} ${d.id||""} ${d.getAttribute("role")||""} ${d.getAttribute("epub:type")||""}`,F=hn.test(q),H=p==="small"||p==="sub"||p==="sup";if(!H&&!A&&!F&&Math.abs(y-B)<.75)continue;let at=y<n||H?8:9;i.set(d,y),s.push({el:d,tagName:p,origCssPx:y,origInlineFontSize:N,origInlinePriority:k,isUnifiedProse:!1,minPx:at})}}It=s,ae=r}function xn(t,a,n,r){let o=Ze(t,nt,a,n),s=r&&Math.abs(o)<.05;for(let i of It){if(!i.el.isConnected)continue;if(s){if(i.isUnifiedProse&&Math.abs(i.origCssPx-nt)>=.4){let d=At(nt,0,a,n,i.minPx,96);i.el.style.setProperty("font-size",`${d}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}else if(!i.isUnifiedProse&&Bt&&(i.tagName==="p"||i.tagName==="li"||i.tagName==="dd"||i.tagName==="dt"||i.tagName==="td"||i.tagName==="blockquote"||i.tagName==="div")&&Math.abs(i.origCssPx-nt)>=.5){let d=At(i.origCssPx,0,a,n,i.minPx,96);i.el.style.setProperty("font-size",`${d}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}else i.el.hasAttribute("data-bf-fs-shifted")&&(i.origInlineFontSize?i.el.style.setProperty("font-size",i.origInlineFontSize,i.origInlinePriority||""):i.el.style.removeProperty("font-size"),i.el.removeAttribute("data-bf-fs-shifted"));continue}let b=i.isUnifiedProse?nt:i.origCssPx,m=At(b,o,a,n,i.minPx,96);i.el.style.setProperty("font-size",`${m}px`,"important"),i.el.setAttribute("data-bf-fs-shifted","1")}}function le(t=!0,a=!0){let n=V();Ot();let r=se(),o=yt.some(d=>Je(d.text));if(!o){let d=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),p=Math.min(40,d.length);for(let C=0;C<p;C++){let L=window.getComputedStyle(d[C]).textShadow;if(L&&L!=="none"){o=!0;break}}}let s=[],i=n.querySelectorAll("p, li, blockquote, dd");for(let d=0;d<i.length&&s.length<24;d++){let p=i[d];(p.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(p)}if(s.length<24){let d=n.querySelectorAll(`div${ee}`);for(let p=0;p<d.length&&s.length<24;p++){let C=d[p];if(C.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(C.textContent||"").replace(/\s+/g," ").trim().length>=16&&s.push(C)}}let b=s.map(d=>{let p=window.getComputedStyle(d),C=(d.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(p.fontSize||"18")||18,y=Number.parseInt(p.fontWeight||"400",10)||400,N=p.fontStyle==="italic"||p.fontStyle==="oblique",A=(p.textDecorationLine||p.textDecoration||"").toLowerCase().includes("underline"),B=Number.parseFloat(p.lineHeight||""),_=Number.isFinite(B)&&B>0?B:null,q=Number.parseFloat(p.marginBottom||"0")||0,F=Number.parseFloat(p.letterSpacing||"0"),H=Number.isFinite(F)?F:0,at=(p.hyphens||p.webkitHyphens||"").toLowerCase();return{chars:C,fontSizePx:L,fontWeight:y,isItalic:N,isUnderline:A,lineHeightPx:_,marginBottomPx:q,letterSpacingPx:H,textAlign:p.textAlign||"start",hyphenAuto:at==="auto"}}),m=je(b,r,o);Bt=m.hasProse,nt=m.fontSizePx,bn(n,r,nt,a),t&&K("epubCss",{hasProse:m.hasProse,fontSizePx:m.fontSizePx,fontWeight:m.fontWeight,fontItalic:m.fontItalic,fontUnderline:m.fontUnderline,textShadow:m.textShadow,lineHeight:m.lineHeight,paragraphSpacingEm:m.paragraphSpacingEm,letterSpacingEm:m.letterSpacingEm,textAlign:m.textAlign,hyphenation:m.hyphenation,zoomScale:r})}function V(){if(M&&document.body.contains(M))return E=document.getElementById("bf-page-frame"),M;let t=document.getElementById("bf-reader-content");if(t)return M=t,t.classList.add("bookflow-reader-prose"),E=document.getElementById("bf-page-frame"),t;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),E=a,M=n,yn(n),Ot(),n}function yn(t){let a=t.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let s=a[o];if(s.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let i=(s.textContent||"").replace(/\s+/g," ").trim().length;if(i<12||s.children.length!==1)continue;let b=s.children[0],m=b.tagName.toLowerCase();if(m!=="small"&&m!=="sup"&&m!=="sub"&&m!=="font")continue;let d=(b.textContent||"").replace(/\s+/g," ").trim().length;d<Math.floor(i*.92)||n.push({el:b,tag:m,len:d})}let r=0;for(;r<n.length;){let o=n[r].tag,s=r+1,i=n[r].len;for(;s<n.length&&n[s].tag===o;)n[s].len>i&&(i=n[s].len),s++;if(mn(o,s-r,i,!1))for(let b=r;b<s;b++){let m=n[b].el,d=m.parentNode;if(d){for(;m.firstChild;)d.insertBefore(m.firstChild,m);d.removeChild(m)}}r=s}}function En(){if(S&&S.parentNode===document.body)return S;let t=document.getElementById("bf-end-spacer");if(t)return S=t,t;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),S=a,a}function Mn(){if(P&&P.parentNode)return P;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),P=t,t}function wn(){if(T&&T.parentNode)return T;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),T=t,t}function et(t,a){let n=t.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let s=r.getAttribute("data-bf-orig");if(s!==null){o.replaceChild(document.createTextNode(s),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),t.normalize())}function ce(t,a){let n=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let s=o.parentElement;s&&o.nodeValue&&o.nodeValue.trim().length>0&&!s.closest(a)&&n.push(o),o=r.nextNode()}return n}function Tn(t,a){if(et(t,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let s=JSON.parse(a);Array.isArray(s)&&(n=s)}catch{return}let r=qe(n);if(r.length===0)return;let o=ce(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let s of o){let i=s.nodeValue||"",b=Ge(i,r);if(b.length===1&&b[0].ruleId===null)continue;let m=s.parentNode;if(!m)continue;let d=document.createDocumentFragment();for(let p of b)if(p.ruleId===null)p.text&&d.appendChild(document.createTextNode(p.text));else{let C=document.createElement("span");C.setAttribute("data-bf-glossary",p.ruleId),C.setAttribute("data-bf-orig",p.originalText??""),C.className="bf-glossary-term",C.textContent=p.text,d.appendChild(C)}m.replaceChild(d,s)}}let Cn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",_t="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Et(t,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,s=o.tagName.toLowerCase();if(s==="script"||s==="style")return"";if(s==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let i="";for(let b=0;b<o.childNodes.length;b++)i+=n(o.childNodes[b]);return i};return n(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Pn(t){let a=[],n=t.querySelectorAll(Cn);for(let r=0;r<n.length;r++){let o=n[r];o===t||o.closest("script, style, svg")||o.querySelector(_t)||a.push(o)}return a}function Sn(t,a){let n=a;for(;n&&n!==t&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector(_t)||o==="div"&&!r.querySelector(_t))return r}n=n.parentNode}return null}function vn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=bt.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function Ln(t,a){if(vn(t),!a||a==="[]")return;let n=[];try{let i=JSON.parse(a);Array.isArray(i)&&(n=i)}catch{return}let r=n.filter(i=>!!(i&&i.enabled!==!1&&i.originalText));if(r.length===0)return;let o=Pn(t),s=new Set;for(let i of o){let b=bt.get(i);if(!b){if(b={origHtml:i.innerHTML,origText:Et(i,!0),elementPath:Mt(i)},!b.origText)continue;bt.set(i,b)}let m=rn(r,b.elementPath,b.origText,s);if(!m)continue;s.add(m.id);let d=on(m.editedText),p=document.createDocumentFragment();d.split(`
`).forEach((L,y)=>{y>0&&p.appendChild(document.createElement("br")),L.length>0&&p.appendChild(document.createTextNode(L))}),i.textContent="",i.appendChild(p),i.setAttribute("data-bf-para-edit",m.id),i.classList.add("bf-para-edited")}}function kn(t,a){let n=t.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),s=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${s}, ${a})`}function Rn(t,a){if(et(t,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=ce(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let s=(o.quoteExact||"").trim();if(s)for(let i=0;i<r.length;i++){let b=r[i],m=b.nodeValue||"",d=m.indexOf(s);if(d===-1)continue;let p=b.parentNode;if(!p)break;let C=document.createDocumentFragment(),L=d>0?document.createTextNode(m.slice(0,d)):null;L&&C.appendChild(L);let y=document.createElement("span");y.setAttribute("data-bf-ann",o.id),y.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(y.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,y.style.paddingBottom="1px"):o.style==="strike"?(y.style.textDecoration="line-through",y.style.textDecorationColor=o.colorHex||"#F59E0B",y.style.textDecorationThickness="2px"):o.style==="wavy"?(y.style.textDecoration="underline wavy",y.style.textDecorationColor=o.colorHex||"#F59E0B"):(y.style.backgroundColor=kn(o.colorHex||"#FACC15",.34),y.style.borderRadius="3px",y.style.padding="0 1px"),o.note&&o.note.trim().length>0&&y.setAttribute("data-bf-has-note","1"),y.textContent=m.slice(d,d+s.length),C.appendChild(y);let N=d+s.length<m.length?document.createTextNode(m.slice(d+s.length)):null;N&&C.appendChild(N),p.replaceChild(C,b);let k=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&k.push(L),N&&N.nodeValue&&N.nodeValue.trim().length>0&&k.push(N),r.splice(i,1,...k);break}}}function An(t,a,n){if(et(t,"data-bf-bionic"),et(t,"data-bf-firstword"),!a&&!n)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let s=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),i=[],b=s.nextNode();for(;b;){let d=b.parentElement;d&&b.nodeValue&&b.nodeValue.trim()&&!d.closest('pre, code, script, style, a[role="doc-noteref"]')&&i.push(b),b=s.nextNode()}let m=!1;for(let d of i){let p=d.nodeValue||"",C=d.parentNode;if(!C)continue;let L=p.split(/(\s+)/),y=document.createDocumentFragment(),N=!1;for(let k of L){if(!k||/^\s+$/.test(k)){y.appendChild(document.createTextNode(k));continue}let A=k.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!m&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(k)){m=!0,N=!0;let B=document.createElement("span");B.setAttribute("data-bf-firstword","1"),B.style.fontWeight="700",B.style.color="var(--bf-link)",B.textContent=k,y.appendChild(B);continue}if(a&&A){N=!0;let B=A[1],_=A[2],q=A[3],F=_.length<=3?1:Math.ceil(_.length*.48);B&&y.appendChild(document.createTextNode(B));let H=document.createElement("span");H.setAttribute("data-bf-bionic","1"),H.style.fontWeight="700",H.textContent=_.slice(0,F),y.appendChild(H),y.appendChild(document.createTextNode(_.slice(F)+q));continue}y.appendChild(document.createTextNode(k))}N&&C.replaceChild(y,d)}})}function Nn(t){Ot();for(let n of yt)n.el.textContent=t?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!t})}function Bn(t,a,n){t.querySelectorAll("[style]").forEach(o=>{let s=o;if(s.hasAttribute("data-bf-ann")||s.hasAttribute("data-bf-bionic")||s.hasAttribute("data-bf-firstword"))return;if(n)s.style.removeProperty("color"),s.style.removeProperty("background-color");else if(a){let b=(s.style.color||"").trim().toLowerCase();(b==="black"||b==="#000"||b==="#000000"||b.startsWith("rgb(0,"))&&s.style.removeProperty("color")}let i=(s.style.fontSize||"").trim().toLowerCase();(i==="0"||i==="0px"||i==="0pt"||i==="0em")&&s.style.removeProperty("font-size"),(s.style.position==="fixed"||s.style.position==="absolute")&&(s.style.position="static")})}function In(t,a){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let s=xt.get(o);s&&(s.margin?o.style.setProperty("margin",s.margin):(s.marginTop&&o.style.setProperty("margin-top",s.marginTop),s.marginBottom&&o.style.setProperty("margin-bottom",s.marginBottom)),s.lineHeight&&o.style.setProperty("line-height",s.lineHeight),xt.delete(o))}else{if(xt.has(o)||xt.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let s=o.style.getPropertyValue("margin-left"),i=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),s&&o.style.setProperty("margin-left",s),i&&o.style.setProperty("margin-right",i)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function ue(t){let a={...t};delete a.targetPage,delete a.scrollToEnd,j=a,x+=1;let n=l;t.mode&&(l=t.mode);let r=document.documentElement,o=V(),s=Mn(),i=wn(),b=t.customFontsCss||"";b!==Y&&(i.textContent=b,Y=b);let m=!!(t.usePublisherStyles??!0);Q!==m&&(Nn(m),Q=m,v=null),ae!==m&&(pn(),s.textContent="",v=null,le(!1,m));let{vw:d,vh:p}=W(),C=Math.max(4,Number(t.marginHorizontalPx??24)),L=Math.max(4,Number(t.marginVerticalPx??24)),y=Math.max(4,Number(t.marginLeftPx??C)),N=Math.max(4,Number(t.marginRightPx??C)),k=Math.max(4,Number(t.marginTopPx??L)),A=Math.max(4,Number(t.marginBottomPx??L));D=Math.round((k+A)/2),U=y,z=k,J=A;let B=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),_=Math.max(.7,Math.min(2,Number(t.fontScale??1))),q=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),F=v??(v=se()),H=te(B,_,q,F),at=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",it=!!t.isEpubDefault,qn=Math.max(300,Math.min(800,Number(t.fontWeight??400))),Gn=it?null:Ke(at),be=Xe(qn,Gn),Dt=!!(t.fontItalic??!1),xe=!!(t.fontUnderline??!1),Un=!!(t.textShadow??!1),Yn=!!(t.fontSmoothing??!0),Kn=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),Xn=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),Jn=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),ye=t.textAlign||"epub-default",Ee=ye!=="epub-default",ft=!!(t.preservePublisherTypography??(it&&m)),jn=t.backgroundColor||"#F7F3EA",Zn=t.textColor||"#231F1A",Qn=t.linkColor||"#1D4ED8",ut=!!(t.isDarkTheme??!1),Wt=!!(t.overridePublisherColors??!0),Me=!!(t.hyphenation??!1),to=!!(t.indentFirstLine??!1),eo=!!(t.trimBlankLines??!1),no=!!(t.twoColumnOnWide??!1),zt=!!(t.invertImageInDarkMode??!1),Vt=!!(t.transparentImageBackground??!1),oo=!!(t.hasBackgroundTexture??!1),qt=Ie({viewportWidthPx:d,marginLeftPx:y,marginRightPx:N,twoColumnOnWide:no});r.style.setProperty("--bf-bg",jn),r.style.setProperty("--bf-fg",Zn),r.style.setProperty("--bf-link",Qn),r.style.setProperty("--bf-font-family",at),r.style.setProperty("--bf-font-size",`${H}px`),r.style.setProperty("--bf-font-weight",String(be)),r.style.setProperty("--bf-line-height",String(Kn)),r.style.setProperty("--bf-para-gap",`${Xn}em`),r.style.setProperty("--bf-letter-spacing",`${Jn}em`),r.style.setProperty("--bf-margin-h",`${C}px`),r.style.setProperty("--bf-margin-v",`${L}px`),r.style.setProperty("--bf-text-align",Ee?ye:"start");let Gt=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",ro=l==="PROTO_B_CONTROLLED_LAYOUT";o.style.transform="",E&&(E.style.height=""),G="";let ao=Wt?`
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
      }`:"",we=Gt?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        border: 0 !important;
        width: ${d}px !important;
        height: ${p}px !important;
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
        height: ${p}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${p}px !important;
        padding: ${k}px ${N}px ${A}px ${y}px !important;
        column-width: ${qt.columnWidthPx}px !important;
        column-gap: ${qt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
      }`:ro?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(d)}px !important;
        height: ${Math.round(p)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${k}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(p)-k-A)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${N}px 0 ${y}px !important;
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
        padding: ${k}px ${N}px ${A}px ${y}px !important;
        overflow-x: hidden;
      }`,io=Math.max(160,Math.floor(p)-k-A-24),Ut=Gt?`${qt.contentMaxWidthPx}px`:"100%",Te=oo?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",ht=it?"":"font-family: var(--bf-font-family) !important;",gt=Ee?"text-align: var(--bf-text-align) !important;":"",so=Dt?"font-style: italic !important;":"font-style: normal !important;",Ce=Dt?"font-style: italic !important;":"",Pe=xe?"text-decoration: underline !important;":"text-decoration: none;",Se=Ue(Un,ut),Pt=Ye(Yn),lo=to?"#bf-reader-content p { text-indent: 1.6em !important; }":"",co=eo?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",uo=Math.abs(q-F)>.03?`font-size: ${(q/F*100).toFixed(2)}%;`:"",mo=tn(Bt),fo=en(ht,Ce,xe),ho=ft?`
      html {
        ${uo}
      }
      html, body {
        ${Te}
        color: var(--bf-fg);
        ${Pt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Me?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${we}
      #bf-reader-content {
        ${Pt}
        ${gt}
      }
      ${mo}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${gt}
        text-wrap: balance;
      }
      ${Se}
      `:`
      html, body {
        ${Te}
        color: var(--bf-fg);
        ${ht}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${Pt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Me?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${we}
      #bf-reader-content {
        ${ht}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${Pt}
        ${gt}
        ${Pe}
      }
      #bf-reader-content p,
      ${Rt},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${ht}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${gt}
        ${so}
        ${Pe}
      }
      ${fo}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${ht}
        ${gt}
        ${Ce}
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
      ${Se}
      `;s.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${ho}
      ${lo}
      ${co}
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
        max-width: ${Ut} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${io}px !important;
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
        max-width: ${Ut} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Ut} !important;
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
      ${ao}
    `;let ve=`${ut}:${Wt}`;ve!==O&&(Bn(o,ut,Wt),O=ve),ie!==ft&&(In(o,ft),ie=ft),xn(H,q,F,ft);let Yt=t.paragraphEditsJson||"[]",Kt=t.glossaryJson||"[]",Xt=t.annotationsJson||"[]",Le=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,ke=Yt!==lt;ke&&(et(o,"data-bf-bionic"),et(o,"data-bf-firstword"),et(o,"data-bf-ann"),et(o,"data-bf-glossary"),Ln(o,Yt),lt=Yt);let Re=ke||Kt!==st,Ae=Re||Xt!==ne,go=Ae||Le!==oe;Re&&(Tn(o,Kt),st=Kt),Ae&&(Rn(o,Xt),ne=Xt),go&&(An(o,!!t.bionicReading,!!t.highlightFirstWord),oe=Le);let Jt=`${ut}:${Vt}:${zt}`,Ne=Vt||ut&&zt;if(Jt!==Nt&&(Ne||re)){Nt=Jt,re=Ne;let Zt=x;ze(o,{transparentImageBackground:Vt,invertImageInDarkMode:zt,isDarkTheme:ut},()=>{if(Zt!==x)return;let St=vt($,Z);ct(St?Number.MAX_SAFE_INTEGER:h,!1,St)})}else Nt=Jt;!Gt&&!t.scrollToEnd&&(n!==l||t.targetPage===0)&&window.scrollTo(0,0);let jt=document.fonts;if(!it&&jt&&typeof jt.load=="function"){let Zt=at.split(",")[0]?.trim()||"Literata",St=Dt?"italic ":"";jt.load(`${St}${be} ${H}px ${Zt}`).catch(()=>{})}On(x),_n(o,x)}function On(t){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(t!==x)return;let n=vt($,Z);ct(n?Number.MAX_SAFE_INTEGER:h,!n,n),K("fontsSettled",{epoch:t})}).catch(()=>{})}function _n(t,a){t.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let s=()=>{if(a!==x)return;let i=vt($,Z);ct(i?Number.MAX_SAFE_INTEGER:h,!1,i)};o.addEventListener("load",s,{once:!0}),o.addEventListener("error",s,{once:!0})})}let Fn=new Set(["img","svg","table","figure","pre"]),me="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Hn(t){let a=[],n=t.querySelectorAll(me),r=t.getBoundingClientRect(),o=I??(I=document.createRange());for(let s=0;s<n.length;s++){let i=n[s],b=i.tagName.toLowerCase();if(Fn.has(b)){let d=i.getBoundingClientRect();d.height>0&&a.push({top:d.top-r.top,bottom:d.bottom-r.top});continue}if((b==="blockquote"||b==="li")&&i.querySelector(me))continue;try{o.selectNodeContents(i);let d=o.getClientRects();if(d.length>0){for(let p=0;p<d.length;p++){let C=d[p];C.height>0&&C.width>0&&a.push({top:C.top-r.top,bottom:C.bottom-r.top})}continue}}catch{}let m=i.getBoundingClientRect();m.height>0&&a.push({top:m.top-r.top,bottom:m.bottom-r.top})}try{o.collapse(!0)}catch{}return a}function de(t,a,n){let r=V(),o=Math.max(120,Math.floor(n)-z-J),s=a[t]??0,i=t+1<a.length?a[t+1]:s+o,b=Math.max(1,Math.min(o,i-s+2));E&&E.style.setProperty("height",`${b}px`,"important"),r.style.transform=Fe(s,window.devicePixelRatio||1)}function ct(t,a=!1,n=!1){let r=performance.now(),{vw:o,vh:s}=W(),i=V(),b=En();b.style.display="none";let m=1,d=0,p=[];if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let k=Math.max(o,document.documentElement.scrollWidth,i.scrollWidth);m=Oe(k,o),p=[];let A=n?Math.max(0,m-1):t??h;d=tt(A,m),b.style.display="block",b.style.left=`${_e(m,o)}px`,window.scrollTo({left:d*o,top:0,behavior:"auto"})}else if(l==="PROTO_B_CONTROLLED_LAYOUT"){let k=Math.max(120,Math.floor(s)-z-J);i.style.transform="";let A=Math.max(k,i.scrollHeight),B=Hn(i);p=Be(B,k,A),m=Math.max(1,p.length);let _=n?Math.max(0,m-1):t??h;d=tt(_,m),de(d,p,s)}else{let k=Math.max(s,document.documentElement.scrollHeight,i.scrollHeight);if(p=[],m=Math.max(1,Math.ceil(k/s)),n){let A=Math.max(0,k-s);window.scrollTo({top:A,left:0,behavior:"auto"}),d=Math.max(0,m-1)}else if(typeof t=="number"&&t>0){let A=tt(t,m),B=Math.max(0,k-s),_=A>=m-1?B:A*s;window.scrollTo({top:_,left:0,behavior:"auto"}),d=A}else d=tt(Math.round((window.scrollY||0)/s),m)}let C=`${l}:${m}:${Math.round(o*100)}x${Math.round(s*100)}:${p.length}:${p[p.length-1]??0}`;if(a&&C===G&&!n)return;G=C,f+=1,g=m,h=d,w=p;let L=Math.round((performance.now()-r)*100)/100,y=i.querySelector("p")||i,N=window.getComputedStyle(y);K("layout",{mode:l,layoutVersion:f,pageCount:g,currentPage:h,viewportWidth:Math.round(o),viewportHeight:Math.round(s),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:w,measureMs:L,computedSample:{fontSizePx:Number.parseFloat(N.fontSize||"18")||18,lineHeightPx:Number.parseFloat(N.lineHeight||"27")||27,fontWeight:Number.parseInt(N.fontWeight||"400",10)||400}}),ot()}function Mt(t){let a=[],n=t,r=V();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,s=o.parentNode.children,i=0;for(let b=0;b<s.length;b++)if(s[b]===o){i=b;break}a.unshift(`${o.tagName.toLowerCase()}[${i}]`)}n=n.parentNode}return a.join("/")||"root"}let $n="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Dn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function fe(t,a,n){let r=t.querySelectorAll($n),o=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",s=Math.max(4,Math.min(n*.4,z+4)),i=Math.max(4,Math.min(a*.4,U+4));for(let b=0;b<r.length;b++){let m=r[b],d=m.tagName.toLowerCase();if((d==="blockquote"||d==="li")&&m.querySelector(Dn))continue;let p=m.getBoundingClientRect();if(!(p.width<=0||p.height<=0)){if(o){if(p.right>i&&p.left<a-4&&p.bottom>0&&p.top<n)return m}else if(p.bottom>s&&p.top<n-4)return m}}return null}function Wn(){let t=V(),{vw:a,vh:n}=W(),r=Math.min(a-24,Math.max(48,U+16)),o=Math.min(n-24,z+28),s="",i="root",b,m=fe(t,a,n);if(m)i=Mt(m),m.id&&(b=m.id),s=(m.textContent||"").trim();else{let y=document.elementFromPoint(r,o);y&&y!==t&&t.contains(y)&&(i=Mt(y),y.id&&(b=y.id),s=(y.textContent||"").trim())}let d=s.replace(/\s+/g," ").trim(),p=d.slice(0,64),C=d.slice(64,96),L=g<=1?0:Math.min(1,Math.max(0,h/(g-1)));if(l==="VERTICAL_SCROLL"){let y=Math.max(0,document.documentElement.scrollHeight-n);L=y<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/y))}return{elementPath:i,elementId:b,textOffset:0,quotePrefix:"",quoteExact:p,quoteSuffix:C,chapterProgress:L}}function ot(){R=Wn();let{vw:t,vh:a}=W();K("location",{anchor:R,progressInChapter:R.chapterProgress,pageHint:{index:h,pageCount:g,layoutVersion:f,viewportWidth:Math.round(t),viewportHeight:Math.round(a)}})}function wt(t){let{vw:a,vh:n}=W();if(h=tt(t,g),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:h*a,top:0,behavior:"auto"});else if(l==="PROTO_B_CONTROLLED_LAYOUT")de(h,w,n);else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=h>=g-1?r:h*n;window.scrollTo({top:o,left:0,behavior:"auto"})}ot()}function zn(t){if(!t||t==="root")return null;let a=V(),n=t.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let s=Number.parseInt(o[2],10),i=a.children[s];if(!i)return null;a=i}return a}function Ft(t){let a=(t||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let b=document.getElementById(r);if(b)return b}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let s=r.toLowerCase(),i=document.querySelectorAll("[id], a[name]");for(let b=0;b<i.length;b++){let m=i[b],d=m.getAttribute("id");if(d&&d.toLowerCase()===s)return m;let p=m.getAttribute("name");if(p&&p.toLowerCase()===s)return m}return null}function he(t){let a=t.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=t.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=t.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function dt(t){let{vw:a}=W();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let n=he(t),r=Math.max(0,n.left+(window.scrollX||0)),o=tt(Math.floor((r+2)/a),g);wt(o)}else if(l==="PROTO_B_CONTROLLED_LAYOUT"){let n=V();n.style.transform="";let r=n.getBoundingClientRect(),o=he(t).top-r.top,s=0;for(let i=0;i<w.length&&w[i]<=o+12;i++)s=i;wt(s)}else t.scrollIntoView({behavior:"auto",block:"center"}),ot()}function Vn(t){let a=(t.fragment?Ft(t.fragment):null)||(t.elementId?Ft(t.elementId):null)||(t.elementPath?zn(t.elementPath):null);if(!a){if(typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:Math.round(t.chapterProgress*r),left:0,behavior:"auto"}),ot()}else g>1&&wt(Math.round(t.chapterProgress*(g-1)));return}dt(a)}function Ht(t){try{let a=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!a||typeof a!="object"||He(c,a.sessionId))return;switch(a.type){case"applyStyle":$=!!a.payload?.scrollToEnd,Z=!1,ue(a.payload||{}),ct(a.payload?.targetPage,!1,$);break;case"measure":ct(a.payload?.targetPage);break;case"goToPage":$=!1,wt(Number(a.payload?.index??0));break;case"goToEnd":{$=!0,Z=!1;let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),h=Math.max(0,g-1),ot();break}case"goToAnchor":Vn(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),K("selection",{active:!1,text:""});break}case"chapterEnter":{let n=V(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=l==="PROTO_B_CONTROLLED_LAYOUT"?"bfChapterEnterOpacity":nn(l,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{K("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ht),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ht):window.BookFlowBridge.onmessage=Ht);let ge='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',rt=null;document.addEventListener("click",t=>{let a=t.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let y=n.getAttribute("data-bf-ann");if(y){K("annotationTapped",{id:y});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",s=un(o,window.location.pathname||"");if(!s)return;let i=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,b=(r.textContent||"").trim(),m=Ft(s),d=!!r.closest(ge),p=!!(m&&!m.closest(ge));if(ln(i,b,s,d,p)){t.preventDefault(),t.stopPropagation(),m?dt(m):rt&&rt.isConnected&&dt(rt);return}if(cn(i,b,s)&&m&&!d){t.preventDefault(),t.stopPropagation(),rt=r;let y=m.closest("aside, li, p, div")||m,N=Et(y,!1).slice(0,1600)||(y.textContent||"").trim().slice(0,1600),{vw:k,vh:A}=W(),B=Qt(r.getBoundingClientRect(),k,A);K("footnoteTapped",{href:o,label:b||"Footnote",inlineHtml:N,bounds:B});return}m?(t.preventDefault(),t.stopPropagation(),dt(m)):d&&rt&&rt.isConnected&&(t.preventDefault(),t.stopPropagation(),dt(rt))}),window.addEventListener("touchstart",()=>{Z=!0,$=!1},{passive:!0});let Tt=null;window.addEventListener("scroll",()=>{Tt!==null&&window.clearTimeout(Tt),Tt=window.setTimeout(()=>{Tt=null;let{vw:t,vh:a}=W();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let n=tt(Math.round((window.scrollX||0)/t),g),r=n*t;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==h&&(h=n,ot())}else if(l==="VERTICAL_SCROLL"){let n=tt(Math.round((window.scrollY||0)/a),g);n!==h&&(h=n),ot()}},120)},{passive:!0});let Ct=null;window.addEventListener("resize",()=>{Ct!==null&&window.clearTimeout(Ct),Ct=window.setTimeout(()=>{Ct=null,v=null;let{vw:t,vh:a}=W(),n=V(),r=l==="VERTICAL_SCROLL",o=r&&window.scrollY||0,s=r?Math.max(0,document.documentElement.scrollHeight-a):0,i=r&&o>0?fe(n,t,a):null,b=i?i.getBoundingClientRect().top:void 0;if(j&&ue(j),r&&o>0){let{vh:m}=W(),d=Math.max(0,document.documentElement.scrollHeight-m),p=i&&i.isConnected&&b!==void 0?i.getBoundingClientRect().top-b:void 0,C=$e({oldScrollY:o,oldMaxScroll:s,newMaxScroll:d,anchorDeltaPx:p});window.scrollTo({top:C,left:0,behavior:"auto"})}ct(r?void 0:h,!0)},80)},{passive:!0});let $t=null;document.addEventListener("selectionchange",()=>{$t!==null&&window.clearTimeout($t),$t=window.setTimeout(()=>{let t=window.getSelection(),a=t?t.toString().trim():"";if(!a||!t||t.rangeCount===0){K("selection",{active:!1,text:""});return}let n=t.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:s}=W(),i=Qt(r,o,s),b=V(),m=Sn(b,n.commonAncestorContainer),d=null;if(m){let p=bt.get(m),C=p?p.origText:Et(m,!0),L=Et(m,!1),y=p?p.elementPath:Mt(m);(C||L)&&(d={elementPath:y,originalText:C.slice(0,16e3),currentText:L.slice(0,16e3)})}K("selection",{active:!0,text:a.slice(0,1200),rect:i,paragraph:d})},90)});async function pe(){V();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),le(),K("ready",{schema:u})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{pe()},{once:!0}):pe()})();})();
