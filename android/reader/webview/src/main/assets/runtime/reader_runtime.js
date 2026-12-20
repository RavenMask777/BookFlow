(()=>{function Qt(t,s,l){let i=Math.max(1,Math.floor(s)),g=Math.max(i,Math.ceil(l));if(t.length===0){let w=[0];for(let C=i;C<g;C+=i)w.push(C);return w}let x=!0,b=[],p=-1/0,M=-1/0;for(let w=0;w<t.length;w++){let C=t[w];if(!Number.isFinite(C.top)||!Number.isFinite(C.bottom))continue;let S=C.top<0?0:C.top,A=C.bottom;A<=S||((S<p||S===p&&A<M)&&(x=!1),p=S,M=A,b.push(S===C.top?C:{top:S,bottom:A}))}x||b.sort((w,C)=>w.top-C.top||w.bottom-C.bottom);let P=[0],T=0;for(let w=0;w<b.length;w++){let C=b[w];if(!(C.bottom<=T))for(;C.bottom>T+i;){let S=C.top>T+4?Math.floor(C.top):T+i;if(S<=T||S>=g)break;P.push(S),T=S}}for(;P[P.length-1]+i<g-2;)P.push(P[P.length-1]+i);return P}function en(t){let s=Number.isFinite(t.viewportWidthPx)?t.viewportWidthPx:360,l=Math.max(120,Math.round(s*1e3)/1e3),i=Math.max(0,Math.floor(t.marginLeftPx)),g=Math.max(0,Math.floor(t.marginRightPx));if(t.twoColumnOnWide&&l>=700){let b=Math.max(16,i+g),p=Math.max(120,Math.round((l-i-g-b)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:p,columnGapPx:b,contentMaxWidthPx:p}}let x=Math.max(120,Math.round((l-i-g)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:x,columnGapPx:i+g,contentMaxWidthPx:x}}function tn(t,s){let l=Math.max(1,s),g=(Math.max(l,t)-2)/l;return Math.max(1,Math.ceil(g))}function nn(t,s){let l=Math.max(1,Math.floor(Number.isFinite(t)?t:1)),i=Math.max(1,Number.isFinite(s)?s:360);return Math.max(0,Math.round((l*i-1)*1e3)/1e3)}function Re(t,s){return!!(t&&!s)}function te(t,s){if(!Number.isFinite(t))return 0;let l=Math.max(0,s-1);return Math.min(l,Math.max(0,Math.round(t)))}function Ao(t,s=1){if(!Number.isFinite(t)||t===0)return 0;let l=Number.isFinite(s)&&s>0?Math.min(8,Math.max(.5,s)):1;return Math.round(Math.round(t*l)/l*1e4)/1e4}function on(t,s=1){if(!Number.isFinite(t)||t<=0)return"none";let l=Ao(t,s);return l<=0?"none":`translateY(-${l}px)`}function rn(t,s){return!t||!s?!0:t!==s}function st(t,s,l){let i=Math.max(1,s),g=Math.max(1,l),x=T=>Number.isFinite(T)?Math.min(1,Math.max(0,T)):0,b=x(t.left/i),p=Math.max(b,x(t.right/i)),M=x(t.top/g),P=Math.max(M,x(t.bottom/g));return{left:b,top:M,right:p,bottom:P}}function ct(t){let s=Math.max(0,Number.isFinite(t.newMaxScroll)?t.newMaxScroll:0);if(s===0)return 0;let l=Math.max(0,Number.isFinite(t.oldScrollY)?t.oldScrollY:0);if(l===0)return 0;if(typeof t.anchorDeltaPx=="number"&&Number.isFinite(t.anchorDeltaPx)){let x=l+t.anchorDeltaPx;return Math.min(s,Math.max(0,Math.round(x)))}let i=Math.max(1,Number.isFinite(t.oldMaxScroll)?t.oldMaxScroll:1),g=Math.min(1,Math.max(0,l/i));return Math.min(s,Math.max(0,Math.round(g*s)))}function an(t){let s=Math.max(0,Number.isFinite(t.maxScrollY)?t.maxScrollY:0);if(s===0)return 0;let l=Number.isFinite(t.currentScrollY)?t.currentScrollY:0,i=Number.isFinite(t.elementTopPx)?t.elementTopPx:0,g=Number.isFinite(t.desiredTopPx)?t.desiredTopPx:0;return Math.min(s,Math.max(0,Math.round(l+(i-g))))}function ut(t,s,l=12){if(!Array.isArray(t)||t.length===0)return 0;let i=Number.isFinite(s)?s:0,g=Number.isFinite(l)?l:12,x=0;for(let b=0;b<t.length&&t[b]<=i+g;b++)x=b;return te(x,t.length)}function ln(t){return[t.mode,Math.round(t.viewportWidthPx*100),Math.round(t.viewportHeightPx*100),t.marginLeftPx,t.marginRightPx,t.marginTopPx,t.marginBottomPx,t.fontFamilyCss,Math.round(t.effectiveFontPx*100),t.fontWeight,t.fontItalic?1:0,Math.round(t.lineHeight*1e3),Math.round(t.paragraphSpacingEm*1e3),Math.round(t.letterSpacingEm*1e3),t.textAlign,t.hyphenation?1:0,t.indentFirstLine?1:0,t.trimBlankLines?1:0,t.twoColumnOnWide?1:0,t.usePublisherStyles?1:0,t.preservePublisherTypography?1:0,t.contentEpoch].join("|")}function No(t,s,l){if(s<4||l<4||t.length<s*l*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let i=0,g=0,x=0,b=0,p=0,M=Math.max(1,Math.floor(s/64)),P=Math.max(1,Math.floor(l/64)),T=Math.max(2,Math.floor(s*.04)),w=Math.max(2,Math.floor(l*.04));for(let z=0;z<l;z+=P)for(let X=0;X<s;X+=M){let U=(z*s+X)*4,Y=t[U],Q=t[U+1],ne=t[U+2];if(t[U+3]<20)continue;let K=Math.max(Y,Q,ne),V=Math.min(Y,Q,ne),v=K===0?0:(K-V)/K,_=.2126*Y+.7152*Q+.0722*ne;p++,v>.22&&_>45&&_<225&&b++,(X<T||X>=s-T||z<w||z>=l-w)&&(i++,_>=218&&(v<=.16||K-V<=16)?g++:_<=36&&(v<=.25||K-V<=18)&&x++)}if(i===0||p===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let C=g/i,S=x/i,A=b/p,B=C>=.78&&A<.35,$=S>=.78&&A<.35;return{isTextLikeLightBg:B,isTextLikeDarkBg:$,borderWhiteRatio:C,borderDarkRatio:S}}function Bo(t,s){let l=new Uint8ClampedArray(t.length);for(let i=0;i<t.length;i+=4){let g=t[i],x=t[i+1],b=t[i+2],p=t[i+3];if(p===0){l[i]=0,l[i+1]=0,l[i+2]=0,l[i+3]=0;continue}let M=Math.max(g,x,b),P=Math.min(g,x,b),T=M-P,w=.2126*g+.7152*x+.0722*b;if(s.sourceBgMode==="light"){let C=Math.max(255-g,255-x,255-b),S=p;if(s.transparentBg){if(C<=22&&T<=22)S=0;else if(C<85&&T<40){let A=(C-22)/63;S=Math.round(p*Math.min(1,Math.max(0,A)))}}if(s.targetDarkBg&&S>0)if(T<32){let A=Math.min(1,Math.max(0,(235-w)/215)),B=Math.round(135+A*106);g=B,x=B+2,b=Math.min(255,B+6)}else w<90&&(g=Math.min(255,Math.round(g*1.28+18)),x=Math.min(255,Math.round(x*1.28)),b=Math.min(255,Math.round(b*1.28)));l[i]=g,l[i+1]=x,l[i+2]=b,l[i+3]=S}else{let C=Math.max(g,x,b),S=p;if(s.transparentBg){if(C<=24&&T<=22)S=0;else if(C<80&&T<38){let A=(C-24)/56;S=Math.round(p*Math.min(1,Math.max(0,A)))}}if(!s.targetDarkBg&&S>0&&T<32){let A=Math.min(1,Math.max(0,(w-20)/215)),B=Math.round(110-A*88);g=B,x=B,b=B}l[i]=g,l[i+1]=x,l[i+2]=b,l[i+3]=S}}return l}var Io=24,sn=12*1024*1024,Z=new Map,de=0;function Oo(t,s){let l=Z.get(t);if(l!==void 0&&(de=Math.max(0,de-l.length),Z.delete(t)),!(s.length>sn)){for(;Z.size>=Io||de+s.length>sn&&Z.size>0;){let i=Z.keys().next().value;if(i===void 0)break;let g=Z.get(i)||"";Z.delete(i),de=Math.max(0,de-g.length)}Z.set(t,s),de+=s.length}}function Fo(t){let s=2166136261;for(let l=0;l<t.length;l++)s^=t.charCodeAt(l),s=Math.imul(s,16777619);return(s>>>0).toString(36)}function _o(t,s){return`${s.isDarkTheme?"D":"L"}_${s.transparentImageBackground?"T":"0"}_${s.invertImageInDarkMode?"I":"0"}_${Fo(t)}_${t.length}`}function cn(t){return t?/^data:image\/svg\+xml/i.test(t)||/\.svg(?:[?#].*)?$/i.test(t):!0}async function Ho(t,s){if(!t||!s.transparentImageBackground&&!(s.isDarkTheme&&s.invertImageInDarkMode))return{src:t,mode:"original"};if(cn(t))return{src:t,mode:"original"};let l=_o(t,s),i=Z.get(l);if(i!==void 0)return Z.delete(l),Z.set(l,i),{src:i,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:t,mode:"original"};try{let g=await new Promise((w,C)=>{let S=new Image;/^https?:/i.test(t)&&(S.crossOrigin="anonymous"),S.onload=()=>w(S),S.onerror=()=>C(new Error("Image load error")),S.src=t}),x=g.naturalWidth,b=g.naturalHeight;if(x<8||b<8||x>2400||b>2400||x*b>4e6)return{src:t,mode:"original"};let p=document.createElement("canvas");p.width=x,p.height=b;let M=p.getContext("2d",{willReadFrequently:!0});if(!M)return{src:t,mode:"original"};M.drawImage(g,0,0);let P=M.getImageData(0,0,x,b),T=No(P.data,x,b);if(s.transparentImageBackground&&(T.isTextLikeLightBg||T.isTextLikeDarkBg)){let w=Bo(P.data,{targetDarkBg:s.isDarkTheme,transparentBg:!0,sourceBgMode:T.isTextLikeLightBg?"light":"dark"});P.data.set(w),M.putImageData(P,0,0);let C=p.toDataURL("image/png");return Oo(l,C),{src:C,mode:"transparent-text"}}return s.isDarkTheme&&s.invertImageInDarkMode?{src:t,mode:"css-invert"}:{src:t,mode:"original"}}catch{return{src:t,mode:"original"}}}var Ae=0;function un(t,s,l){Ae+=1;let i=Ae,g=Array.from(t.querySelectorAll("img"));if(g.length===0)return;let x=s.transparentImageBackground||s.isDarkTheme&&s.invertImageInDarkMode,b=0;for(let p of g){if(p.getAttribute("data-bf-cover")==="true"||p.closest(".bf-cover-page")){p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed");continue}let M=p.getAttribute("data-bf-orig-src")||p.getAttribute("src")||"";if(!M)continue;if(p.hasAttribute("data-bf-orig-src")||p.setAttribute("data-bf-orig-src",M),!x||cn(M)){p.getAttribute("src")!==M&&p.setAttribute("src",M),p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed");continue}let P=p.dataset.bfResolvedUrl||p.currentSrc||p.src||M;P&&!P.startsWith("data:image/png")&&(p.dataset.bfResolvedUrl=P);let T=p.dataset.bfResolvedUrl||M;b+=1,Ho(T,s).then(w=>{i!==Ae||!t.contains(p)||(w.mode==="transparent-text"?(p.removeAttribute("data-bf-invert"),p.setAttribute("data-bf-processed","transparent"),p.setAttribute("src",w.src)):w.mode==="css-invert"?(p.removeAttribute("data-bf-processed"),p.getAttribute("src")!==M&&p.setAttribute("src",M),p.setAttribute("data-bf-invert","true")):(p.removeAttribute("data-bf-invert"),p.removeAttribute("data-bf-processed"),p.getAttribute("src")!==M&&p.setAttribute("src",M)))}).finally(()=>{b-=1,b===0&&i===Ae&&l&&l()})}}function $o(t){return t.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var Do=/[\p{L}\p{N}_]/u;function Ne(t){return!!t&&Do.test(t)}function dn(t){return!Array.isArray(t)||t.length===0?[]:t.map((l,i)=>({rule:l,index:i})).filter(({rule:l})=>!!(l&&l.enabled!==!1&&l.originalTerm&&l.originalTerm.length>0)).sort((l,i)=>{let g=i.rule.originalTerm.length-l.rule.originalTerm.length;return g!==0?g:l.index-i.index}).map(({rule:l})=>({rule:l,wholeWord:l.wholeWord!==!1,startsWord:Ne(l.originalTerm[0]),endsWord:Ne(l.originalTerm[l.originalTerm.length-1]),regex:new RegExp($o(l.originalTerm),l.caseSensitive?"g":"gi")}))}function mn(t,s){if(!t||s.length===0)return[{text:t,ruleId:null,originalText:null}];let l=new Array(s.length);for(let x=0;x<s.length;x++)l[x]={start:-1,end:-1,matchedText:""};let i=[],g=0;for(;g<t.length;){let x=-1,b=-1,p=null,M="";for(let P=0;P<s.length;P++){let T=l[P];if(T.start===-2)continue;let w=s[P];if(T.start<g){w.regex.lastIndex=g;let C=w.regex.exec(t),S=!1;for(;C;){let A=C.index,B=A+C[0].length;if(w.wholeWord){let $=!w.startsWord||A===0||!Ne(t[A-1]),z=!w.endsWord||B>=t.length||!Ne(t[B]);if(!$||!z){w.regex.lastIndex=A+1,C=w.regex.exec(t);continue}}T.start=A,T.end=B,T.matchedText=C[0],S=!0;break}if(!S){T.start=-2;continue}}(x===-1||T.start<x||T.start===x&&T.end-T.start>b-x)&&(x=T.start,b=T.end,p=w.rule,M=T.matchedText)}if(p===null||x===-1){if(g===0)return[{text:t,ruleId:null,originalText:null}];i.push({text:t.slice(g),ruleId:null,originalText:null});break}x>g&&i.push({text:t.slice(g,x),ruleId:null,originalText:null}),i.push({text:p.replacementTerm??"",ruleId:p.id,originalText:M}),g=Math.max(b,x+1)}return i.length>0?i:[{text:t,ruleId:null,originalText:null}]}function mt(t,s,l=1,i=1){let g=Math.max(10,Math.min(36,Number.isFinite(t)?t:18)),x=Math.max(.7,Math.min(2,Number.isFinite(s)?s:1)),b=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),p=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),M=Math.abs(b-p)>.03?b/p:1;return Math.round(g*x*M*10)/10}function fn(t,s){return t?`#bf-reader-content { text-shadow: ${s?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function hn(t){return t?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var Wo=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function gn(t){if(!t)return null;let s=t.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let l of Wo)if(l.pattern.test(s))return l.weights;return null}function pn(t,s){let l=Math.max(300,Math.min(800,Number.isFinite(t)?t:400));if(!s||s.length===0)return l;let i=s[0],g=Math.abs(l-i);for(let x=1;x<s.length;x++){let b=s[x],p=Math.abs(l-b);(p<g||p===g&&b<i)&&(i=b,g=p)}return i}function bn(t){if(!t)return!1;let s=/text-shadow\s*:\s*([^;!}]+)/gi,l=s.exec(t);for(;l;){let i=l[1].trim().toLowerCase();if(i&&i!=="none"&&i!=="initial"&&i!=="inherit"&&i!=="unset")return!0;l=s.exec(t)}return!1}function dt(t){switch((t||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var zo=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function xn(t,s,l){if(l)return!1;let i=dt(t),g=dt(s);return i==="epub-default"?!0:g==="epub-default"?i==="left":i===g}function yn(t){return t?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function En(t){let s=t?"auto":"none",l=zo;return`
      html body #bf-reader-content p${l},
      html body #bf-reader-content li${l},
      html body #bf-reader-content dd${l},
      html body #bf-reader-content blockquote${l},
      html body #bf-reader-content [data-bf-align-body="1"]${l} {
        hyphens: ${s} !important;
        -webkit-hyphens: ${s} !important;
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
      }`}function be(t){if(t.length===0)return 0;let s=[...t].sort((g,x)=>g.value-x.value),l=s.reduce((g,x)=>g+Math.max(1,x.weight),0),i=0;for(let g of s)if(i+=Math.max(1,g.weight),i>=l/2)return g.value;return s[s.length-1].value}function Mn(t,s=1,l=!1){let i=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),g=t.reduce((v,_)=>v+Math.max(0,_.chars),0);if(t.length===0||g<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:l,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let x=t.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/i,weight:Math.max(1,v.chars)})),b=x.length>0?be(x):18,p=Math.max(10,Math.min(36,Math.round(b))),M=t.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),P=M.length>0?be(M):400,T=Math.max(300,Math.min(800,Math.round(P/100)*100)),w=0,C=0,S=0,A={},B=[],$=[],z=[];for(let v of t){let _=Math.max(1,v.chars);v.isItalic&&(w+=_),v.isUnderline&&(C+=_),v.hyphenAuto&&(S+=_);let q=dt(v.textAlign);A[q]=(A[q]??0)+_;let ee=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?B.push({value:v.lineHeightPx/ee,weight:_}):B.push({value:1.5,weight:_}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&$.push({value:v.marginBottomPx/ee,weight:_}),Number.isFinite(v.letterSpacingPx)&&z.push({value:v.letterSpacingPx/ee,weight:_})}let X=B.length>0?be(B):1.7,U=Math.max(1.1,Math.min(2.6,Math.round(X*20)/20)),Y=$.length>0?be($):1.15,Q=Math.max(0,Math.min(2.2,Math.round(Y*20)/20)),ne=z.length>0?be(z):0,xe=Math.max(-.04,Math.min(.24,Math.round(ne*100)/100)),K="epub-default",V=0;for(let[v,_]of Object.entries(A))_>V&&(K=v,V=_);return{hasProse:!0,fontSizePx:p,fontWeight:T,fontItalic:w>g*.6,fontUnderline:C>g*.6,textShadow:l,lineHeight:U,paragraphSpacingEm:Q,letterSpacingEm:xe,textAlign:K,hyphenation:S>g*.5}}var ft=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${ft}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,Vo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,qo=new Set(["p","li","dd","dt","td","blockquote","div"]);function wn(t,s,l=1,i=1){let g=Math.max(10,Math.min(36,Number.isFinite(s)?s:18)),x=mt(g,1,l,i),b=Number.isFinite(t)?t:x;return Math.round((b-x)*10)/10}function Oe(t,s,l=1,i=1,g=8,x=96){let b=Math.max(4,Math.min(120,Number.isFinite(t)?t:18)),p=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),M=Math.max(.5,Math.min(2,Number.isFinite(i)?i:1)),P=Math.abs(p-M)>.03?p/M:1,T=Number.isFinite(s)?s:0,w=Math.max(g,Math.min(x,b*P+T));return Math.round(w*10)/10}function Cn(t,s){let l=(t.tagName||"").toLowerCase();if(!qo.has(l)||l==="div"&&!t.isLeafBlock||t.hasExplicitInlineFontSize||t.semanticHints&&Vo.test(t.semanticHints))return!1;let i=Math.max(10,Math.min(36,Number.isFinite(s)?s:18));return!(t.origCssPx>=i+1.25||t.origCssPx<=i-1.25&&t.textLength<240)}function Tn(t){return t?`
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
      }`:""}function Pn(t,s,l){return`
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
        ${s}
        ${l?"text-decoration: underline !important;":""}
      }`}function Sn(t,s){return t==="VERTICAL_SCROLL"?s?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":s?"bfChapterEnterNext":"bfChapterEnterPrev"}function Be(t){return(t||"").replace(/\s+/g," ").trim()}function vn(t){return(t||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function Ln(t,s,l,i,g){let x=Be(l);if(!x||!Array.isArray(t)||t.length===0)return null;let b=null,p=null;for(let M of t)if(!(!M||M.enabled===!1)&&!(i&&i.has(M.id))&&Be(M.originalText)===x){if(M.elementPath&&M.elementPath!=="root"&&s&&M.elementPath===s)return M;!b&&typeof g=="number"&&typeof M.occurrenceIndex=="number"&&M.occurrenceIndex===g?b=M:!p&&typeof M.occurrenceIndex!="number"&&(p=M)}return b||p}var Go=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,kn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,Rn=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Uo=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function An(t,s,l,i,g){if((t||"").toLowerCase().includes("backlink"))return!0;let b=(s||"").trim();return b.length>0&&kn.test(b)||l&&Rn.test(l)?!0:!!(i&&g)}function Nn(t,s,l){let i=(t||"").toLowerCase();if(i.includes("backlink"))return!1;let g=(s||"").trim();return g.length>0&&kn.test(g)||l&&Rn.test(l)?!1:i.includes("noteref")||i.includes("footnote")||g.length>0&&g.length<=6&&Go.test(g)?!0:Uo.test(l||"")}function Bn(t,s=""){let l=(t||"").trim();if(!l)return null;let i=l.indexOf("#");if(i<0)return null;let g=l.slice(i+1).trim();if(!g)return null;let x=l.slice(0,i).trim();if(!x)return g;if(/^[a-z][a-z0-9+.-]*:/i.test(x))return null;let b=P=>{try{return decodeURIComponent(P)}catch{return P}},p=b(x).replace(/\\/g,"/").replace(/^\.\//,""),M=b(s).replace(/\\/g,"/");if(!M)return null;if(M.toLowerCase().endsWith("/"+p.toLowerCase())||M.toLowerCase()===p.toLowerCase())return g;if(!p.includes("/")){let P=M.split("/").pop()||"";if(P&&P.toLowerCase()===p.toLowerCase())return g}return null}var Yo=new Set(["small","sup","sub","font"]);function In(t,s,l,i){let g=(t||"").toLowerCase();return!Yo.has(g)||i?!1:g==="sup"||g==="sub"?l>=60||s>=2&&l>=25:s>=3&&l>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let s=1,l=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",i="VERTICAL_SCROLL",g=0,x=0,b=0,p=1,M=[0],P=null,T=null,w=null,C=null,S=null,A=null,B=null,$=null,z=null,X="",U=0,Y="",Q="",ne=[],xe=24,K=24,V=24,v=24,_=null,q=!1,ee=!1,ht="",gt=null,me=null,pt="",bt="[]",xt="[]",yt="[]",Et="false:false",Fe="false:false:false",Mt=!1,_e=!0,ae=18,wt=null,Ct=null,ye=new WeakMap,He=[],Ee=new WeakMap,Me=[];function W(){let e=window.visualViewport,a=!!(e&&Math.abs((e.scale||1)-1)<.01&&e.width>1&&e.height>1),n=(a?e.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(a?e.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,n),vh:Math.max(1,r)}}function J(e,a){try{let n=JSON.stringify({schema:s,sessionId:l,type:e,payload:a});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(n)}catch{}}function $e(){if(Me.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(a=>{let n=a;n.tagName.toLowerCase()==="style"&&Me.push({el:n,text:n.textContent||""})})}function Tt(){try{let e=document.body||document.documentElement;if(!e)return 1;let a=document.createElement("span");a.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),a.textContent="M",e.appendChild(a);let n=Number.parseFloat(window.getComputedStyle(a).fontSize||"100");e.removeChild(a);let r=Number.isFinite(n)&&n>0?n/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let On="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",Fn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),_n=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function Hn(e,a){let n=[],r=e,o=0;for(;r&&r!==a&&o<3;){typeof r.className=="string"&&r.className&&n.push(r.className),r.id&&n.push(r.id);let c=r.getAttribute("role");c&&n.push(c);let u=r.getAttribute("epub:type");u&&n.push(u),r=r.parentElement,o+=1}return n.join(" ")}function $n(){for(let e of He)e.el.isConnected&&(e.origInlineFontSize?e.el.style.setProperty("font-size",e.origInlineFontSize,e.origInlinePriority||""):e.el.style.removeProperty("font-size"),e.el.removeAttribute("data-bf-fs-shifted"))}function Dn(e,a,n,r){let o=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),c=[],u=new WeakMap,d=e.querySelectorAll(On),h=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let f=0;f<d.length;f++){let m=d[f];if(m.hasAttribute("data-bf-glossary")||m.hasAttribute("data-bf-ann")||m.hasAttribute("data-bf-bionic")||m.hasAttribute("data-bf-firstword")||m.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let y=m.tagName.toLowerCase(),L=window.getComputedStyle(m),E=Number.parseFloat(L.fontSize||"");if(!Number.isFinite(E)||E<1)continue;let k=Math.round(E/o*100)/100,R=m.style.getPropertyValue("font-size"),O=m.style.getPropertyPriority("font-size"),N=!!R;if(Fn.has(y)){let I=!m.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!m.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(y==="p"||y==="li"||y==="dd"||y==="blockquote"||y==="div"&&I)&&xn(L.textAlign,h,!1)?m.setAttribute("data-bf-align-body","1"):m.removeAttribute("data-bf-align-body");let F=(m.textContent||"").replace(/\s+/g," ").trim().length,H=Hn(m,e),D=Cn({tagName:y,origCssPx:k,textLength:F,hasExplicitInlineFontSize:N,semanticHints:H,isLeafBlock:I},n),j=!D&&k<n?8:9;u.set(m,k),c.push({el:m,tagName:y,origCssPx:k,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:D,minPx:j})}else{let I=n,F=m.parentElement;for(;F&&F!==e;){let ve=u.get(F);if(ve!==void 0){I=ve;break}F=F.parentElement}let H=`${typeof m.className=="string"?m.className:""} ${m.id||""} ${m.getAttribute("role")||""} ${m.getAttribute("epub:type")||""}`,D=_n.test(H),j=y==="small"||y==="sub"||y==="sup";if(!j&&!N&&!D&&Math.abs(k-I)<.75)continue;let le=k<n||j?8:9;u.set(m,k),c.push({el:m,tagName:y,origCssPx:k,origInlineFontSize:R,origInlinePriority:O,isUnifiedProse:!1,minPx:le})}}He=c,wt=r}function Wn(e,a,n,r){let o=wn(e,ae,a,n),c=r&&Math.abs(o)<.05;for(let u of He){if(!u.el.isConnected)continue;if(c){if(u.isUnifiedProse&&Math.abs(u.origCssPx-ae)>=.4){let f=Oe(ae,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${f}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else if(!u.isUnifiedProse&&_e&&(u.tagName==="p"||u.tagName==="li"||u.tagName==="dd"||u.tagName==="dt"||u.tagName==="td"||u.tagName==="blockquote"||u.tagName==="div")&&Math.abs(u.origCssPx-ae)>=.5){let f=Oe(u.origCssPx,0,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${f}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}else u.el.hasAttribute("data-bf-fs-shifted")&&(u.origInlineFontSize?u.el.style.setProperty("font-size",u.origInlineFontSize,u.origInlinePriority||""):u.el.style.removeProperty("font-size"),u.el.removeAttribute("data-bf-fs-shifted"));continue}let d=u.isUnifiedProse?ae:u.origCssPx,h=Oe(d,o,a,n,u.minPx,96);u.el.style.setProperty("font-size",`${h}px`,"important"),u.el.setAttribute("data-bf-fs-shifted","1")}}function Pt(e=!0,a=!0){let n=G();$e();let r=Tt(),o=Me.some(f=>bn(f.text));if(!o){let f=n.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),m=Math.min(40,f.length);for(let y=0;y<m;y++){let L=window.getComputedStyle(f[y]).textShadow;if(L&&L!=="none"){o=!0;break}}}let c=[],u=n.querySelectorAll("p, li, blockquote, dd");for(let f=0;f<u.length&&c.length<24;f++){let m=u[f];(m.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(m)}if(c.length<24){let f=n.querySelectorAll(`div${ft}`);for(let m=0;m<f.length&&c.length<24;m++){let y=f[m];if(y.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(y.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(y)}}let d=c.map(f=>{let m=window.getComputedStyle(f),y=(f.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(m.fontSize||"18")||18,E=Number.parseInt(m.fontWeight||"400",10)||400,k=m.fontStyle==="italic"||m.fontStyle==="oblique",O=(m.textDecorationLine||m.textDecoration||"").toLowerCase().includes("underline"),N=Number.parseFloat(m.lineHeight||""),I=Number.isFinite(N)&&N>0?N:null,F=Number.parseFloat(m.marginBottom||"0")||0,H=Number.parseFloat(m.letterSpacing||"0"),D=Number.isFinite(H)?H:0,j=(m.hyphens||m.webkitHyphens||"").toLowerCase();return{chars:y,fontSizePx:L,fontWeight:E,isItalic:k,isUnderline:O,lineHeightPx:I,marginBottomPx:F,letterSpacingPx:D,textAlign:m.textAlign||"start",hyphenAuto:j==="auto"}}),h=Mn(d,r,o);_e=h.hasProse,ae=h.fontSizePx,Dn(n,r,ae,a),e&&J("epubCss",{hasProse:h.hasProse,fontSizePx:h.fontSizePx,fontWeight:h.fontWeight,fontItalic:h.fontItalic,fontUnderline:h.fontUnderline,textShadow:h.textShadow,lineHeight:h.lineHeight,paragraphSpacingEm:h.paragraphSpacingEm,letterSpacingEm:h.letterSpacingEm,textAlign:h.textAlign,hyphenation:h.hyphenation,zoomScale:r})}function G(){if(C&&document.body.contains(C))return w=document.getElementById("bf-page-frame"),C;let e=document.getElementById("bf-reader-content");if(e)return C=e,e.classList.add("bookflow-reader-prose"),w=document.getElementById("bf-page-frame"),e;let a=document.createElement("div");a.id="bf-page-frame";let n=document.createElement("div");for(n.id="bf-reader-content",n.className="bookflow-reader-prose";document.body.firstChild;)n.appendChild(document.body.firstChild);return a.appendChild(n),document.body.appendChild(a),w=a,C=n,zn(n),$e(),n}function zn(e){let a=e.querySelectorAll("p, li, dd, dt, blockquote"),n=[];for(let o=0;o<a.length;o++){let c=a[o];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let u=(c.textContent||"").replace(/\s+/g," ").trim().length;if(u<12||c.children.length!==1)continue;let d=c.children[0],h=d.tagName.toLowerCase();if(h!=="small"&&h!=="sup"&&h!=="sub"&&h!=="font")continue;let f=(d.textContent||"").replace(/\s+/g," ").trim().length;f<Math.floor(u*.92)||n.push({el:d,tag:h,len:f})}let r=0;for(;r<n.length;){let o=n[r].tag,c=r+1,u=n[r].len;for(;c<n.length&&n[c].tag===o;)n[c].len>u&&(u=n[c].len),c++;if(In(o,c-r,u,!1))for(let d=r;d<c;d++){let h=n[d].el,f=h.parentNode;if(f){for(;h.firstChild;)f.insertBefore(h.firstChild,h);f.removeChild(h)}}r=c}}function Vn(){if(S&&S.parentNode===document.body)return S;let e=document.getElementById("bf-end-spacer");if(e)return S=e,e;let a=document.createElement("div");return a.id="bf-end-spacer",a.setAttribute("aria-hidden","true"),a.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(a),S=a,a}function qn(){if(P&&P.parentNode)return P;let e=document.createElement("style");return e.id="bf-runtime-style",(document.head||document.documentElement).appendChild(e),P=e,e}function Gn(){if(T&&T.parentNode)return T;let e=document.createElement("style");return e.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(e),T=e,e}function oe(e,a){let n=e.querySelectorAll(`span[${a}]`);n.length!==0&&(n.forEach(r=>{let o=r.parentNode;if(o){if(a==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){o.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)o.insertBefore(r.firstChild,r);o.removeChild(r)}}),e.normalize())}function St(e,a){let n=[],r=document.createTreeWalker(e,NodeFilter.SHOW_TEXT),o=r.nextNode();for(;o;){let c=o.parentElement;c&&o.nodeValue&&o.nodeValue.trim().length>0&&!c.closest(a)&&n.push(o),o=r.nextNode()}return n}function Un(e,a){if(oe(e,"data-bf-glossary"),!a||a==="[]")return;let n=[];try{let c=JSON.parse(a);Array.isArray(c)&&(n=c)}catch{return}let r=dn(n);if(r.length===0)return;let o=St(e,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of o){let u=c.nodeValue||"",d=mn(u,r);if(d.length===1&&d[0].ruleId===null)continue;let h=c.parentNode;if(!h)continue;let f=document.createDocumentFragment();for(let m of d)if(m.ruleId===null)m.text&&f.appendChild(document.createTextNode(m.text));else{let y=document.createElement("span");y.setAttribute("data-bf-glossary",m.ruleId),y.setAttribute("data-bf-orig",m.originalText??""),y.className="bf-glossary-term",y.textContent=m.text,f.appendChild(y)}h.replaceChild(f,c)}}let Yn="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",De="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function we(e,a){let n=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let o=r,c=o.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(a&&o.hasAttribute("data-bf-glossary"))return o.getAttribute("data-bf-orig")??(o.textContent||"");let u="";for(let d=0;d<o.childNodes.length;d++)u+=n(o.childNodes[d]);return u};return n(e).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Kn(e){let a=[],n=e.querySelectorAll(Yn);for(let r=0;r<n.length;r++){let o=n[r];o===e||o.closest("script, style, svg")||o.querySelector(De)||a.push(o)}return a}function Xn(e,a){let n=a;for(;n&&n!==e&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE){let r=n,o=r.tagName.toLowerCase();if((o==="p"||o==="blockquote"||o==="li"||o==="dd"||o==="dt"||/^h[1-6]$/.test(o))&&!r.querySelector(De)||o==="div"&&!r.querySelector(De))return r}n=n.parentNode}return null}function Jn(e){e.querySelectorAll("[data-bf-para-edit]").forEach(n=>{let r=n,o=ye.get(r);o&&(r.innerHTML=o.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function jn(e,a){if(Jn(e),!a||a==="[]")return;let n=[];try{let d=JSON.parse(a);Array.isArray(d)&&(n=d)}catch{return}let r=n.filter(d=>!!(d&&d.enabled!==!1&&d.originalText));if(r.length===0)return;let o=Kn(e),c=new Set,u=new Map;for(let d of o){let h=ye.get(d);if(!h){if(h={origHtml:d.innerHTML,origText:we(d,!0),elementPath:Ce(d)},!h.origText)continue;ye.set(d,h)}let f=Be(h.origText),m=u.get(f)??0;u.set(f,m+1);let y=Ln(r,h.elementPath,h.origText,c,m);if(!y)continue;c.add(y.id);let L=vn(y.editedText),E=document.createDocumentFragment();L.split(`
`).forEach((R,O)=>{O>0&&E.appendChild(document.createElement("br")),R.length>0&&E.appendChild(document.createTextNode(R))}),d.textContent="",d.appendChild(E),d.setAttribute("data-bf-para-edit",y.id),d.classList.add("bf-para-edited")}}function Zn(e,a){let n=e.replace("#","");if(n.length!==6)return`rgba(250, 204, 21, ${a})`;let r=parseInt(n.slice(0,2),16),o=parseInt(n.slice(2,4),16),c=parseInt(n.slice(4,6),16);return`rgba(${r}, ${o}, ${c}, ${a})`}function Qn(e,a){if(oe(e,"data-bf-ann"),!a||a==="[]")return;let n=[];try{let o=JSON.parse(a);Array.isArray(o)&&(n=o)}catch{return}if(n.length===0)return;let r=St(e,"script, style, [data-bf-ann]");if(r.length!==0)for(let o of n){let c=(o.quoteExact||"").trim();if(c)for(let u=0;u<r.length;u++){let d=r[u],h=d.nodeValue||"",f=h.indexOf(c);if(f===-1)continue;let m=d.parentNode;if(!m)break;let y=document.createDocumentFragment(),L=f>0?document.createTextNode(h.slice(0,f)):null;L&&y.appendChild(L);let E=document.createElement("span");E.setAttribute("data-bf-ann",o.id),E.className=`bf-ann bf-ann-${o.style||"fill"}`,o.style==="underline"?(E.style.borderBottom=`2px solid ${o.colorHex||"#F59E0B"}`,E.style.paddingBottom="1px"):o.style==="strike"?(E.style.textDecoration="line-through",E.style.textDecorationColor=o.colorHex||"#F59E0B",E.style.textDecorationThickness="2px"):o.style==="wavy"?(E.style.textDecoration="underline wavy",E.style.textDecorationColor=o.colorHex||"#F59E0B"):(E.style.backgroundColor=Zn(o.colorHex||"#FACC15",.34),E.style.borderRadius="3px",E.style.padding="0 1px"),o.note&&o.note.trim().length>0&&E.setAttribute("data-bf-has-note","1"),E.textContent=h.slice(f,f+c.length),y.appendChild(E);let k=f+c.length<h.length?document.createTextNode(h.slice(f+c.length)):null;k&&y.appendChild(k),m.replaceChild(y,d);let R=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&R.push(L),k&&k.nodeValue&&k.nodeValue.trim().length>0&&R.push(k),r.splice(u,1,...R);break}}}function eo(e,a,n){if(oe(e,"data-bf-bionic"),oe(e,"data-bf-firstword"),!a&&!n)return;e.querySelectorAll("p, li, blockquote, dd, td").forEach(o=>{let c=document.createTreeWalker(o,NodeFilter.SHOW_TEXT),u=[],d=c.nextNode();for(;d;){let f=d.parentElement;f&&d.nodeValue&&d.nodeValue.trim()&&!f.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(d),d=c.nextNode()}let h=!1;for(let f of u){let m=f.nodeValue||"",y=f.parentNode;if(!y)continue;let L=m.split(/(\s+)/),E=document.createDocumentFragment(),k=!1;for(let R of L){if(!R||/^\s+$/.test(R)){E.appendChild(document.createTextNode(R));continue}let O=R.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!h&&n&&/[A-Za-z0-9\u00C0-\u024F]/.test(R)){h=!0,k=!0;let N=document.createElement("span");N.setAttribute("data-bf-firstword","1"),N.style.fontWeight="700",N.style.color="var(--bf-link)",N.textContent=R,E.appendChild(N);continue}if(a&&O){k=!0;let N=O[1],I=O[2],F=O[3],H=I.length<=3?1:Math.ceil(I.length*.48);N&&E.appendChild(document.createTextNode(N));let D=document.createElement("span");D.setAttribute("data-bf-bionic","1"),D.style.fontWeight="700",D.textContent=I.slice(0,H),E.appendChild(D),E.appendChild(document.createTextNode(I.slice(H)+F));continue}E.appendChild(document.createTextNode(R))}k&&y.replaceChild(E,f)}})}function to(e){$e();for(let n of Me)n.el.textContent=e?n.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(n=>{n.disabled=!e})}function no(e,a,n){e.querySelectorAll("[style]").forEach(o=>{let c=o;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(n)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(a){let d=(c.style.color||"").trim().toLowerCase();(d==="black"||d==="#000"||d==="#000000"||d.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let u=(c.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function oo(e,a){e.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let o=r;if(!(o.hasAttribute("data-bf-ann")||o.hasAttribute("data-bf-bionic")||o.hasAttribute("data-bf-firstword"))&&!o.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(a){let c=Ee.get(o);c&&(c.margin?o.style.setProperty("margin",c.margin):(c.marginTop&&o.style.setProperty("margin-top",c.marginTop),c.marginBottom&&o.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&o.style.setProperty("line-height",c.lineHeight),Ee.delete(o))}else{if(Ee.has(o)||Ee.set(o,{lineHeight:o.style.getPropertyValue("line-height"),marginTop:o.style.getPropertyValue("margin-top"),marginBottom:o.style.getPropertyValue("margin-bottom"),marginLeft:o.style.getPropertyValue("margin-left"),marginRight:o.style.getPropertyValue("margin-right"),margin:o.style.getPropertyValue("margin")}),o.style.removeProperty("line-height"),o.style.getPropertyValue("margin")){let c=o.style.getPropertyValue("margin-left"),u=o.style.getPropertyValue("margin-right");o.style.removeProperty("margin"),c&&o.style.setProperty("margin-left",c),u&&o.style.setProperty("margin-right",u)}o.style.removeProperty("margin-top"),o.style.removeProperty("margin-bottom")}})}function vt(e){let a={...e};delete a.targetPage,delete a.scrollToEnd,_=a,x+=1;let n=i;e.mode&&(i=e.mode);let r=document.documentElement,o=G(),c=qn(),u=Gn(),d=e.customFontsCss||"";d!==ht&&(u.textContent=d,ht=d);let h=!!(e.usePublisherStyles??!0);gt!==h&&(to(h),gt=h,me=null),wt!==h&&($n(),c.textContent="",me=null,Pt(!1,h));let{vw:f,vh:m}=W(),y=Math.max(4,Number(e.marginHorizontalPx??24)),L=Math.max(4,Number(e.marginVerticalPx??24)),E=Math.max(4,Number(e.marginLeftPx??y)),k=Math.max(4,Number(e.marginRightPx??y)),R=Math.max(4,Number(e.marginTopPx??L)),O=Math.max(4,Number(e.marginBottomPx??L));xe=Math.round((R+O)/2),K=E,V=R,v=O;let N=Math.max(10,Math.min(36,Number(e.fontSizePx??18))),I=Math.max(.7,Math.min(2,Number(e.fontScale??1))),F=Math.max(.75,Math.min(1.35,Number(e.systemFontScale??1))),H=me??(me=Tt()),D=mt(N,I,F,H),j=e.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",le=!!e.isEpubDefault,ve=Math.max(300,Math.min(800,Number(e.fontWeight??400))),ho=le?null:gn(j),Ge=pn(ve,ho),Le=!!(e.fontItalic??!1),Nt=!!(e.fontUnderline??!1),go=!!(e.textShadow??!1),po=!!(e.fontSmoothing??!0),Bt=Math.max(1,Math.min(3,Number(e.lineHeight??1.7))),It=Math.max(0,Math.min(3,Number(e.paragraphSpacingEm??1.15))),Ot=Math.max(-.05,Math.min(.5,Number(e.letterSpacingEm??0))),Ue=e.textAlign||"epub-default",Ft=Ue!=="epub-default",ce=!!(e.preservePublisherTypography??(le&&h)),bo=e.backgroundColor||"#F7F3EA",xo=e.textColor||"#231F1A",yo=e.linkColor||"#1D4ED8",ue=!!(e.isDarkTheme??!1),Ye=!!(e.overridePublisherColors??!0),_t=!!(e.hyphenation??!1),Ht=!!(e.indentFirstLine??!1),$t=!!(e.trimBlankLines??!1),Dt=!!(e.twoColumnOnWide??!1),Ke=!!(e.invertImageInDarkMode??!1),Xe=!!(e.transparentImageBackground??!1),Eo=!!(e.hasBackgroundTexture??!1),Je=en({viewportWidthPx:f,marginLeftPx:E,marginRightPx:k,twoColumnOnWide:Dt});r.style.setProperty("--bf-bg",bo),r.style.setProperty("--bf-fg",xo),r.style.setProperty("--bf-link",yo),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${D}px`),r.style.setProperty("--bf-font-weight",String(Ge)),r.style.setProperty("--bf-line-height",String(Bt)),r.style.setProperty("--bf-para-gap",`${It}em`),r.style.setProperty("--bf-letter-spacing",`${Ot}em`),r.style.setProperty("--bf-margin-h",`${y}px`),r.style.setProperty("--bf-margin-v",`${L}px`),r.style.setProperty("--bf-text-align",Ft?Ue:"start");let je=i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL",Mo=i==="PROTO_B_CONTROLLED_LAYOUT";o.style.transform="",w&&(w.style.height=""),X="";let wo=Ye?`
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
      }`:"",Wt=je?`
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
        padding: ${R}px ${k}px ${O}px ${E}px !important;
        column-width: ${Je.columnWidthPx}px !important;
        column-gap: ${Je.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        max-width: none !important;
        min-width: 0 !important;
        margin: 0 !important;
      }`:Mo?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(f)}px !important;
        height: ${Math.round(m)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${R}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(m)-R-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${k}px 0 ${E}px !important;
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
        padding: ${R}px ${k}px ${O}px ${E}px !important;
        overflow-x: hidden;
      }`,Co=Math.max(160,Math.floor(m)-R-O-24),Ze=je?`${Je.contentMaxWidthPx}px`:"100%",zt=Eo?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",ge=le?"":"font-family: var(--bf-font-family) !important;",Vt=yn(le),qt=Ft?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Gt=En(_t),To=Le?"font-style: italic !important;":"font-style: normal !important;",Ut=Le?"font-style: italic !important;":"",Yt=Nt?"text-decoration: underline !important;":"text-decoration: none;",Kt=fn(go,ue),pe=hn(po),Po=Ht?"#bf-reader-content p { text-indent: 1.6em !important; }":"",So=$t?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",vo=Math.abs(F-H)>.03?`font-size: ${(F/H*100).toFixed(2)}%;`:"",Lo=Tn(_e),ko=Pn(ge,Ut,Nt),Ro=ce?`
      html {
        ${vo}
      }
      html, body {
        ${zt}
        color: var(--bf-fg);
        ${pe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Wt}
      #bf-reader-content {
        ${pe}
      }
      ${Lo}
      ${Vt}
      ${qt}
      ${Gt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${Kt}
      `:`
      html, body {
        ${zt}
        color: var(--bf-fg);
        ${ge}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${pe}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${Wt}
      #bf-reader-content {
        ${ge}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${pe}
        ${Yt}
      }
      #bf-reader-content p,
      ${Ie},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${ge}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${pe}
        ${To}
        ${Yt}
      }
      ${ko}
      ${Vt}
      ${qt}
      ${Gt}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${ge}
        ${Ut}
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
      ${Kt}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${Ro}
      ${Po}
      ${So}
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
        max-height: ${Co}px !important;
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
      @keyframes bfChapterEnterOpacity {
        from { opacity: 0; }
        to { opacity: 1; }
      }
      ${wo}
    `;let Xt=`${ue}:${Ye}`;Xt!==pt&&(no(o,ue,Ye),pt=Xt),Ct!==ce&&(oo(o,ce),Ct=ce),Wn(D,F,H,ce);let Qe=e.paragraphEditsJson||"[]",et=e.glossaryJson||"[]",tt=e.annotationsJson||"[]",Jt=`${!!e.bionicReading}:${!!e.highlightFirstWord}`,nt=Qe!==xt;nt&&(oe(o,"data-bf-bionic"),oe(o,"data-bf-firstword"),oe(o,"data-bf-ann"),oe(o,"data-bf-glossary"),jn(o,Qe),xt=Qe);let ot=nt||et!==bt,rt=ot||tt!==yt,jt=rt||Jt!==Et;ot&&(Un(o,et),bt=et),rt&&(Qn(o,tt),yt=tt),jt&&(eo(o,!!e.bionicReading,!!e.highlightFirstWord),Et=Jt),(nt||ot||rt||jt)&&(U+=1,Y=""),Q=ln({mode:i,viewportWidthPx:f,viewportHeightPx:m,marginLeftPx:E,marginRightPx:k,marginTopPx:R,marginBottomPx:O,fontFamilyCss:j,effectiveFontPx:D,fontWeight:Ge,fontItalic:Le,lineHeight:Bt,paragraphSpacingEm:It,letterSpacingEm:Ot,textAlign:Ue,hyphenation:_t,indentFirstLine:Ht,trimBlankLines:$t,twoColumnOnWide:Dt,usePublisherStyles:h,preservePublisherTypography:ce,contentEpoch:U});let at=`${ue}:${Xe}:${Ke}`,Zt=Xe||ue&&Ke;if(at!==Fe&&(Zt||Mt)){Fe=at,Mt=Zt;let lt=x;un(o,{transparentImageBackground:Xe,invertImageInDarkMode:Ke,isDarkTheme:ue},()=>{if(lt!==x)return;U+=1,Y="";let ke=Re(q,ee);se(ke?Number.MAX_SAFE_INTEGER:b,!1,ke)})}else Fe=at;!je&&!e.scrollToEnd&&(n!==i||e.targetPage===0)&&window.scrollTo(0,0);let it=document.fonts;if(!le&&it&&typeof it.load=="function"){let lt=j.split(",")[0]?.trim()||"Literata",ke=Le?"italic ":"";it.load(`${ke}${Ge} ${D}px ${lt}`).catch(()=>{})}ro(x),ao(o,x)}function ro(e){let a=document.fonts;!a||!a.ready||a.status==="loaded"||a.ready.then(()=>{if(e!==x)return;U+=1,Y="";let n=Re(q,ee);se(n?Number.MAX_SAFE_INTEGER:b,!n,n),J("fontsSettled",{epoch:e})}).catch(()=>{})}function ao(e,a){e.querySelectorAll("img").forEach(r=>{let o=r;if(o.complete||o.dataset.bfLoadBound==="1")return;o.dataset.bfLoadBound="1";let c=()=>{if(a!==x)return;U+=1,Y="";let u=Re(q,ee);se(u?Number.MAX_SAFE_INTEGER:b,!1,u)};o.addEventListener("load",c,{once:!0}),o.addEventListener("error",c,{once:!0})})}let io=new Set(["img","svg","table","figure","pre"]),Lt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function lo(e){let a=[],n=e.querySelectorAll(Lt),r=e.getBoundingClientRect(),o=z??(z=document.createRange());for(let c=0;c<n.length;c++){let u=n[c],d=u.tagName.toLowerCase();if(io.has(d)){let f=u.getBoundingClientRect();f.height>0&&a.push({top:f.top-r.top,bottom:f.bottom-r.top});continue}if((d==="blockquote"||d==="li")&&u.querySelector(Lt))continue;try{o.selectNodeContents(u);let f=o.getClientRects();if(f.length>0){for(let m=0;m<f.length;m++){let y=f[m];y.height>0&&y.width>0&&a.push({top:y.top-r.top,bottom:y.bottom-r.top})}continue}}catch{}let h=u.getBoundingClientRect();h.height>0&&a.push({top:h.top-r.top,bottom:h.bottom-r.top})}try{o.collapse(!0)}catch{}return a}function kt(e,a,n){let r=G(),o=Math.max(120,Math.floor(n)-V-v),c=a[e]??0,u=e+1<a.length?a[e+1]:c+o,d=Math.max(1,Math.min(o,u-c+2));w&&w.style.setProperty("height",`${d}px`,"important"),r.style.transform=on(c,window.devicePixelRatio||1)}function se(e,a=!1,n=!1,r){let o=performance.now(),{vw:c,vh:u}=W(),d=G(),h=Vn();h.style.display="none";let f=1,m=0,y=[],L=!1;if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let N=Math.max(c,document.documentElement.scrollWidth,d.scrollWidth);f=tn(N,c),y=[];let I=n?Math.max(0,f-1):e??b;if(e===void 0&&!n&&r&&r.isConnected){let F=fe(r),H=Math.max(0,F.left+(window.scrollX||0));I=Math.floor((H+2)/c)}m=te(I,f),h.style.display="block",h.style.left=`${nn(f,c)}px`,window.scrollTo({left:m*c,top:0,behavior:"auto"})}else if(i==="PROTO_B_CONTROLLED_LAYOUT"){let N=Math.max(120,Math.floor(u)-V-v);if(d.style.transform="",Q&&Q===Y&&ne.length>0)y=ne,L=!0;else{let F=Math.max(N,d.scrollHeight),H=lo(d);y=Qt(H,N,F),Y=Q,ne=y}f=Math.max(1,y.length);let I=n?Math.max(0,f-1):e??b;if(e===void 0&&!n&&r&&r.isConnected){let F=d.getBoundingClientRect(),H=fe(r).top-F.top;I=ut(y,H)}m=te(I,f),kt(m,y,u)}else{let N=Math.max(u,document.documentElement.scrollHeight,d.scrollHeight);if(y=[],f=Math.max(1,Math.ceil(N/u)),n){let I=Math.max(0,N-u);window.scrollTo({top:I,left:0,behavior:"auto"}),m=Math.max(0,f-1)}else if(typeof e=="number"&&e>0){let I=te(e,f),F=Math.max(0,N-u),H=I>=f-1?F:I*u;window.scrollTo({top:H,left:0,behavior:"auto"}),m=I}else m=te(Math.round((window.scrollY||0)/u),f)}let E=`${i}:${f}:${Math.round(c*100)}x${Math.round(u*100)}:${y.length}:${y[y.length-1]??0}`;if(a&&E===X&&!n)return;X=E,g+=1,p=f,b=m,M=y;let k=Math.round((performance.now()-o)*100)/100,R=d.querySelector("p")||d,O=window.getComputedStyle(R);J("layout",{mode:i,layoutVersion:g,pageCount:p,currentPage:b,viewportWidth:Math.round(c),viewportHeight:Math.round(u),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:M,measureMs:k,layoutCacheHit:L,computedSample:{fontSizePx:Number.parseFloat(O.fontSize||"18")||18,lineHeightPx:Number.parseFloat(O.lineHeight||"27")||27,fontWeight:Number.parseInt(O.fontWeight||"400",10)||400}}),re()}function Ce(e){let a=[],n=e,r=G();for(;n&&n!==r&&n!==document.body&&n!==document.documentElement;){if(n.nodeType===Node.ELEMENT_NODE&&n.parentNode){let o=n,c=o.parentNode.children,u=0;for(let d=0;d<c.length;d++)if(c[d]===o){u=d;break}a.unshift(`${o.tagName.toLowerCase()}[${u}]`)}n=n.parentNode}return a.join("/")||"root"}let so="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",co="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function We(e,a,n){let r=e.querySelectorAll(so),o=i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(n*.4,V+4)),u=Math.max(4,Math.min(a*.4,K+4));for(let d=0;d<r.length;d++){let h=r[d],f=h.tagName.toLowerCase();if((f==="blockquote"||f==="li")&&h.querySelector(co))continue;let m=h.getBoundingClientRect();if(!(m.width<=0||m.height<=0)){if(o){if(m.right>u&&m.left<a-4&&m.bottom>0&&m.top<n)return h}else if(m.bottom>c&&m.top<n-4)return h}}return null}function uo(){let e=G(),{vw:a,vh:n}=W(),r=Math.min(a-24,Math.max(48,K+16)),o=Math.min(n-24,V+28),c="",u="root",d,h=We(e,a,n);if(h)u=Ce(h),h.id&&(d=h.id),c=(h.textContent||"").trim();else{let E=document.elementFromPoint(r,o);E&&E!==e&&e.contains(E)&&(u=Ce(E),E.id&&(d=E.id),c=(E.textContent||"").trim())}let f=c.replace(/\s+/g," ").trim(),m=f.slice(0,64),y=f.slice(64,96),L=p<=1?0:Math.min(1,Math.max(0,b/(p-1)));if(i==="VERTICAL_SCROLL"){let E=Math.max(0,document.documentElement.scrollHeight-n);L=E<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/E))}return{elementPath:u,elementId:d,textOffset:0,quotePrefix:"",quoteExact:m,quoteSuffix:y,chapterProgress:L}}function re(){A=uo();let{vw:e,vh:a}=W();J("location",{anchor:A,progressInChapter:A.chapterProgress,pageHint:{index:b,pageCount:p,layoutVersion:g,viewportWidth:Math.round(e),viewportHeight:Math.round(a)}})}function Te(e){let{vw:a,vh:n}=W();if(b=te(e,p),i==="PROTO_A_JS_SCROLL"||i==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:b*a,top:0,behavior:"auto"});else if(i==="PROTO_B_CONTROLLED_LAYOUT")kt(b,M,n);else{let r=Math.max(0,document.documentElement.scrollHeight-n),o=b>=p-1?r:b*n;window.scrollTo({top:o,left:0,behavior:"auto"})}re()}function mo(e){if(!e||e==="root")return null;let a=G(),n=e.split("/").filter(Boolean);for(let r of n){let o=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!o)return null;let c=Number.parseInt(o[2],10),u=a.children[c];if(!u)return null;a=u}return a}function ze(e){let a=(e||"").trim();if(!a)return null;let n=document.getElementById(a);if(n)return n;let r=a;try{r=decodeURIComponent(a)}catch{r=a}if(r!==a){let d=document.getElementById(r);if(d)return d}let o=document.getElementsByName(a)[0]||(r!==a?document.getElementsByName(r)[0]:void 0);if(o)return o;let c=r.toLowerCase(),u=document.querySelectorAll("[id], a[name]");for(let d=0;d<u.length;d++){let h=u[d],f=h.getAttribute("id");if(f&&f.toLowerCase()===c)return h;let m=h.getAttribute("name");if(m&&m.toLowerCase()===c)return h}return null}function fe(e){let a=e.getBoundingClientRect();if(a.width>0||a.height>0)return a;let n=e.getClientRects()[0];if(n&&(n.width>0||n.height>0))return n;let r=e.parentElement;for(;r&&r!==document.body;){let o=r.getBoundingClientRect();if(o.width>0||o.height>0)return o;r=r.parentElement}return a}function he(e,a="center",n){let{vw:r,vh:o}=W();if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let c=fe(e),u=Math.max(0,c.left+(window.scrollX||0)),d=te(Math.floor((u+2)/r),p);Te(d)}else if(i==="PROTO_B_CONTROLLED_LAYOUT"){let c=G();c.style.transform="";let u=c.getBoundingClientRect(),d=fe(e).top-u.top;Te(ut(M,d))}else if(a==="start"){let c=Math.max(0,document.documentElement.scrollHeight-o),u=fe(e).top,d=typeof n=="number"&&Number.isFinite(n)?n:Math.max(0,V),h=an({currentScrollY:window.scrollY||0,elementTopPx:u,desiredTopPx:d,maxScrollY:c});window.scrollTo({top:h,left:0,behavior:"auto"}),re()}else e.scrollIntoView({behavior:"auto",block:"center"}),re()}function fo(e){let a=e.align==="start"?"start":"center",n=(e.fragment?ze(e.fragment):null)||(e.elementId?ze(e.elementId):null)||(e.elementPath?mo(e.elementPath):null);if(!n){if(B=null,$=null,typeof e.chapterProgress=="number")if(i==="VERTICAL_SCROLL"){let{vh:o}=W(),c=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:Math.round(e.chapterProgress*c),left:0,behavior:"auto"}),re()}else p>1&&Te(Math.round(e.chapterProgress*(p-1)));return}let r=a==="start"&&B&&B===n&&typeof $=="number"&&Number.isFinite($)?$:void 0;B=null,$=null,he(n,a,r)}function Ve(e){try{let a=typeof e.data=="string"?JSON.parse(e.data):e.data;if(!a||typeof a!="object"||rn(l,a.sessionId))return;switch(a.type){case"applyStyle":{q=!!a.payload?.scrollToEnd,ee=!1;let n=a.payload?.targetPage==null&&!q,{vw:r,vh:o}=W(),c=G(),u=i==="VERTICAL_SCROLL",d=u&&window.scrollY||0,h=u?Math.max(0,document.documentElement.scrollHeight-o):0,f=n?We(c,r,o):null,m=f&&u&&d>0?f.getBoundingClientRect().top:void 0;vt(a.payload||{});let y=i==="VERTICAL_SCROLL";if(n&&f&&f.isConnected&&y&&u&&d>0){let{vh:L}=W(),E=Math.max(0,document.documentElement.scrollHeight-L),k=m!==void 0?f.getBoundingClientRect().top-m:void 0,R=ct({oldScrollY:d,oldMaxScroll:h,newMaxScroll:E,anchorDeltaPx:k});window.scrollTo({top:R,left:0,behavior:"auto"}),B=f,$=m??null}else n&&f&&f.isConnected?(B=f,$=null):(B=null,$=null);se(a.payload?.targetPage,!1,q,n?f:null);break}case"measure":se(a.payload?.targetPage);break;case"goToPage":q=!1,Te(Number(a.payload?.index??0));break;case"goToEnd":{q=!0,ee=!1;let{vh:n}=W(),r=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:r,left:0,behavior:"auto"}),b=Math.max(0,p-1),re();break}case"goToAnchor":fo(a.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),J("selection",{active:!1,text:""});break}case"chapterEnter":{let n=G(),r=Math.max(150,Math.min(1200,Number(a.payload?.durationMs??320))),o=i==="PROTO_B_CONTROLLED_LAYOUT"?"bfChapterEnterOpacity":Sn(i,a.payload?.forward!==!1);n.style.animation="none",n.offsetWidth,n.style.animation=`${o} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{J("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ve),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ve):window.BookFlowBridge.onmessage=Ve);let Rt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',ie=null;document.addEventListener("click",e=>{let a=e.target;if(!a)return;let n=a.closest("[data-bf-ann]");if(n){let E=n.getAttribute("data-bf-ann");if(E){J("annotationTapped",{id:E});return}}let r=a.closest("a[href]");if(!r)return;let o=r.getAttribute("href")||"",c=Bn(o,window.location.pathname||"");if(!c)return;let u=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,d=(r.textContent||"").trim(),h=ze(c),f=!!r.closest(Rt),m=!!(h&&!h.closest(Rt));if(An(u,d,c,f,m)){e.preventDefault(),e.stopPropagation(),h?he(h):ie&&ie.isConnected&&he(ie);return}if(Nn(u,d,c)&&h&&!f){e.preventDefault(),e.stopPropagation(),ie=r;let E=h.closest("aside, li, p, div")||h,k=we(E,!1).slice(0,1600)||(E.textContent||"").trim().slice(0,1600),{vw:R,vh:O}=W(),N=st(r.getBoundingClientRect(),R,O);J("footnoteTapped",{href:o,label:d||"Footnote",inlineHtml:k,bounds:N});return}h?(e.preventDefault(),e.stopPropagation(),he(h)):f&&ie&&ie.isConnected&&(e.preventDefault(),e.stopPropagation(),he(ie))}),window.addEventListener("touchstart",()=>{ee=!0,q=!1,B=null,$=null},{passive:!0});let Pe=null;window.addEventListener("scroll",()=>{Pe!==null&&window.clearTimeout(Pe),Pe=window.setTimeout(()=>{Pe=null;let{vw:e,vh:a}=W();if(i==="PROTO_A_NATIVE_SCROLL"||i==="PROTO_A_JS_SCROLL"){let n=te(Math.round((window.scrollX||0)/e),p),r=n*e;Math.abs((window.scrollX||0)-r)>2&&window.scrollTo({left:r,top:0,behavior:"auto"}),n!==b&&(b=n,re())}else if(i==="VERTICAL_SCROLL"){let n=te(Math.round((window.scrollY||0)/a),p);n!==b&&(b=n),re()}},120)},{passive:!0});let Se=null;window.addEventListener("resize",()=>{Se!==null&&window.clearTimeout(Se),Se=window.setTimeout(()=>{Se=null,me=null;let{vw:e,vh:a}=W(),n=G(),r=i==="VERTICAL_SCROLL",o=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-a):0,u=r&&o>0?We(n,e,a):null,d=u?u.getBoundingClientRect().top:void 0;if(_&&vt(_),r&&o>0){let{vh:h}=W(),f=Math.max(0,document.documentElement.scrollHeight-h),m=u&&u.isConnected&&d!==void 0?u.getBoundingClientRect().top-d:void 0,y=ct({oldScrollY:o,oldMaxScroll:c,newMaxScroll:f,anchorDeltaPx:m});window.scrollTo({top:y,left:0,behavior:"auto"})}se(r?void 0:b,!0)},80)},{passive:!0});let qe=null;document.addEventListener("selectionchange",()=>{qe!==null&&window.clearTimeout(qe),qe=window.setTimeout(()=>{let e=window.getSelection(),a=e?e.toString().trim():"";if(!a||!e||e.rangeCount===0){J("selection",{active:!1,text:""});return}let n=e.getRangeAt(0),r=n.getBoundingClientRect(),{vw:o,vh:c}=W(),u=st(r,o,c),d=G(),h=Xn(d,n.commonAncestorContainer),f=null;if(h){let m=ye.get(h),y=m?m.origText:we(h,!0),L=we(h,!1),E=m?m.elementPath:Ce(h);(y||L)&&(f={elementPath:E,originalText:y.slice(0,16e3),currentText:L.slice(0,16e3)})}J("selection",{active:!0,text:a.slice(0,1200),rect:u,paragraph:f})},90)});async function At(){G();let e=document.fonts;e&&e.ready&&e.status==="loading"&&await Promise.race([e.ready.catch(()=>{}),new Promise(a=>window.setTimeout(a,160))]),Pt(),J("ready",{schema:s})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{At()},{once:!0}):At()})();})();
