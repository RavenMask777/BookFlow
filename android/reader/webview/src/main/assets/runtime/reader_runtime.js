(()=>{function ne(e,s,l){let r=Math.max(1,Math.floor(s)),f=Math.max(r,Math.ceil(l));if(e.length===0){let y=[0];for(let x=r;x<f;x+=r)y.push(x);return y}let h=!0,g=[],u=-1/0,S=-1/0;for(let y=0;y<e.length;y++){let x=e[y];if(!Number.isFinite(x.top)||!Number.isFinite(x.bottom))continue;let T=x.top<0?0:x.top,L=x.bottom;L<=T||((T<u||T===u&&L<S)&&(h=!1),u=T,S=L,g.push(T===x.top?x:{top:T,bottom:L}))}h||g.sort((y,x)=>y.top-x.top||y.bottom-x.bottom);let E=[0],w=0;for(let y=0;y<g.length;y++){let x=g[y];if(!(x.bottom<=w))for(;x.bottom>w+r;){let T=x.top>w+4?Math.floor(x.top):w+r;if(T<=w||T>=f)break;E.push(T),w=T}}for(;E[E.length-1]+r<f-2;)E.push(E[E.length-1]+r);return E}function oe(e){let s=Math.max(120,Math.floor(e.viewportWidthPx)),l=Math.max(0,Math.floor(e.marginLeftPx)),r=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&s>=700){let h=Math.max(16,l+r),g=Math.max(120,Math.floor((s-l-r-h)/2));return{columnsPerViewport:2,columnWidthPx:g,columnGapPx:h,contentMaxWidthPx:g}}let f=Math.max(120,s-l-r);return{columnsPerViewport:1,columnWidthPx:f,columnGapPx:l+r,contentMaxWidthPx:f}}function re(e,s){let l=Math.max(1,s),f=(Math.max(l,e)-2)/l;return Math.max(1,Math.ceil(f))}function j(e,s){if(!Number.isFinite(e))return 0;let l=Math.max(0,s-1);return Math.min(l,Math.max(0,Math.round(e)))}function ae(e,s){return!e||!s?!0:e!==s}function ie(e,s,l){let r=Math.max(1,s),f=Math.max(1,l),h=w=>Number.isFinite(w)?Math.min(1,Math.max(0,w)):0,g=h(e.left/r),u=Math.max(g,h(e.right/r)),S=h(e.top/f),E=Math.max(S,h(e.bottom/f));return{left:g,top:S,right:u,bottom:E}}function le(e){let s=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(s===0)return 0;let l=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(l===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let h=l+e.anchorDeltaPx;return Math.min(s,Math.max(0,Math.round(h)))}let r=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),f=Math.min(1,Math.max(0,l/r));return Math.min(s,Math.max(0,Math.round(f*s)))}function sn(e,s,l){if(s<4||l<4||e.length<s*l*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let r=0,f=0,h=0,g=0,u=0,S=Math.max(1,Math.floor(s/64)),E=Math.max(1,Math.floor(l/64)),w=Math.max(2,Math.floor(s*.04)),y=Math.max(2,Math.floor(l*.04));for(let N=0;N<l;N+=E)for(let H=0;H<s;H+=S){let G=(N*s+H)*4,J=e[G],$=e[G+1],W=e[G+2];if(e[G+3]<20)continue;let D=Math.max(J,$,W),z=Math.min(J,$,W),v=D===0?0:(D-z)/D,B=.2126*J+.7152*$+.0722*W;u++,v>.22&&B>45&&B<225&&g++,(H<w||H>=s-w||N<y||N>=l-y)&&(r++,B>=218&&(v<=.16||D-z<=16)?f++:B<=36&&(v<=.25||D-z<=18)&&h++)}if(r===0||u===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let x=f/r,T=h/r,L=g/u,A=x>=.78&&L<.35,U=T>=.78&&L<.35;return{isTextLikeLightBg:A,isTextLikeDarkBg:U,borderWhiteRatio:x,borderDarkRatio:T}}function cn(e,s){let l=new Uint8ClampedArray(e.length);for(let r=0;r<e.length;r+=4){let f=e[r],h=e[r+1],g=e[r+2],u=e[r+3];if(u===0){l[r]=0,l[r+1]=0,l[r+2]=0,l[r+3]=0;continue}let S=Math.max(f,h,g),E=Math.min(f,h,g),w=S-E,y=.2126*f+.7152*h+.0722*g;if(s.sourceBgMode==="light"){let x=Math.max(255-f,255-h,255-g),T=u;if(s.transparentBg){if(x<=22&&w<=22)T=0;else if(x<85&&w<40){let L=(x-22)/63;T=Math.round(u*Math.min(1,Math.max(0,L)))}}if(s.targetDarkBg&&T>0)if(w<32){let L=Math.min(1,Math.max(0,(235-y)/215)),A=Math.round(135+L*106);f=A,h=A+2,g=Math.min(255,A+6)}else y<90&&(f=Math.min(255,Math.round(f*1.28+18)),h=Math.min(255,Math.round(h*1.28)),g=Math.min(255,Math.round(g*1.28)));l[r]=f,l[r+1]=h,l[r+2]=g,l[r+3]=T}else{let x=Math.max(f,h,g),T=u;if(s.transparentBg){if(x<=24&&w<=22)T=0;else if(x<80&&w<38){let L=(x-24)/56;T=Math.round(u*Math.min(1,Math.max(0,L)))}}if(!s.targetDarkBg&&T>0&&w<32){let L=Math.min(1,Math.max(0,(y-20)/215)),A=Math.round(110-L*88);f=A,h=A,g=A}l[r]=f,l[r+1]=h,l[r+2]=g,l[r+3]=T}}return l}var mn=24,se=12*1024*1024,q=new Map,at=0;function un(e,s){let l=q.get(e);if(l!==void 0&&(at=Math.max(0,at-l.length),q.delete(e)),!(s.length>se)){for(;q.size>=mn||at+s.length>se&&q.size>0;){let r=q.keys().next().value;if(r===void 0)break;let f=q.get(r)||"";q.delete(r),at=Math.max(0,at-f.length)}q.set(e,s),at+=s.length}}function dn(e){let s=2166136261;for(let l=0;l<e.length;l++)s^=e.charCodeAt(l),s=Math.imul(s,16777619);return(s>>>0).toString(36)}function fn(e,s){return`${s.isDarkTheme?"D":"L"}_${s.transparentImageBackground?"T":"0"}_${s.invertImageInDarkMode?"I":"0"}_${dn(e)}_${e.length}`}function ce(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}async function hn(e,s){if(!e||!s.transparentImageBackground&&!(s.isDarkTheme&&s.invertImageInDarkMode))return{src:e,mode:"original"};if(ce(e))return{src:e,mode:"original"};let l=fn(e,s),r=q.get(l);if(r!==void 0)return q.delete(l),q.set(l,r),{src:r,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let f=await new Promise((y,x)=>{let T=new Image;/^https?:/i.test(e)&&(T.crossOrigin="anonymous"),T.onload=()=>y(T),T.onerror=()=>x(new Error("Image load error")),T.src=e}),h=f.naturalWidth,g=f.naturalHeight;if(h<8||g<8||h>2400||g>2400||h*g>4e6)return{src:e,mode:"original"};let u=document.createElement("canvas");u.width=h,u.height=g;let S=u.getContext("2d",{willReadFrequently:!0});if(!S)return{src:e,mode:"original"};S.drawImage(f,0,0);let E=S.getImageData(0,0,h,g),w=sn(E.data,h,g);if(s.transparentImageBackground&&(w.isTextLikeLightBg||w.isTextLikeDarkBg)){let y=cn(E.data,{targetDarkBg:s.isDarkTheme,transparentBg:!0,sourceBgMode:w.isTextLikeLightBg?"light":"dark"});E.data.set(y),S.putImageData(E,0,0);let x=u.toDataURL("image/png");return un(l,x),{src:x,mode:"transparent-text"}}return s.isDarkTheme&&s.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var pt=0;function me(e,s,l){pt+=1;let r=pt,f=Array.from(e.querySelectorAll("img"));if(f.length===0)return;let h=s.transparentImageBackground||s.isDarkTheme&&s.invertImageInDarkMode,g=0;for(let u of f){if(u.getAttribute("data-bf-cover")==="true"||u.closest(".bf-cover-page")){u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed");continue}let S=u.getAttribute("data-bf-orig-src")||u.getAttribute("src")||"";if(!S)continue;if(u.hasAttribute("data-bf-orig-src")||u.setAttribute("data-bf-orig-src",S),!h||ce(S)){u.getAttribute("src")!==S&&u.setAttribute("src",S),u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed");continue}let E=u.dataset.bfResolvedUrl||u.currentSrc||u.src||S;E&&!E.startsWith("data:image/png")&&(u.dataset.bfResolvedUrl=E);let w=u.dataset.bfResolvedUrl||S;g+=1,hn(w,s).then(y=>{r!==pt||!e.contains(u)||(y.mode==="transparent-text"?(u.removeAttribute("data-bf-invert"),u.setAttribute("data-bf-processed","transparent"),u.setAttribute("src",y.src)):y.mode==="css-invert"?(u.removeAttribute("data-bf-processed"),u.getAttribute("src")!==S&&u.setAttribute("src",S),u.setAttribute("data-bf-invert","true")):(u.removeAttribute("data-bf-invert"),u.removeAttribute("data-bf-processed"),u.getAttribute("src")!==S&&u.setAttribute("src",S)))}).finally(()=>{g-=1,g===0&&r===pt&&l&&l()})}}function gn(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}function bt(e){return!!e&&/[\p{L}\p{N}_]/u.test(e)}function ue(e){return!Array.isArray(e)||e.length===0?[]:e.map((l,r)=>({rule:l,index:r})).filter(({rule:l})=>!!(l&&l.enabled!==!1&&l.originalTerm&&l.originalTerm.length>0)).sort((l,r)=>{let f=r.rule.originalTerm.length-l.rule.originalTerm.length;return f!==0?f:l.index-r.index}).map(({rule:l})=>({rule:l,wholeWord:l.wholeWord!==!1,startsWord:bt(l.originalTerm[0]),endsWord:bt(l.originalTerm[l.originalTerm.length-1]),regex:new RegExp(gn(l.originalTerm),l.caseSensitive?"g":"gi")}))}function de(e,s){if(!e||s.length===0)return[{text:e,ruleId:null,originalText:null}];let l=new Array(s.length);for(let h=0;h<s.length;h++)l[h]={start:-1,end:-1,matchedText:""};let r=[],f=0;for(;f<e.length;){let h=-1,g=-1,u=null,S="";for(let E=0;E<s.length;E++){let w=l[E];if(w.start===-2)continue;let y=s[E];if(w.start<f){y.regex.lastIndex=f;let x=y.regex.exec(e),T=!1;for(;x;){let L=x.index,A=L+x[0].length;if(y.wholeWord){let U=!y.startsWord||L===0||!bt(e[L-1]),N=!y.endsWord||A>=e.length||!bt(e[A]);if(!U||!N){y.regex.lastIndex=L+1,x=y.regex.exec(e);continue}}w.start=L,w.end=A,w.matchedText=x[0],T=!0;break}if(!T){w.start=-2;continue}}(h===-1||w.start<h||w.start===h&&w.end-w.start>g-h)&&(h=w.start,g=w.end,u=y.rule,S=w.matchedText)}if(u===null||h===-1){if(f===0)return[{text:e,ruleId:null,originalText:null}];r.push({text:e.slice(f),ruleId:null,originalText:null});break}h>f&&r.push({text:e.slice(f,h),ruleId:null,originalText:null}),r.push({text:u.replacementTerm??"",ruleId:u.id,originalText:S}),f=Math.max(g,h+1)}return r.length>0?r:[{text:e,ruleId:null,originalText:null}]}function fe(e,s,l=1,r=1){let f=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),h=Math.max(.7,Math.min(2,Number.isFinite(s)?s:1)),g=Math.max(.75,Math.min(1.35,Number.isFinite(l)?l:1)),u=Math.max(.5,Math.min(2,Number.isFinite(r)?r:1)),S=Math.abs(g-u)>.03?g/u:1;return Math.round(f*h*S*10)/10}function he(e,s){return e?`#bf-reader-content { text-shadow: ${s?"0 1px 2px rgba(0, 0, 0, 0.42)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function ge(e){return e?"-webkit-font-smoothing: antialiased; text-rendering: optimizeLegibility; font-kerning: normal;":"-webkit-font-smoothing: auto; text-rendering: optimizeSpeed; font-kerning: none;"}function pe(e){if(!e)return!1;let s=/text-shadow\s*:\s*([^;!}]+)/gi,l=s.exec(e);for(;l;){let r=l[1].trim().toLowerCase();if(r&&r!=="none"&&r!=="initial"&&r!=="inherit"&&r!=="unset")return!0;l=s.exec(e)}return!1}function pn(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}function ct(e){if(e.length===0)return 0;let s=[...e].sort((f,h)=>f.value-h.value),l=s.reduce((f,h)=>f+Math.max(1,h.weight),0),r=0;for(let f of s)if(r+=Math.max(1,f.weight),r>=l/2)return f.value;return s[s.length-1].value}function be(e,s=1,l=!1){let r=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),f=e.reduce((v,B)=>v+Math.max(0,B.chars),0);if(e.length===0||f<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:l,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let h=e.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/r,weight:Math.max(1,v.chars)})),g=h.length>0?ct(h):18,u=Math.max(10,Math.min(36,Math.round(g))),S=e.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),E=S.length>0?ct(S):400,w=Math.max(300,Math.min(800,Math.round(E/100)*100)),y=0,x=0,T=0,L={},A=[],U=[],N=[];for(let v of e){let B=Math.max(1,v.chars);v.isItalic&&(y+=B),v.isUnderline&&(x+=B),v.hyphenAuto&&(T+=B);let Q=pn(v.textAlign);L[Q]=(L[Q]??0)+B;let tt=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?A.push({value:v.lineHeightPx/tt,weight:B}):A.push({value:1.5,weight:B}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&U.push({value:v.marginBottomPx/tt,weight:B}),Number.isFinite(v.letterSpacingPx)&&N.push({value:v.letterSpacingPx/tt,weight:B})}let H=A.length>0?ct(A):1.7,G=Math.max(1.1,Math.min(2.6,Math.round(H*20)/20)),J=U.length>0?ct(U):1.15,$=Math.max(0,Math.min(2.2,Math.round(J*20)/20)),W=N.length>0?ct(N):0,it=Math.max(-.04,Math.min(.24,Math.round(W*100)/100)),D="epub-default",z=0;for(let[v,B]of Object.entries(L))B>z&&(D=v,z=B);return{hasProse:!0,fontSizePx:u,fontWeight:w,fontItalic:y>f*.6,fontUnderline:x>f*.6,textShadow:l,lineHeight:G,paragraphSpacingEm:$,letterSpacingEm:it,textAlign:D,hyphenation:T>f*.5}}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let s=1,l=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",r="VERTICAL_SCROLL",f=0,h=0,g=0,u=1,S=[0],E=null,w=null,y=null,x=null,T=null,L=null,A="",U=24,N=24,H=24,G=24,J=null,$=!1,W=!1,it="",D=null,z=null,v="",B="[]",Q="[]",tt="false:false",xt="false:false:false",At=!1,mt=[];function F(){let t=window.visualViewport,n=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(n?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,i=(n?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,i)}}function Y(t,n){try{let o=JSON.stringify({schema:s,sessionId:l,type:t,payload:n});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function yt(){if(mt.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(n=>{let o=n;o.tagName.toLowerCase()==="style"&&mt.push({el:o,text:o.textContent||""})})}function Bt(){try{let t=document.body||document.documentElement;if(!t)return 1;let n=document.createElement("span");n.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),n.textContent="M",t.appendChild(n);let o=Number.parseFloat(window.getComputedStyle(n).fontSize||"100");t.removeChild(n);let i=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,i))}catch{return 1}}function xe(){let t=V();yt();let n=Bt(),o=mt.some(m=>pe(m.text));if(!o){let m=t.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),p=Math.min(40,m.length);for(let b=0;b<p;b++){let M=window.getComputedStyle(m[b]).textShadow;if(M&&M!=="none"){o=!0;break}}}let i=[],a=t.querySelectorAll("p, li, blockquote, dd");for(let m=0;m<a.length&&i.length<24;m++){let p=a[m];(p.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(p)}if(i.length<24){let m=t.querySelectorAll('div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"])');for(let p=0;p<m.length&&i.length<24;p++){let b=m[p];if(b.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(b.textContent||"").replace(/\s+/g," ").trim().length>=16&&i.push(b)}}let c=i.map(m=>{let p=window.getComputedStyle(m),b=(m.textContent||"").replace(/\s+/g," ").trim().length,M=Number.parseFloat(p.fontSize||"18")||18,P=Number.parseInt(p.fontWeight||"400",10)||400,I=p.fontStyle==="italic"||p.fontStyle==="oblique",R=(p.textDecorationLine||p.textDecoration||"").toLowerCase().includes("underline"),k=Number.parseFloat(p.lineHeight||""),O=Number.isFinite(k)&&k>0?k:null,_=Number.parseFloat(p.marginBottom||"0")||0,K=Number.parseFloat(p.letterSpacing||"0"),Z=Number.isFinite(K)?K:0,X=(p.hyphens||p.webkitHyphens||"").toLowerCase();return{chars:b,fontSizePx:M,fontWeight:P,isItalic:I,isUnderline:R,lineHeightPx:O,marginBottomPx:_,letterSpacingPx:Z,textAlign:p.textAlign||"start",hyphenAuto:X==="auto"}}),d=be(c,n,o);Y("epubCss",{hasProse:d.hasProse,fontSizePx:d.fontSizePx,fontWeight:d.fontWeight,fontItalic:d.fontItalic,fontUnderline:d.fontUnderline,textShadow:d.textShadow,lineHeight:d.lineHeight,paragraphSpacingEm:d.paragraphSpacingEm,letterSpacingEm:d.letterSpacingEm,textAlign:d.textAlign,hyphenation:d.hyphenation,zoomScale:n})}function V(){if(x&&document.body.contains(x))return y=document.getElementById("bf-page-frame"),x;let t=document.getElementById("bf-reader-content");if(t)return x=t,t.classList.add("bookflow-reader-prose"),y=document.getElementById("bf-page-frame"),t;let n=document.createElement("div");n.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return n.appendChild(o),document.body.appendChild(n),y=n,x=o,yt(),o}function ye(){if(E&&E.parentNode)return E;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),E=t,t}function we(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function ut(t,n){let o=t.querySelectorAll(`span[${n}]`);o.length!==0&&(o.forEach(i=>{let a=i.parentNode;if(a){if(n==="data-bf-glossary"){let c=i.getAttribute("data-bf-orig");if(c!==null){a.replaceChild(document.createTextNode(c),i);return}}for(;i.firstChild;)a.insertBefore(i.firstChild,i);a.removeChild(i)}}),t.normalize())}function It(t,n){let o=[],i=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),a=i.nextNode();for(;a;){let c=a.parentElement;c&&a.nodeValue&&a.nodeValue.trim().length>0&&!c.closest(n)&&o.push(a),a=i.nextNode()}return o}function Me(t,n){if(ut(t,"data-bf-glossary"),!n||n==="[]")return;let o=[];try{let c=JSON.parse(n);Array.isArray(c)&&(o=c)}catch{return}let i=ue(o);if(i.length===0)return;let a=It(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of a){let d=c.nodeValue||"",m=de(d,i);if(m.length===1&&m[0].ruleId===null)continue;let p=c.parentNode;if(!p)continue;let b=document.createDocumentFragment();for(let M of m)if(M.ruleId===null)M.text&&b.appendChild(document.createTextNode(M.text));else{let P=document.createElement("span");P.setAttribute("data-bf-glossary",M.ruleId),P.setAttribute("data-bf-orig",M.originalText??""),P.className="bf-glossary-term",P.textContent=M.text,b.appendChild(P)}p.replaceChild(b,c)}}function Ce(t,n){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${n})`;let i=parseInt(o.slice(0,2),16),a=parseInt(o.slice(2,4),16),c=parseInt(o.slice(4,6),16);return`rgba(${i}, ${a}, ${c}, ${n})`}function Se(t,n){if(ut(t,"data-bf-ann"),!n||n==="[]")return;let o=[];try{let a=JSON.parse(n);Array.isArray(a)&&(o=a)}catch{return}if(o.length===0)return;let i=It(t,"script, style, [data-bf-ann]");if(i.length!==0)for(let a of o){let c=(a.quoteExact||"").trim();if(c)for(let d=0;d<i.length;d++){let m=i[d],p=m.nodeValue||"",b=p.indexOf(c);if(b===-1)continue;let M=m.parentNode;if(!M)break;let P=document.createDocumentFragment(),I=b>0?document.createTextNode(p.slice(0,b)):null;I&&P.appendChild(I);let C=document.createElement("span");C.setAttribute("data-bf-ann",a.id),C.className=`bf-ann bf-ann-${a.style||"fill"}`,a.style==="underline"?(C.style.borderBottom=`2px solid ${a.colorHex||"#F59E0B"}`,C.style.paddingBottom="1px"):a.style==="strike"?(C.style.textDecoration="line-through",C.style.textDecorationColor=a.colorHex||"#F59E0B",C.style.textDecorationThickness="2px"):a.style==="wavy"?(C.style.textDecoration="underline wavy",C.style.textDecorationColor=a.colorHex||"#F59E0B"):(C.style.backgroundColor=Ce(a.colorHex||"#FACC15",.34),C.style.borderRadius="3px",C.style.padding="0 1px"),a.note&&a.note.trim().length>0&&C.setAttribute("data-bf-has-note","1"),C.textContent=p.slice(b,b+c.length),P.appendChild(C);let R=b+c.length<p.length?document.createTextNode(p.slice(b+c.length)):null;R&&P.appendChild(R),M.replaceChild(P,m);let k=[];I&&I.nodeValue&&I.nodeValue.trim().length>0&&k.push(I),R&&R.nodeValue&&R.nodeValue.trim().length>0&&k.push(R),i.splice(d,1,...k);break}}}function Te(t,n,o){if(ut(t,"data-bf-bionic"),ut(t,"data-bf-firstword"),!n&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(a=>{let c=document.createTreeWalker(a,NodeFilter.SHOW_TEXT),d=[],m=c.nextNode();for(;m;){let b=m.parentElement;b&&m.nodeValue&&m.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&d.push(m),m=c.nextNode()}let p=!1;for(let b of d){let M=b.nodeValue||"",P=b.parentNode;if(!P)continue;let I=M.split(/(\s+)/),C=document.createDocumentFragment(),R=!1;for(let k of I){if(!k||/^\s+$/.test(k)){C.appendChild(document.createTextNode(k));continue}let O=k.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!p&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(k)){p=!0,R=!0;let _=document.createElement("span");_.setAttribute("data-bf-firstword","1"),_.style.fontWeight="700",_.style.color="var(--bf-link)",_.textContent=k,C.appendChild(_);continue}if(n&&O){R=!0;let _=O[1],K=O[2],Z=O[3],X=K.length<=3?1:Math.ceil(K.length*.48);_&&C.appendChild(document.createTextNode(_));let ot=document.createElement("span");ot.setAttribute("data-bf-bionic","1"),ot.style.fontWeight="700",ot.textContent=K.slice(0,X),C.appendChild(ot),C.appendChild(document.createTextNode(K.slice(X)+Z));continue}C.appendChild(document.createTextNode(k))}R&&P.replaceChild(C,b)}})}function ve(t){yt();for(let o of mt)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function Ee(t,n,o){t.querySelectorAll("[style]").forEach(a=>{let c=a;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(o)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(n){let m=(c.style.color||"").trim().toLowerCase();(m==="black"||m==="#000"||m==="#000000"||m.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let d=(c.style.fontSize||"").trim().toLowerCase();(d==="0"||d==="0px"||d==="0pt"||d==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function Ot(t){let n={...t};delete n.targetPage,delete n.scrollToEnd,J=n,h+=1;let o=r;t.mode&&(r=t.mode);let i=document.documentElement,a=V(),c=ye(),d=we(),m=t.customFontsCss||"";m!==it&&(d.textContent=m,it=m);let p=!!(t.usePublisherStyles??!0);D!==p&&(ve(p),D=p,z=null);let{vw:b,vh:M}=F(),P=Math.max(4,Number(t.marginHorizontalPx??24)),I=Math.max(4,Number(t.marginVerticalPx??24)),C=Math.max(4,Number(t.marginLeftPx??P)),R=Math.max(4,Number(t.marginRightPx??P)),k=Math.max(4,Number(t.marginTopPx??I)),O=Math.max(4,Number(t.marginBottomPx??I));U=Math.round((k+O)/2),N=C,H=k,G=O;let _=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),K=Math.max(.7,Math.min(2,Number(t.fontScale??1))),Z=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),X=z??(z=Bt()),ot=fe(_,K,Z,X),$e=Math.max(300,Math.min(800,Number(t.fontWeight??400))),Ft=!!(t.fontItalic??!1),Dt=!!(t.fontUnderline??!1),_e=!!(t.textShadow??!0),He=!!(t.fontSmoothing??!0),We=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),Fe=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),De=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),zt=t.textAlign||"epub-default",Vt=zt!=="epub-default",qt=!!t.isEpubDefault,ze=!!(t.preservePublisherTypography??(qt&&p)),Ve=t.fontFamilyCss||"Literata, Georgia, serif",qe=t.backgroundColor||"#F7F3EA",Ge=t.textColor||"#231F1A",Ye=t.linkColor||"#1D4ED8",rt=!!(t.isDarkTheme??!1),Ct=!!(t.overridePublisherColors??!0),Gt=!!(t.hyphenation??!1),Ue=!!(t.indentFirstLine??!1),Je=!!(t.trimBlankLines??!1),Ke=!!(t.twoColumnOnWide??!1),St=!!(t.invertImageInDarkMode??!1),Tt=!!(t.transparentImageBackground??!1),je=!!(t.hasBackgroundTexture??!1),vt=oe({viewportWidthPx:b,marginLeftPx:C,marginRightPx:R,twoColumnOnWide:Ke});i.style.setProperty("--bf-bg",qe),i.style.setProperty("--bf-fg",Ge),i.style.setProperty("--bf-link",Ye),i.style.setProperty("--bf-font-family",Ve),i.style.setProperty("--bf-font-size",`${ot}px`),i.style.setProperty("--bf-font-weight",String($e)),i.style.setProperty("--bf-line-height",String(We)),i.style.setProperty("--bf-para-gap",`${Fe}em`),i.style.setProperty("--bf-letter-spacing",`${De}em`),i.style.setProperty("--bf-margin-h",`${P}px`),i.style.setProperty("--bf-margin-v",`${I}px`),i.style.setProperty("--bf-text-align",Vt?zt:"start");let Et=r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL",Xe=r==="PROTO_B_CONTROLLED_LAYOUT";a.style.transform="",y&&(y.style.height=""),A="";let Ze=Ct?`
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
      }`:"",Yt=Et?`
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
        padding: ${k}px ${R}px ${O}px ${C}px !important;
        column-width: ${vt.columnWidthPx}px !important;
        column-gap: ${vt.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`:Xe?`
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(b)}px !important;
        height: ${Math.round(M)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${k}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120,Math.floor(M)-k-O)}px;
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
        padding: ${k}px ${R}px ${O}px ${C}px !important;
        overflow-x: hidden;
      }`,Qe=Math.max(160,Math.floor(M)-k-O-24),Pt=Et?`${vt.contentMaxWidthPx}px`:"100%",Ut=je?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",lt=qt?"":"font-family: var(--bf-font-family) !important;",st=Vt?"text-align: var(--bf-text-align) !important;":"",tn=Ft?"font-style: italic !important;":"font-style: normal !important;",Jt=Ft?"font-style: italic !important;":"",Kt=Dt?"text-decoration: underline !important;":"text-decoration: none;",jt=he(_e,rt),gt=ge(He),en=Ue?"#bf-reader-content p { text-indent: 1.6em !important; }":"",nn=Je?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",on=Math.abs(Z-X)>.03?`font-size: ${(Z/X*100).toFixed(2)}%;`:"",rn=ze?`
      html {
        ${on}
      }
      html, body {
        ${Ut}
        color: var(--bf-fg);
        ${gt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Gt?"hyphens: auto; -webkit-hyphens: auto;":""}
      }
      ${Yt}
      #bf-reader-content {
        ${gt}
        ${st}
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${st}
        text-wrap: balance;
      }
      ${jt}
      `:`
      html, body {
        ${Ut}
        color: var(--bf-fg);
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${gt}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
        ${Gt?"hyphens: auto; -webkit-hyphens: auto;":"hyphens: none; -webkit-hyphens: none;"}
      }
      ${Yt}
      #bf-reader-content {
        ${lt}
        font-size: var(--bf-font-size) !important;
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${gt}
        ${st}
        ${Kt}
      }
      #bf-reader-content p,
      #bf-reader-content div:not(.bf-cover-page):not(.bf-cover):not([class*="cover"]),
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
        ${tn}
        ${Kt}
      }
      #bf-reader-content span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]) {
        ${lt}
        ${Jt}
        ${Dt?"text-decoration: underline !important;":""}
      }
      #bf-reader-content p, #bf-reader-content blockquote {
        margin-bottom: var(--bf-para-gap) !important;
      }
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${lt}
        ${st}
        ${Jt}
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
      ${jt}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${rn}
      ${en}
      ${nn}
      #bf-reader-content figure {
        max-width: ${Pt} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Qe}px !important;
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
        max-width: ${Pt} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${Pt} !important;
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
      ${Ze}
    `;let Xt=`${rt}:${Ct}`;Xt!==v&&(Ee(a,rt,Ct),v=Xt);let kt=t.glossaryJson||"[]",Lt=t.annotationsJson||"[]",Zt=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Qt=kt!==B,te=Qt||Lt!==Q,an=te||Zt!==tt;Qt&&(Me(a,kt),B=kt),te&&(Se(a,Lt),Q=Lt),an&&(Te(a,!!t.bionicReading,!!t.highlightFirstWord),tt=Zt);let Rt=`${rt}:${Tt}:${St}`,ee=Tt||rt&&St;if(Rt!==xt&&(ee||At)){xt=Rt,At=ee;let ln=h;me(a,{transparentImageBackground:Tt,invertImageInDarkMode:St,isDarkTheme:rt},()=>{if(ln!==h)return;et(g,!1,$&&!W&&r==="VERTICAL_SCROLL")})}else xt=Rt;!Et&&!t.scrollToEnd&&(o!==r||t.targetPage===0)&&window.scrollTo(0,0),Pe(h),ke(a,h)}function Pe(t){let n=document.fonts;!n||!n.ready||n.status==="loaded"||n.ready.then(()=>{if(t!==h)return;let o=$&&!W&&r==="VERTICAL_SCROLL";et(g,!o,o)}).catch(()=>{})}function ke(t,n){t.querySelectorAll("img").forEach(i=>{let a=i;if(a.complete||a.dataset.bfLoadBound==="1")return;a.dataset.bfLoadBound="1";let c=()=>{if(n!==h)return;et(g,!1,$&&!W&&r==="VERTICAL_SCROLL")};a.addEventListener("load",c,{once:!0}),a.addEventListener("error",c,{once:!0})})}let Le=new Set(["img","svg","table","figure","pre"]),Nt="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure";function Re(t){let n=[],o=t.querySelectorAll(Nt),i=t.getBoundingClientRect(),a=L??(L=document.createRange());for(let c=0;c<o.length;c++){let d=o[c],m=d.tagName.toLowerCase();if(Le.has(m)){let b=d.getBoundingClientRect();b.height>0&&n.push({top:b.top-i.top,bottom:b.bottom-i.top});continue}if((m==="blockquote"||m==="li")&&d.querySelector(Nt))continue;try{a.selectNodeContents(d);let b=a.getClientRects();if(b.length>0){for(let M=0;M<b.length;M++){let P=b[M];P.height>0&&P.width>0&&n.push({top:P.top-i.top,bottom:P.bottom-i.top})}continue}}catch{}let p=d.getBoundingClientRect();p.height>0&&n.push({top:p.top-i.top,bottom:p.bottom-i.top})}try{a.collapse(!0)}catch{}return n}function $t(t,n,o){let i=V(),a=Math.max(120,Math.floor(o)-H-G),c=n[t]??0,d=t+1<n.length?n[t+1]:c+a,m=Math.max(1,Math.min(a,d-c+2));y&&y.style.setProperty("height",`${m}px`,"important"),i.style.transform=`translate3d(0, -${c}px, 0)`}function et(t,n=!1,o=!1){let i=performance.now(),{vw:a,vh:c}=F(),d=V(),m=1,p=0,b=[];if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let R=Math.max(a,document.documentElement.scrollWidth,d.scrollWidth);m=re(R,a),b=[],p=j(t??g,m),r==="PROTO_A_JS_SCROLL"&&window.scrollTo({left:p*a,top:0,behavior:"auto"})}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let R=Math.max(120,Math.floor(c)-H-G);d.style.transform="";let k=Math.max(R,d.scrollHeight),O=Re(d);b=ne(O,R,k),m=Math.max(1,b.length),p=j(t??g,m),$t(p,b,c)}else{let R=Math.max(c,document.documentElement.scrollHeight,d.scrollHeight);if(b=[],m=Math.max(1,Math.ceil(R/c)),o){let k=Math.max(0,R-c);window.scrollTo({top:k,left:0,behavior:"auto"}),p=Math.max(0,m-1)}else if(typeof t=="number"&&t>0){let k=j(t,m),O=Math.max(0,R-c),_=k>=m-1?O:k*c;window.scrollTo({top:_,left:0,behavior:"auto"}),p=k}else p=j(Math.round((window.scrollY||0)/c),m)}let M=`${r}:${m}:${Math.round(a)}x${Math.round(c)}:${b.length}:${b[b.length-1]??0}`;if(n&&M===A&&!o)return;A=M,f+=1,u=m,g=p,S=b;let P=Math.round((performance.now()-i)*100)/100,I=d.querySelector("p")||d,C=window.getComputedStyle(I);Y("layout",{mode:r,layoutVersion:f,pageCount:u,currentPage:g,viewportWidth:Math.round(a),viewportHeight:Math.round(c),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:S,measureMs:P,computedSample:{fontSizePx:Number.parseFloat(C.fontSize||"18")||18,lineHeightPx:Number.parseFloat(C.lineHeight||"27")||27,fontWeight:Number.parseInt(C.fontWeight||"400",10)||400}}),nt()}function _t(t){let n=[],o=t,i=V();for(;o&&o!==i&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let a=o,c=a.parentNode.children,d=0;for(let m=0;m<c.length;m++)if(c[m]===a){d=m;break}n.unshift(`${a.tagName.toLowerCase()}[${d}]`)}o=o.parentNode}return n.join("/")||"root"}let Ae="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Be="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function Ht(t,n,o){let i=t.querySelectorAll(Ae),a=r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(o*.4,H+4)),d=Math.max(4,Math.min(n*.4,N+4));for(let m=0;m<i.length;m++){let p=i[m],b=p.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&p.querySelector(Be))continue;let M=p.getBoundingClientRect();if(!(M.width<=0||M.height<=0)){if(a){if(M.right>d&&M.left<n-4&&M.bottom>0&&M.top<o)return p}else if(M.bottom>c&&M.top<o-4)return p}}return null}function Ie(){let t=V(),{vw:n,vh:o}=F(),i=Math.min(n-24,Math.max(48,N+16)),a=Math.min(o-24,H+28),c="",d="root",m,p=Ht(t,n,o);if(p)d=_t(p),p.id&&(m=p.id),c=(p.textContent||"").trim();else{let C=document.elementFromPoint(i,a);C&&C!==t&&t.contains(C)&&(d=_t(C),C.id&&(m=C.id),c=(C.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),M=b.slice(0,64),P=b.slice(64,96),I=u<=1?0:Math.min(1,Math.max(0,g/(u-1)));if(r==="VERTICAL_SCROLL"){let C=Math.max(0,document.documentElement.scrollHeight-o);I=C<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/C))}return{elementPath:d,elementId:m,textOffset:0,quotePrefix:"",quoteExact:M,quoteSuffix:P,chapterProgress:I}}function nt(){T=Ie();let{vw:t,vh:n}=F();Y("location",{anchor:T,progressInChapter:T.chapterProgress,pageHint:{index:g,pageCount:u,layoutVersion:f,viewportWidth:Math.round(t),viewportHeight:Math.round(n)}})}function dt(t){let{vw:n,vh:o}=F();if(g=j(t,u),r==="PROTO_A_JS_SCROLL"||r==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:g*n,top:0,behavior:"auto"});else if(r==="PROTO_B_CONTROLLED_LAYOUT")$t(g,S,o);else{let i=Math.max(0,document.documentElement.scrollHeight-o),a=g>=u-1?i:g*o;window.scrollTo({top:a,left:0,behavior:"auto"})}nt()}function Oe(t){if(!t||t==="root")return null;let n=V(),o=t.split("/").filter(Boolean);for(let i of o){let a=i.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!a)return null;let c=Number.parseInt(a[2],10),d=n.children[c];if(!d)return null;n=d}return n}function Ne(t){let n=(t.fragment?document.getElementById(t.fragment):null)||(t.elementId?document.getElementById(t.elementId):null)||(t.elementPath?Oe(t.elementPath):null);if(!n){if(typeof t.chapterProgress=="number")if(r==="VERTICAL_SCROLL"){let{vh:i}=F(),a=Math.max(0,document.documentElement.scrollHeight-i);window.scrollTo({top:Math.round(t.chapterProgress*a),left:0,behavior:"auto"}),nt()}else u>1&&dt(Math.round(t.chapterProgress*(u-1)));return}let{vw:o}=F();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let a=n.getBoundingClientRect().left+(window.scrollX||0),c=j(Math.floor(a/o),u);dt(c)}else if(r==="PROTO_B_CONTROLLED_LAYOUT"){let i=V();i.style.transform="";let a=i.getBoundingClientRect(),c=n.getBoundingClientRect().top-a.top,d=0;for(let m=0;m<S.length&&S[m]<=c+12;m++)d=m;dt(d)}else n.scrollIntoView({behavior:"auto",block:"start"})}function wt(t){try{let n=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!n||typeof n!="object"||ae(l,n.sessionId))return;switch(n.type){case"applyStyle":$=!!n.payload?.scrollToEnd,W=!1,Ot(n.payload||{}),et(n.payload?.targetPage,!1,$);break;case"measure":et(n.payload?.targetPage);break;case"goToPage":$=!1,dt(Number(n.payload?.index??0));break;case"goToEnd":{$=!0,W=!1;let{vh:o}=F(),i=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:i,left:0,behavior:"auto"}),g=Math.max(0,u-1),nt();break}case"goToAnchor":Ne(n.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),Y("selection",{active:!1,text:""});break}case"chapterEnter":{let o=V(),i=Math.max(120,Math.min(650,Number(n.payload?.durationMs??240))),a=n.payload?.forward===!1?"bfChapterEnterPrev":"bfChapterEnterNext";o.style.animation="none",o.offsetWidth,o.style.animation=`${a} ${i}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{Y("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",wt),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",wt):window.BookFlowBridge.onmessage=wt),document.addEventListener("click",t=>{let n=t.target;if(!n)return;let o=n.closest("[data-bf-ann]");if(o){let b=o.getAttribute("data-bf-ann");if(b){Y("annotationTapped",{id:b});return}}let i=n.closest("a[href]");if(!i)return;let a=i.getAttribute("href")||"";if(!a.startsWith("#"))return;let c=a.slice(1);if(!c)return;let d=(i.getAttribute("epub:type")||i.getAttribute("role")||"").toLowerCase(),m=(i.textContent||"").trim();if(d.includes("noteref")||d.includes("footnote")||/^(?:\[\d+\]|\d+|\*+)$/.test(m)||/(?:fn|note|footnote|endnote)/i.test(c)){let b=document.getElementById(c);if(b){t.preventDefault(),t.stopPropagation();let P=((b.closest("aside, li, p, div")||b).textContent||"").trim().slice(0,1200);Y("footnoteTapped",{href:a,label:m||"Footnote",inlineHtml:P})}}}),window.addEventListener("touchstart",()=>{W=!0,$=!1},{passive:!0});let ft=null;window.addEventListener("scroll",()=>{ft!==null&&window.clearTimeout(ft),ft=window.setTimeout(()=>{ft=null;let{vw:t,vh:n}=F();if(r==="PROTO_A_NATIVE_SCROLL"||r==="PROTO_A_JS_SCROLL"){let o=j(Math.round((window.scrollX||0)/t),u);o!==g&&(g=o,nt())}else if(r==="VERTICAL_SCROLL"){let o=j(Math.round((window.scrollY||0)/n),u);o!==g&&(g=o),nt()}},120)},{passive:!0});let ht=null;window.addEventListener("resize",()=>{ht!==null&&window.clearTimeout(ht),ht=window.setTimeout(()=>{ht=null,z=null;let{vw:t,vh:n}=F(),o=V(),i=r==="VERTICAL_SCROLL",a=i&&window.scrollY||0,c=i?Math.max(0,document.documentElement.scrollHeight-n):0,d=i&&a>0?Ht(o,t,n):null,m=d?d.getBoundingClientRect().top:void 0;if(J&&Ot(J),i&&a>0){let{vh:p}=F(),b=Math.max(0,document.documentElement.scrollHeight-p),M=d&&d.isConnected&&m!==void 0?d.getBoundingClientRect().top-m:void 0,P=le({oldScrollY:a,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:M});window.scrollTo({top:P,left:0,behavior:"auto"})}et(i?void 0:g,!0)},80)},{passive:!0});let Mt=null;document.addEventListener("selectionchange",()=>{Mt!==null&&window.clearTimeout(Mt),Mt=window.setTimeout(()=>{let t=window.getSelection(),n=t?t.toString().trim():"";if(!n||!t||t.rangeCount===0){Y("selection",{active:!1,text:""});return}let i=t.getRangeAt(0).getBoundingClientRect(),{vw:a,vh:c}=F(),d=ie(i,a,c);Y("selection",{active:!0,text:n.slice(0,1200),rect:d})},90)});function Wt(){V(),xe(),Y("ready",{schema:s})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",Wt,{once:!0}):Wt()})();})();
