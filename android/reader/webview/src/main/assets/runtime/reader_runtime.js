(()=>{function se(n,s,c){let a=Math.max(1,Math.floor(s)),f=Math.max(a,Math.ceil(c));if(n.length===0){let y=[0];for(let x=a;x<f;x+=a)y.push(x);return y}let g=!0,h=[],d=-1/0,S=-1/0;for(let y=0;y<n.length;y++){let x=n[y];if(!Number.isFinite(x.top)||!Number.isFinite(x.bottom))continue;let E=x.top<0?0:x.top,k=x.bottom;k<=E||((E<d||E===d&&k<S)&&(g=!1),d=E,S=k,h.push(E===x.top?x:{top:E,bottom:k}))}g||h.sort((y,x)=>y.top-x.top||y.bottom-x.bottom);let T=[0],w=0;for(let y=0;y<h.length;y++){let x=h[y];if(!(x.bottom<=w))for(;x.bottom>w+a;){let E=x.top>w+4?Math.floor(x.top):w+a;if(E<=w||E>=f)break;T.push(E),w=E}}for(;T[T.length-1]+a<f-2;)T.push(T[T.length-1]+a);return T}function ce(n){let s=Math.max(120,Math.floor(n.viewportWidthPx)),c=Math.max(0,Math.floor(n.marginLeftPx)),a=Math.max(0,Math.floor(n.marginRightPx));if(n.twoColumnOnWide&&s>=700){let g=Math.max(16,c+a),h=Math.max(120,Math.floor((s-c-a-g)/2));return{columnsPerViewport:2,columnWidthPx:h,columnGapPx:g,contentMaxWidthPx:h}}let f=Math.max(120,s-c-a);return{columnsPerViewport:1,columnWidthPx:f,columnGapPx:c+a,contentMaxWidthPx:f}}function me(n,s){let c=Math.max(1,s),f=(Math.max(c,n)-2)/c;return Math.max(1,Math.ceil(f))}function j(n,s){if(!Number.isFinite(n))return 0;let c=Math.max(0,s-1);return Math.min(c,Math.max(0,Math.round(n)))}function ue(n,s){return!n||!s?!0:n!==s}function de(n,s,c){let a=Math.max(1,s),f=Math.max(1,c),g=w=>Number.isFinite(w)?Math.min(1,Math.max(0,w)):0,h=g(n.left/a),d=Math.max(h,g(n.right/a)),S=g(n.top/f),T=Math.max(S,g(n.bottom/f));return{left:h,top:S,right:d,bottom:T}}function fe(n){let s=Math.max(0,Number.isFinite(n.newMaxScroll)?n.newMaxScroll:0);if(s===0)return 0;let c=Math.max(0,Number.isFinite(n.oldScrollY)?n.oldScrollY:0);if(c===0)return 0;if(typeof n.anchorDeltaPx=="number"&&Number.isFinite(n.anchorDeltaPx)){let g=c+n.anchorDeltaPx;return Math.min(s,Math.max(0,Math.round(g)))}let a=Math.max(1,Number.isFinite(n.oldMaxScroll)?n.oldMaxScroll:1),f=Math.min(1,Math.max(0,c/a));return Math.min(s,Math.max(0,Math.round(f*s)))}function yn(n,s,c){if(s<4||c<4||n.length<s*c*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let a=0,f=0,g=0,h=0,d=0,S=Math.max(1,Math.floor(s/64)),T=Math.max(1,Math.floor(c/64)),w=Math.max(2,Math.floor(s*.04)),y=Math.max(2,Math.floor(c*.04));for(let N=0;N<c;N+=T)for(let H=0;H<s;H+=S){let G=(N*s+H)*4,J=n[G],_=n[G+1],F=n[G+2];if(n[G+3]<20)continue;let z=Math.max(J,_,F),D=Math.min(J,_,F),v=z===0?0:(z-D)/z,B=.2126*J+.7152*_+.0722*F;d++,v>.22&&B>45&&B<225&&h++,(H<w||H>=s-w||N<y||N>=c-y)&&(a++,B>=218&&(v<=.16||z-D<=16)?f++:B<=36&&(v<=.25||z-D<=18)&&g++)}if(a===0||d===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let x=f/a,E=g/a,k=h/d,A=x>=.78&&k<.35,U=E>=.78&&k<.35;return{isTextLikeLightBg:A,isTextLikeDarkBg:U,borderWhiteRatio:x,borderDarkRatio:E}}function wn(n,s){let c=new Uint8ClampedArray(n.length);for(let a=0;a<n.length;a+=4){let f=n[a],g=n[a+1],h=n[a+2],d=n[a+3];if(d===0){c[a]=0,c[a+1]=0,c[a+2]=0,c[a+3]=0;continue}let S=Math.max(f,g,h),T=Math.min(f,g,h),w=S-T,y=.2126*f+.7152*g+.0722*h;if(s.sourceBgMode==="light"){let x=Math.max(255-f,255-g,255-h),E=d;if(s.transparentBg){if(x<=22&&w<=22)E=0;else if(x<85&&w<40){let k=(x-22)/63;E=Math.round(d*Math.min(1,Math.max(0,k)))}}if(s.targetDarkBg&&E>0)if(w<32){let k=Math.min(1,Math.max(0,(235-y)/215)),A=Math.round(135+k*106);f=A,g=A+2,h=Math.min(255,A+6)}else y<90&&(f=Math.min(255,Math.round(f*1.28+18)),g=Math.min(255,Math.round(g*1.28)),h=Math.min(255,Math.round(h*1.28)));c[a]=f,c[a+1]=g,c[a+2]=h,c[a+3]=E}else{let x=Math.max(f,g,h),E=d;if(s.transparentBg){if(x<=24&&w<=22)E=0;else if(x<80&&w<38){let k=(x-24)/56;E=Math.round(d*Math.min(1,Math.max(0,k)))}}if(!s.targetDarkBg&&E>0&&w<32){let k=Math.min(1,Math.max(0,(y-20)/215)),A=Math.round(110-k*88);f=A,g=A,h=A}c[a]=f,c[a+1]=g,c[a+2]=h,c[a+3]=E}}return c}var Mn=24,ge=12*1024*1024,q=new Map,at=0;function Cn(n,s){let c=q.get(n);if(c!==void 0&&(at=Math.max(0,at-c.length),q.delete(n)),!(s.length>ge)){for(;q.size>=Mn||at+s.length>ge&&q.size>0;){let a=q.keys().next().value;if(a===void 0)break;let f=q.get(a)||"";q.delete(a),at=Math.max(0,at-f.length)}q.set(n,s),at+=s.length}}function Sn(n){let s=2166136261;for(let c=0;c<n.length;c++)s^=n.charCodeAt(c),s=Math.imul(s,16777619);return(s>>>0).toString(36)}function En(n,s){return`${s.isDarkTheme?"D":"L"}_${s.transparentImageBackground?"T":"0"}_${s.invertImageInDarkMode?"I":"0"}_${Sn(n)}_${n.length}`}function he(n){return n?/^data:image\/svg\+xml/i.test(n)||/\.svg(?:[?#].*)?$/i.test(n):!0}async function vn(n,s){if(!n||!s.transparentImageBackground&&!(s.isDarkTheme&&s.invertImageInDarkMode))return{src:n,mode:"original"};if(he(n))return{src:n,mode:"original"};let c=En(n,s),a=q.get(c);if(a!==void 0)return q.delete(c),q.set(c,a),{src:a,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:n,mode:"original"};try{let f=await new Promise((y,x)=>{let E=new Image;/^https?:/i.test(n)&&(E.crossOrigin="anonymous"),E.onload=()=>y(E),E.onerror=()=>x(new Error("Image load error")),E.src=n}),g=f.naturalWidth,h=f.naturalHeight;if(g<8||h<8||g>2400||h>2400||g*h>4e6)return{src:n,mode:"original"};let d=document.createElement("canvas");d.width=g,d.height=h;let S=d.getContext("2d",{willReadFrequently:!0});if(!S)return{src:n,mode:"original"};S.drawImage(f,0,0);let T=S.getImageData(0,0,g,h),w=yn(T.data,g,h);if(s.transparentImageBackground&&(w.isTextLikeLightBg||w.isTextLikeDarkBg)){let y=wn(T.data,{targetDarkBg:s.isDarkTheme,transparentBg:!0,sourceBgMode:w.isTextLikeLightBg?"light":"dark"});T.data.set(y),S.putImageData(T,0,0);let x=d.toDataURL("image/png");return Cn(c,x),{src:x,mode:"transparent-text"}}return s.isDarkTheme&&s.invertImageInDarkMode?{src:n,mode:"css-invert"}:{src:n,mode:"original"}}catch{return{src:n,mode:"original"}}}var xt=0;function pe(n,s,c){xt+=1;let a=xt,f=Array.from(n.querySelectorAll("img"));if(f.length===0)return;let g=s.transparentImageBackground||s.isDarkTheme&&s.invertImageInDarkMode,h=0;for(let d of f){if(d.getAttribute("data-bf-cover")==="true"||d.closest(".bf-cover-page")){d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed");continue}let S=d.getAttribute("data-bf-orig-src")||d.getAttribute("src")||"";if(!S)continue;if(d.hasAttribute("data-bf-orig-src")||d.setAttribute("data-bf-orig-src",S),!g||he(S)){d.getAttribute("src")!==S&&d.setAttribute("src",S),d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed");continue}let T=d.dataset.bfResolvedUrl||d.currentSrc||d.src||S;T&&!T.startsWith("data:image/png")&&(d.dataset.bfResolvedUrl=T);let w=d.dataset.bfResolvedUrl||S;h+=1,vn(w,s).then(y=>{a!==xt||!n.contains(d)||(y.mode==="transparent-text"?(d.removeAttribute("data-bf-invert"),d.setAttribute("data-bf-processed","transparent"),d.setAttribute("src",y.src)):y.mode==="css-invert"?(d.removeAttribute("data-bf-processed"),d.getAttribute("src")!==S&&d.setAttribute("src",S),d.setAttribute("data-bf-invert","true")):(d.removeAttribute("data-bf-invert"),d.removeAttribute("data-bf-processed"),d.getAttribute("src")!==S&&d.setAttribute("src",S)))}).finally(()=>{h-=1,h===0&&a===xt&&c&&c()})}}function Tn(n){return n.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function yt(n){return!!n&&/[\p{L}\p{N}_]/u.test(n)}function be(n){return!Array.isArray(n)||n.length===0?[]:n.map((c,a)=>({rule:c,index:a})).filter(({rule:c})=>!!(c&&c.enabled!==!1&&c.originalTerm&&c.originalTerm.length>0)).sort((c,a)=>{let f=a.rule.originalTerm.length-c.rule.originalTerm.length;return f!==0?f:c.index-a.index}).map(({rule:c})=>({rule:c,wholeWord:c.wholeWord!==!1,startsWord:yt(c.originalTerm[0]),endsWord:yt(c.originalTerm[c.originalTerm.length-1]),regex:new RegExp(Tn(c.originalTerm),c.caseSensitive?"g":"gi")}))}function xe(n,s){if(!n||s.length===0)return[{text:n,ruleId:null,originalText:null}];let c=new Array(s.length);for(let g=0;g<s.length;g++)c[g]={start:-1,end:-1,matchedText:""};let a=[],f=0;for(;f<n.length;){let g=-1,h=-1,d=null,S="";for(let T=0;T<s.length;T++){let w=c[T];if(w.start===-2)continue;let y=s[T];if(w.start<f){y.regex.lastIndex=f;let x=y.regex.exec(n),E=!1;for(;x;){let k=x.index,A=k+x[0].length;if(y.wholeWord){let U=!y.startsWord||k===0||!yt(n[k-1]),N=!y.endsWord||A>=n.length||!yt(n[A]);if(!U||!N){y.regex.lastIndex=k+1,x=y.regex.exec(n);continue}}w.start=k,w.end=A,w.matchedText=x[0],E=!0;break}if(!E){w.start=-2;continue}}(g===-1||w.start<g||w.start===g&&w.end-w.start>h-g)&&(g=w.start,h=w.end,d=y.rule,S=w.matchedText)}if(d===null||g===-1){if(f===0)return[{text:n,ruleId:null,originalText:null}];a.push({text:n.slice(f),ruleId:null,originalText:null});break}g>f&&a.push({text:n.slice(f,g),ruleId:null,originalText:null}),a.push({text:d.replacementTerm??"",ruleId:d.id,originalText:S}),f=Math.max(h,g+1)}return a.length>0?a:[{text:n,ruleId:null,originalText:null}]}function ye(n,s,c=1,a=1){let f=Math.max(10,Math.min(36,Number.isFinite(n)?n:18)),g=Math.max(.7,Math.min(2,Number.isFinite(s)?s:1)),h=Math.max(.75,Math.min(1.35,Number.isFinite(c)?c:1)),d=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),S=Math.abs(h-d)>.03?h/d:1;return Math.round(f*g*S*10)/10}function we(n,s){return n?`#bf-reader-content { text-shadow: ${s?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function Me(n){return n?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function Ce(n){if(!n)return!1;let s=/text-shadow\s*:\s*([^;!}]+)/gi,c=s.exec(n);for(;c;){let a=c[1].trim().toLowerCase();if(a&&a!=="none"&&a!=="initial"&&a!=="inherit"&&a!=="unset")return!0;c=s.exec(n)}return!1}function Pn(n){switch((n||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function ct(n){if(n.length===0)return 0;let s=[...n].sort((f,g)=>f.value-g.value),c=s.reduce((f,g)=>f+Math.max(1,g.weight),0),a=0;for(let f of s)if(a+=Math.max(1,f.weight),a>=c/2)return f.value;return s[s.length-1].value}function Se(n,s=1,c=!1){let a=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),f=n.reduce((v,B)=>v+Math.max(0,B.chars),0);if(n.length===0||f<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:c,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let g=n.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/a,weight:Math.max(1,v.chars)})),h=g.length>0?ct(g):18,d=Math.max(10,Math.min(36,Math.round(h))),S=n.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),T=S.length>0?ct(S):400,w=Math.max(300,Math.min(800,Math.round(T/100)*100)),y=0,x=0,E=0,k={},A=[],U=[],N=[];for(let v of n){let B=Math.max(1,v.chars);v.isItalic&&(y+=B),v.isUnderline&&(x+=B),v.hyphenAuto&&(E+=B);let Q=Pn(v.textAlign);k[Q]=(k[Q]??0)+B;let tt=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?A.push({value:v.lineHeightPx/tt,weight:B}):A.push({value:1.5,weight:B}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&U.push({value:v.marginBottomPx/tt,weight:B}),Number.isFinite(v.letterSpacingPx)&&N.push({value:v.letterSpacingPx/tt,weight:B})}let H=A.length>0?ct(A):1.7,G=Math.max(1.1,Math.min(2.6,Math.round(H*20)/20)),J=U.length>0?ct(U):1.15,_=Math.max(0,Math.min(2.2,Math.round(J*20)/20)),F=N.length>0?ct(N):0,it=Math.max(-.04,Math.min(.24,Math.round(F*100)/100)),z="epub-default",D=0;for(let[v,B]of Object.entries(k))B>D&&(z=v,D=B);return{hasProse:!0,fontSizePx:d,fontWeight:w,fontItalic:y>f*.6,fontUnderline:x>f*.6,textShadow:c,lineHeight:G,paragraphSpacingEm:_,letterSpacingEm:it,textAlign:z,hyphenation:E>f*.5}}var wt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ot=`:root #bf-page-frame #bf-reader-content div${wt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`;function Ee(n){return n?`
      :root #bf-page-frame #bf-reader-content p,
      ${Ot},
      :root #bf-page-frame #bf-reader-content li,
      :root #bf-page-frame #bf-reader-content dd,
      :root #bf-page-frame #bf-reader-content dt,
      :root #bf-page-frame #bf-reader-content td,
      :root #bf-page-frame #bf-reader-content th,
      :root #bf-page-frame #bf-reader-content blockquote {
        font-size: var(--bf-font-size) !important;
      }
      :root #bf-page-frame #bf-reader-content p :is(span, em, strong, i, b, u, s, a, font),
      :root #bf-page-frame #bf-reader-content li :is(span, em, strong, i, b, u, s, a, font),
      :root #bf-page-frame #bf-reader-content blockquote :is(span, em, strong, i, b, u, s, a, font),
      ${Ot} :is(span, em, strong, i, b, u, s, a, font) {
        font-size: inherit !important;
      }
      :root #bf-page-frame #bf-reader-content small,
      :root #bf-page-frame #bf-reader-content sub,
      :root #bf-page-frame #bf-reader-content sup {
        font-size: 0.78em !important;
        line-height: 1 !important;
      }
      :root #bf-page-frame #bf-reader-content :is(sub, sup, small) a {
        font-size: inherit !important;
      }`:""}function ve(n,s,c){return`
      :root #bf-page-frame #bf-reader-content :is(p, blockquote) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${Ot} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]), em, strong, i, b, u, s, a, font) {
        ${n}
        font-size: inherit !important;
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${s}
        ${c?"text-decoration: underline !important;":""}
      }`}function Te(n,s){return n==="VERTICAL_SCROLL"?s?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":s?"bfChapterEnterNext":"bfChapterEnterPrev"}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let s=1,c=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",a="VERTICAL_SCROLL",f=0,g=0,h=0,d=1,S=[0],T=null,w=null,y=null,x=null,E=null,k=null,A="",U=24,N=24,H=24,G=24,J=null,_=!1,F=!1,it="",z=null,D=null,v="",B="[]",Q="[]",tt="false:false",Mt="false:false:false",Nt=!1,_t=!0,$t=null,mt=new WeakMap,ut=[];function W(){let t=window.visualViewport,o=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),r=(o?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,l=(o?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,r),vh:Math.max(1,l)}}function Y(t,o){try{let r=JSON.stringify({schema:s,sessionId:c,type:t,payload:o});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(r)}catch{}}function Ct(){if(ut.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(o=>{let r=o;r.tagName.toLowerCase()==="style"&&ut.push({el:r,text:r.textContent||""})})}function Ht(){try{let t=document.body||document.documentElement;if(!t)return 1;let o=document.createElement("span");o.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),o.textContent="M",t.appendChild(o);let r=Number.parseFloat(window.getComputedStyle(o).fontSize||"100");t.removeChild(o);let l=Number.isFinite(r)&&r>0?r/100:1;return Math.max(.5,Math.min(2,l))}catch{return 1}}function Pe(){let t=V();Ct();let o=Ht(),r=ut.some(m=>Ce(m.text));if(!r){let m=t.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),p=Math.min(40,m.length);for(let b=0;b<p;b++){let M=window.getComputedStyle(m[b]).textShadow;if(M&&M!=="none"){r=!0;break}}}let l=[],e=t.querySelectorAll("p, li, blockquote, dd");for(let m=0;m<e.length&&l.length<24;m++){let p=e[m];(p.textContent||"").replace(/\s+/g," ").trim().length>=16&&l.push(p)}if(l.length<24){let m=t.querySelectorAll(`div${wt}`);for(let p=0;p<m.length&&l.length<24;p++){let b=m[p];if(b.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(b.textContent||"").replace(/\s+/g," ").trim().length>=16&&l.push(b)}}let i=l.map(m=>{let p=window.getComputedStyle(m),b=(m.textContent||"").replace(/\s+/g," ").trim().length,M=Number.parseFloat(p.fontSize||"18")||18,P=Number.parseInt(p.fontWeight||"400",10)||400,I=p.fontStyle==="italic"||p.fontStyle==="oblique",R=(p.textDecorationLine||p.textDecoration||"").toLowerCase().includes("underline"),L=Number.parseFloat(p.lineHeight||""),O=Number.isFinite(L)&&L>0?L:null,$=Number.parseFloat(p.marginBottom||"0")||0,K=Number.parseFloat(p.letterSpacing||"0"),Z=Number.isFinite(K)?K:0,X=(p.hyphens||p.webkitHyphens||"").toLowerCase();return{chars:b,fontSizePx:M,fontWeight:P,isItalic:I,isUnderline:R,lineHeightPx:O,marginBottomPx:$,letterSpacingPx:Z,textAlign:p.textAlign||"start",hyphenAuto:X==="auto"}}),u=Se(i,o,r);_t=u.hasProse,Y("epubCss",{hasProse:u.hasProse,fontSizePx:u.fontSizePx,fontWeight:u.fontWeight,fontItalic:u.fontItalic,fontUnderline:u.fontUnderline,textShadow:u.textShadow,lineHeight:u.lineHeight,paragraphSpacingEm:u.paragraphSpacingEm,letterSpacingEm:u.letterSpacingEm,textAlign:u.textAlign,hyphenation:u.hyphenation,zoomScale:o})}function V(){if(x&&document.body.contains(x))return y=document.getElementById("bf-page-frame"),x;let t=document.getElementById("bf-reader-content");if(t)return x=t,t.classList.add("bookflow-reader-prose"),y=document.getElementById("bf-page-frame"),t;let o=document.createElement("div");o.id="bf-page-frame";let r=document.createElement("div");for(r.id="bf-reader-content",r.className="bookflow-reader-prose";document.body.firstChild;)r.appendChild(document.body.firstChild);return o.appendChild(r),document.body.appendChild(o),y=o,x=r,Ct(),r}function Le(){if(T&&T.parentNode)return T;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),T=t,t}function ke(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function dt(t,o){let r=t.querySelectorAll(`span[${o}]`);r.length!==0&&(r.forEach(l=>{let e=l.parentNode;if(e){if(o==="data-bf-glossary"){let i=l.getAttribute("data-bf-orig");if(i!==null){e.replaceChild(document.createTextNode(i),l);return}}for(;l.firstChild;)e.insertBefore(l.firstChild,l);e.removeChild(l)}}),t.normalize())}function Ft(t,o){let r=[],l=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),e=l.nextNode();for(;e;){let i=e.parentElement;i&&e.nodeValue&&e.nodeValue.trim().length>0&&!i.closest(o)&&r.push(e),e=l.nextNode()}return r}function Re(t,o){if(dt(t,"data-bf-glossary"),!o||o==="[]")return;let r=[];try{let i=JSON.parse(o);Array.isArray(i)&&(r=i)}catch{return}let l=be(r);if(l.length===0)return;let e=Ft(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let i of e){let u=i.nodeValue||"",m=xe(u,l);if(m.length===1&&m[0].ruleId===null)continue;let p=i.parentNode;if(!p)continue;let b=document.createDocumentFragment();for(let M of m)if(M.ruleId===null)M.text&&b.appendChild(document.createTextNode(M.text));else{let P=document.createElement("span");P.setAttribute("data-bf-glossary",M.ruleId),P.setAttribute("data-bf-orig",M.originalText??""),P.className="bf-glossary-term",P.textContent=M.text,b.appendChild(P)}p.replaceChild(b,i)}}function Ae(t,o){let r=t.replace("#","");if(r.length!==6)return`rgba(250, 204, 21, ${o})`;let l=parseInt(r.slice(0,2),16),e=parseInt(r.slice(2,4),16),i=parseInt(r.slice(4,6),16);return`rgba(${l}, ${e}, ${i}, ${o})`}function Be(t,o){if(dt(t,"data-bf-ann"),!o||o==="[]")return;let r=[];try{let e=JSON.parse(o);Array.isArray(e)&&(r=e)}catch{return}if(r.length===0)return;let l=Ft(t,"script, style, [data-bf-ann]");if(l.length!==0)for(let e of r){let i=(e.quoteExact||"").trim();if(i)for(let u=0;u<l.length;u++){let m=l[u],p=m.nodeValue||"",b=p.indexOf(i);if(b===-1)continue;let M=m.parentNode;if(!M)break;let P=document.createDocumentFragment(),I=b>0?document.createTextNode(p.slice(0,b)):null;I&&P.appendChild(I);let C=document.createElement("span");C.setAttribute("data-bf-ann",e.id),C.className=`bf-ann bf-ann-${e.style||"fill"}`,e.style==="underline"?(C.style.borderBottom=`2px solid ${e.colorHex||"#F59E0B"}`,C.style.paddingBottom="1px"):e.style==="strike"?(C.style.textDecoration="line-through",C.style.textDecorationColor=e.colorHex||"#F59E0B",C.style.textDecorationThickness="2px"):e.style==="wavy"?(C.style.textDecoration="underline wavy",C.style.textDecorationColor=e.colorHex||"#F59E0B"):(C.style.backgroundColor=Ae(e.colorHex||"#FACC15",.34),C.style.borderRadius="3px",C.style.padding="0 1px"),e.note&&e.note.trim().length>0&&C.setAttribute("data-bf-has-note","1"),C.textContent=p.slice(b,b+i.length),P.appendChild(C);let R=b+i.length<p.length?document.createTextNode(p.slice(b+i.length)):null;R&&P.appendChild(R),M.replaceChild(P,m);let L=[];I&&I.nodeValue&&I.nodeValue.trim().length>0&&L.push(I),R&&R.nodeValue&&R.nodeValue.trim().length>0&&L.push(R),l.splice(u,1,...L);break}}}function Ie(t,o,r){if(dt(t,"data-bf-bionic"),dt(t,"data-bf-firstword"),!o&&!r)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(e=>{let i=document.createTreeWalker(e,NodeFilter.SHOW_TEXT),u=[],m=i.nextNode();for(;m;){let b=m.parentElement;b&&m.nodeValue&&m.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&u.push(m),m=i.nextNode()}let p=!1;for(let b of u){let M=b.nodeValue||"",P=b.parentNode;if(!P)continue;let I=M.split(/(\s+)/),C=document.createDocumentFragment(),R=!1;for(let L of I){if(!L||/^\s+$/.test(L)){C.appendChild(document.createTextNode(L));continue}let O=L.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!p&&r&&/[A-Za-z0-9\u00C0-\u024F]/.test(L)){p=!0,R=!0;let $=document.createElement("span");$.setAttribute("data-bf-firstword","1"),$.style.fontWeight="700",$.style.color="var(--bf-link)",$.textContent=L,C.appendChild($);continue}if(o&&O){R=!0;let $=O[1],K=O[2],Z=O[3],X=K.length<=3?1:Math.ceil(K.length*.48);$&&C.appendChild(document.createTextNode($));let ot=document.createElement("span");ot.setAttribute("data-bf-bionic","1"),ot.style.fontWeight="700",ot.textContent=K.slice(0,X),C.appendChild(ot),C.appendChild(document.createTextNode(K.slice(X)+Z));continue}C.appendChild(document.createTextNode(L))}R&&P.replaceChild(C,b)}})}function Oe(t){Ct();for(let r of ut)r.el.textContent=t?r.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(r=>{r.disabled=!t})}function Ne(t,o,r){t.querySelectorAll("[style]").forEach(e=>{let i=e;if(i.hasAttribute("data-bf-ann")||i.hasAttribute("data-bf-bionic")||i.hasAttribute("data-bf-firstword"))return;if(r)i.style.removeProperty("color"),i.style.removeProperty("background-color");else if(o){let m=(i.style.color||"").trim().toLowerCase();(m==="black"||m==="#000"||m==="#000000"||m.startsWith("rgb(0,"))&&i.style.removeProperty("color")}let u=(i.style.fontSize||"").trim().toLowerCase();(u==="0"||u==="0px"||u==="0pt"||u==="0em")&&i.style.removeProperty("font-size"),(i.style.position==="fixed"||i.style.position==="absolute")&&(i.style.position="static")})}function _e(t,o){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(l=>{let e=l;if(!(e.hasAttribute("data-bf-ann")||e.hasAttribute("data-bf-bionic")||e.hasAttribute("data-bf-firstword"))&&!e.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(o){let i=mt.get(e);i&&(i.margin?e.style.setProperty("margin",i.margin):(i.marginTop&&e.style.setProperty("margin-top",i.marginTop),i.marginBottom&&e.style.setProperty("margin-bottom",i.marginBottom)),i.fontSize&&e.style.setProperty("font-size",i.fontSize),i.lineHeight&&e.style.setProperty("line-height",i.lineHeight),mt.delete(e))}else{if(mt.has(e)||mt.set(e,{fontSize:e.style.getPropertyValue("font-size"),lineHeight:e.style.getPropertyValue("line-height"),marginTop:e.style.getPropertyValue("margin-top"),marginBottom:e.style.getPropertyValue("margin-bottom"),marginLeft:e.style.getPropertyValue("margin-left"),marginRight:e.style.getPropertyValue("margin-right"),margin:e.style.getPropertyValue("margin")}),e.style.removeProperty("font-size"),e.style.removeProperty("line-height"),e.style.getPropertyValue("margin")){let i=e.style.getPropertyValue("margin-left"),u=e.style.getPropertyValue("margin-right");e.style.removeProperty("margin"),i&&e.style.setProperty("margin-left",i),u&&e.style.setProperty("margin-right",u)}e.style.removeProperty("margin-top"),e.style.removeProperty("margin-bottom")}})}function Wt(t){let o={...t};delete o.targetPage,delete o.scrollToEnd,J=o,g+=1;let r=a;t.mode&&(a=t.mode);let l=document.documentElement,e=V(),i=Le(),u=ke(),m=t.customFontsCss||"";m!==it&&(u.textContent=m,it=m);let p=!!(t.usePublisherStyles??!0);z!==p&&(Oe(p),z=p,D=null);let{vw:b,vh:M}=W(),P=Math.max(4,Number(t.marginHorizontalPx??24)),I=Math.max(4,Number(t.marginVerticalPx??24)),C=Math.max(4,Number(t.marginLeftPx??P)),R=Math.max(4,Number(t.marginRightPx??P)),L=Math.max(4,Number(t.marginTopPx??I)),O=Math.max(4,Number(t.marginBottomPx??I));U=Math.round((L+O)/2),N=C,H=L,G=O;let $=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),K=Math.max(.7,Math.min(2,Number(t.fontScale??1))),Z=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),X=D??(D=Ht()),ot=ye($,K,Z,X),Ye=Math.max(300,Math.min(800,Number(t.fontWeight??400))),Yt=!!(t.fontItalic??!1),Ut=!!(t.fontUnderline??!1),Ue=!!(t.textShadow??!0),Je=!!(t.fontSmoothing??!0),Ke=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),je=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),Xe=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),Jt=t.textAlign||"epub-default",Kt=Jt!=="epub-default",jt=!!t.isEpubDefault,pt=!!(t.preservePublisherTypography??(jt&&p)),Ze=t.fontFamilyCss||"Literata, Georgia, serif",Qe=t.backgroundColor||"#F7F3EA",tn=t.textColor||"#231F1A",en=t.linkColor||"#1D4ED8",rt=!!(t.isDarkTheme??!1),vt=!!(t.overridePublisherColors??!0),Xt=!!(t.hyphenation??!1),nn=!!(t.indentFirstLine??!1),on=!!(t.trimBlankLines??!1),rn=!!(t.twoColumnOnWide??!1),Tt=!!(t.invertImageInDarkMode??!1),Pt=!!(t.transparentImageBackground??!1),an=!!(t.hasBackgroundTexture??!1),Lt=ce({viewportWidthPx:b,marginLeftPx:C,marginRightPx:R,twoColumnOnWide:rn});l.style.setProperty("--bf-bg",Qe),l.style.setProperty("--bf-fg",tn),l.style.setProperty("--bf-link",en),l.style.setProperty("--bf-font-family",Ze),l.style.setProperty("--bf-font-size",`${ot}px`),l.style.setProperty("--bf-font-weight",String(Ye)),l.style.setProperty("--bf-line-height",String(Ke)),l.style.setProperty("--bf-para-gap",`${je}em`),l.style.setProperty("--bf-letter-spacing",`${Xe}em`),l.style.setProperty("--bf-margin-h",`${P}px`),l.style.setProperty("--bf-margin-v",`${I}px`),l.style.setProperty("--bf-text-align",Kt?Jt:"start");let kt=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",ln=a==="PROTO_B_CONTROLLED_LAYOUT";e.style.transform="",y&&(y.style.height=""),A="";let sn=vt?`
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
      }`:"",Zt=kt?`
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(b)}px !important;
        height: ${Math.round(M)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(M)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(M)}px !important;
        padding: ${L}px ${R}px ${O}px ${C}px !important;
        column-width: ${Lt.columnWidthPx}px !important;
        column-gap: ${Lt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:ln?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(b)}px !important;
        height: ${Math.round(M)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${L}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(M)-L-O)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${R}px 0 ${C}px !important;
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
        padding: ${L}px ${R}px ${O}px ${C}px !important;
        overflow-x: hidden;
      }`,cn=Math.max(160,Math.floor(M)-L-O-24),Rt=kt?`${Lt.contentMaxWidthPx}px`:"100%",Qt=an?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",lt=jt?"":"font-family: var(--bf-font-family) !important;",st=Kt?"text-align: var(--bf-text-align) !important;":"",mn=Yt?"font-style: italic !important;":"font-style: normal !important;",te=Yt?"font-style: italic !important;":"",ee=Ut?"text-decoration: underline !important;":"text-decoration: none;",ne=we(Ue,rt),bt=Me(Je),un=nn?"#bf-reader-content p { text-indent: 1.6em !important; }":"",dn=on?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",fn=Math.abs(Z-X)>.03?`font-size: ${(Z/X*100).toFixed(2)}%;`:"",gn=Ee(_t),hn=ve(lt,te,Ut),pn=pt?`
      html {
        ${fn}
      }
      html, body {
        ${Qt}
        color: var(--bf-fg);
        ${bt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Xt?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${Zt}
      #bf-reader-content {
        ${bt}
        ${st}
      }
      ${gn}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${st}
        text-wrap: balance;
      }
      ${ne}
      `:`
      html, body {
        ${Qt}
        color: var(--bf-fg);
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${bt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Xt?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${Zt}
      #bf-reader-content {
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${bt}
        ${st}
        ${ee}
      }
      #bf-reader-content p,
      #bf-reader-content div${wt},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content dt,
      #bf-reader-content td,
      #bf-reader-content th,
      #bf-reader-content blockquote {
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        ${st}
        ${mn}
        ${ee}
      }
      ${hn}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${lt}
        ${st}
        ${te}
        text-wrap: balance;
      }
      #bf-reader-content h1 {
        font-size: calc(var(--bf-font-size) * 1.45) !important;
        line-height: 1.24;
        font-weight: 700;
        margin: 0.55em 0 0.35em;
      }
      #bf-reader-content h2 {
        font-size: calc(var(--bf-font-size) * 1.26) !important;
        line-height: 1.28;
        font-weight: 700;
        margin: 0.5em 0 0.32em;
      }
      #bf-reader-content h3 {
        font-size: calc(var(--bf-font-size) * 1.14) !important;
        line-height: 1.32;
        font-weight: 600;
        margin: 0.42em 0 0.28em;
      }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        font-size: calc(var(--bf-font-size) * 1.04) !important;
        line-height: 1.36;
        font-weight: 600;
        margin: 0.32em 0 0.22em;
      }
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        font-size: 0.78em !important;
        line-height: 1;
      }
      ${ne}
      `;i.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${pn}
      ${un}
      ${dn}
      #bf-reader-content figure {
        max-width: ${Rt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${cn}px !important;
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
        font-size: 0.88em;
        max-width: ${Rt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Rt} !important;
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
      ${sn}
    `;let oe=`${rt}:${vt}`;oe!==v&&(Ne(e,rt,vt),v=oe),$t!==pt&&(_e(e,pt),$t=pt);let At=t.glossaryJson||"[]",Bt=t.annotationsJson||"[]",re=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,ae=At!==B,ie=ae||Bt!==Q,bn=ie||re!==tt;ae&&(Re(e,At),B=At),ie&&(Be(e,Bt),Q=Bt),bn&&(Ie(e,!!t.bionicReading,!!t.highlightFirstWord),tt=re);let It=`${rt}:${Pt}:${Tt}`,le=Pt||rt&&Tt;if(It!==Mt&&(le||Nt)){Mt=It,Nt=le;let xn=g;pe(e,{transparentImageBackground:Pt,invertImageInDarkMode:Tt,isDarkTheme:rt},()=>{if(xn!==g)return;et(h,!1,_&&!F&&a==="VERTICAL_SCROLL")})}else Mt=It;!kt&&!t.scrollToEnd&&(r!==a||t.targetPage===0)&&window.scrollTo(0,0),$e(g),He(e,g)}function $e(t){let o=document.fonts;!o||!o.ready||o.status==="loaded"||o.ready.then(()=>{if(t!==g)return;let r=_&&!F&&a==="VERTICAL_SCROLL";et(h,!r,r)}).catch(()=>{})}function He(t,o){t.querySelectorAll("img").forEach(l=>{let e=l;if(e.complete||e.dataset.bfLoadBound==="1")return;e.dataset.bfLoadBound="1";let i=()=>{if(o!==g)return;et(h,!1,_&&!F&&a==="VERTICAL_SCROLL")};e.addEventListener("load",i,{once:!0}),e.addEventListener("error",i,{once:!0})})}let Fe=new Set(["img","svg","table","figure","pre"]),zt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function We(t){let o=[],r=t.querySelectorAll(zt),l=t.getBoundingClientRect(),e=k??(k=document.createRange());for(let i=0;i<r.length;i++){let u=r[i],m=u.tagName.toLowerCase();if(Fe.has(m)){let b=u.getBoundingClientRect();b.height>0&&o.push({top:b.top-l.top,bottom:b.bottom-l.top});continue}if((m==="blockquote"||m==="li")&&u.querySelector(zt))continue;try{e.selectNodeContents(u);let b=e.getClientRects();if(b.length>0){for(let M=0;M<b.length;M++){let P=b[M];P.height>0&&P.width>0&&o.push({top:P.top-l.top,bottom:P.bottom-l.top})}continue}}catch{}let p=u.getBoundingClientRect();p.height>0&&o.push({top:p.top-l.top,bottom:p.bottom-l.top})}try{e.collapse(!0)}catch{}return o}function Dt(t,o,r){let l=V(),e=Math.max(120,Math.floor(r)-H-G),i=o[t]??0,u=t+1<o.length?o[t+1]:i+e,m=Math.max(1,Math.min(e,u-i+2));y&&y.style.setProperty("height",`${m}px`,"important"),l.style.transform=`translate3d(0, -${i}px, 0)`}function et(t,o=!1,r=!1){let l=performance.now(),{vw:e,vh:i}=W(),u=V(),m=1,p=0,b=[];if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let R=Math.max(e,document.documentElement.scrollWidth,u.scrollWidth);m=me(R,e),b=[],p=j(t??h,m),a==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:p*e,top:0,behavior:"auto"})}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let R=Math.max(120,Math.floor(i)-H-G);u.style.transform="";let L=Math.max(R,u.scrollHeight),O=We(u);b=se(O,R,L),m=Math.max(1,b.length),p=j(t??h,m),Dt(p,b,i)}else{let R=Math.max(i,document.documentElement.scrollHeight,u.scrollHeight);if(b=[],m=Math.max(1,Math.ceil(R/i)),r){let L=Math.max(0,R-i);window.scrollTo({top:L,left:0,behavior:"auto"}),p=Math.max(0,m-1)}else if(typeof t=="number"&&t>0){let L=j(t,m),O=Math.max(0,R-i),$=L>=m-1?O:L*i;window.scrollTo({top:$,left:0,behavior:"auto"}),p=L}else p=j(Math.round((window.scrollY||0)/i),m)}let M=`${a}:${m}:${Math.round(e)}x${Math.round(i)}:${b.length}:${b[b.length-1]??0}`;if(o&&M===A&&!r)return;A=M,f+=1,d=m,h=p,S=b;let P=Math.round((performance.now()-l)*100)/100,I=u.querySelector("p")||u,C=window.getComputedStyle(I);Y("layout",{mode:a,layoutVersion:f,pageCount:d,currentPage:h,viewportWidth:Math.round(e),viewportHeight:Math.round(i),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:S,measureMs:P,computedSample:{fontSizePx:Number.parseFloat(C.fontSize||"18")||18,lineHeightPx:Number.parseFloat(C.lineHeight||"27")||27,fontWeight:Number.parseInt(C.fontWeight||"400",10)||400}}),nt()}function Vt(t){let o=[],r=t,l=V();for(;r&&r!==l&&r!==document.body&&r!==document.documentElement;){if(r.nodeType===Node.ELEMENT_NODE&&r.parentNode){let e=r,i=e.parentNode.children,u=0;for(let m=0;m<i.length;m++)if(i[m]===e){u=m;break}o.unshift(`${e.tagName.toLowerCase()}[${u}]`)}r=r.parentNode}return o.join("/")||"root"}let ze="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",De="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function qt(t,o,r){let l=t.querySelectorAll(ze),e=a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL",i=Math.max(4,Math.min(r*.4,H+4)),u=Math.max(4,Math.min(o*.4,N+4));for(let m=0;m<l.length;m++){let p=l[m],b=p.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&p.querySelector(De))continue;let M=p.getBoundingClientRect();if(!(M.width<=0||M.height<=0)){if(e){if(M.right>u&&M.left<o-4&&M.bottom>0&&M.top<r)return p}else if(M.bottom>i&&M.top<r-4)return p}}return null}function Ve(){let t=V(),{vw:o,vh:r}=W(),l=Math.min(o-24,Math.max(48,N+16)),e=Math.min(r-24,H+28),i="",u="root",m,p=qt(t,o,r);if(p)u=Vt(p),p.id&&(m=p.id),i=(p.textContent||"").trim();else{let C=document.elementFromPoint(l,e);C&&C!==t&&t.contains(C)&&(u=Vt(C),C.id&&(m=C.id),i=(C.textContent||"").trim())}let b=i.replace(/\s+/g," ").trim(),M=b.slice(0,64),P=b.slice(64,96),I=d<=1?0:Math.min(1,Math.max(0,h/(d-1)));if(a==="VERTICAL_SCROLL"){let C=Math.max(0,document.documentElement.scrollHeight-r);I=C<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/C))}return{elementPath:u,elementId:m,textOffset:0,quotePrefix:"",quoteExact:M,quoteSuffix:P,chapterProgress:I}}function nt(){E=Ve();let{vw:t,vh:o}=W();Y("location",{anchor:E,progressInChapter:E.chapterProgress,pageHint:{index:h,pageCount:d,layoutVersion:f,viewportWidth:Math.round(t),viewportHeight:Math.round(o)}})}function ft(t){let{vw:o,vh:r}=W();if(h=j(t,d),a==="PROTO_A_JS_SCROLL"||a==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:h*o,top:0,behavior:"auto"});else if(a==="PROTO_B_CONTROLLED_LAYOUT")Dt(h,S,r);else{let l=Math.max(0,document.documentElement.scrollHeight-r),e=h>=d-1?l:h*r;window.scrollTo({top:e,left:0,behavior:"auto"})}nt()}function qe(t){if(!t||t==="root")return null;let o=V(),r=t.split("/").filter(Boolean);for(let l of r){let e=l.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!e)return null;let i=Number.parseInt(e[2],10),u=o.children[i];if(!u)return null;o=u}return o}function Ge(t){let o=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?qe(t.elementPath):null);if(!o){if(typeof t.chapterProgress=="number")if(a==="VERTICAL_SCROLL"){let{vh:l}=W(),e=Math.max(0,document.documentElement.scrollHeight-l);window.scrollTo({top:Math.round(t.chapterProgress*e),left:0,behavior:"auto"}),nt()}else d>1&&ft(Math.round(t.chapterProgress*(d-1)));return}let{vw:r}=W();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let e=o.getBoundingClientRect().left+(window.scrollX||0),i=j(Math.floor(e/r),d);ft(i)}else if(a==="PROTO_B_CONTROLLED_LAYOUT"){let l=V();l.style.transform="";let e=l.getBoundingClientRect(),i=o.getBoundingClientRect().top-e.top,u=0;for(let m=0;m<S.length&&S[m]<=i+12;m++)u=m;ft(u)}else o.scrollIntoView({behavior:"auto",block:"start"})}function St(t){try{let o=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!o||typeof o!="object"||ue(c,o.sessionId))return;switch(o.type){case"applyStyle":_=!!o.payload?.scrollToEnd,F=!1,Wt(o.payload||{}),et(o.payload?.targetPage,!1,_);break;case"measure":et(o.payload?.targetPage);break;case"goToPage":_=!1,ft(Number(o.payload?.index??0));break;case"goToEnd":{_=!0,F=!1;let{vh:r}=W(),l=Math.max(0,document.documentElement.scrollHeight-r);window.scrollTo({top:l,left:0,behavior:"auto"}),h=Math.max(0,d-1),nt();break}case"goToAnchor":Ge(o.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),Y("selection",{active:!1,text:""});break}case"chapterEnter":{let r=V(),l=Math.max(120,Math.min(650,Number(o.payload?.durationMs??240))),e=Te(a,o.payload?.forward!==!1);r.style.animation="none",r.offsetWidth,r.style.animation=`${e} ${l}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{Y("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",St),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",St):window.BookFlowBridge.onmessage=St),document.addEventListener("click",t=>{let o=t.target;if(!o)return;let r=o.closest("[data-bf-ann]");if(r){let b=r.getAttribute("data-bf-ann");if(b){Y("annotationTapped",{id:b});return}}let l=o.closest("a[href]");if(!l)return;let e=l.getAttribute("href")||"";if(!e.startsWith("#"))return;let i=e.slice(1);if(!i)return;let u=(l.getAttribute("epub:type")||l.getAttribute("role")||"").toLowerCase(),m=(l.textContent||"").trim();if(u.includes("noteref")||u.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(m)||/(?:fn|note|footnote|endnote)/i.test(i)){let b=document.getElementById(i);if(b){t.preventDefault(),t.stopPropagation();let P=((b.closest("aside, li, p, div")||b).textContent||"").trim().slice(0,1200);Y("footnoteTapped",{href:e,label:m||"Footnote",inlineHtml:P})}}}),window.addEventListener("touchstart",()=>{F=!0,_=!1},{passive:!0});let gt=null;window.addEventListener("scroll",()=>{gt!==null&&window.clearTimeout(gt),gt=window.setTimeout(()=>{gt=null;let{vw:t,vh:o}=W();if(a==="PROTO_A_NATIVE_SCROLL"||a==="PROTO_A_JS_SCROLL"){let r=j(Math.round((window.scrollX||0)/t),d);r!==h&&(h=r,nt())}else if(a==="VERTICAL_SCROLL"){let r=j(Math.round((window.scrollY||0)/o),d);r!==h&&(h=r),nt()}},120)},{passive:!0});let ht=null;window.addEventListener("resize",()=>{ht!==null&&window.clearTimeout(ht),ht=window.setTimeout(()=>{ht=null,D=null;let{vw:t,vh:o}=W(),r=V(),l=a==="VERTICAL_SCROLL",e=l&&window.scrollY||0,i=l?Math.max(0,document.documentElement.scrollHeight-o):0,u=l&&e>0?qt(r,t,o):null,m=u?u.getBoundingClientRect().top:void 0;if(J&&Wt(J),l&&e>0){let{vh:p}=W(),b=Math.max(0,document.documentElement.scrollHeight-p),M=u&&u.isConnected&&m!==void 0?u.getBoundingClientRect().top-m:void 0,P=fe({oldScrollY:e,oldMaxScroll:i,newMaxScroll:b,anchorDeltaPx:M});window.scrollTo({top:P,left:0,behavior:"auto"})}et(l?void 0:h,!0)},80)},{passive:!0});let Et=null;document.addEventListener("selectionchange",()=>{Et!==null&&window.clearTimeout(Et),Et=window.setTimeout(()=>{let t=window.getSelection(),o=t?t.toString().trim():"";if(!o||!t||t.rangeCount===0){Y("selection",{active:!1,text:""});return}let l=t.getRangeAt(0).getBoundingClientRect(),{vw:e,vh:i}=W(),u=de(l,e,i);Y("selection",{active:!0,text:o.slice(0,1200),rect:u})},90)});function Gt(){V(),Pe(),Y("ready",{schema:s})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",Gt,{once:!0}):Gt()})();})();
