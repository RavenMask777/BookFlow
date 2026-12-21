(()=>{function Vt(e){let a=Number.isFinite(e.viewportWidthPx)?e.viewportWidthPx:360,i=Math.max(120,Math.round(a*1e3)/1e3),l=Math.max(0,Math.floor(e.marginLeftPx)),u=Math.max(0,Math.floor(e.marginRightPx));if(e.twoColumnOnWide&&i>=700){let x=Math.max(16,l+u),m=Math.max(120,Math.round((i-l-u-x)/2*1e3)/1e3);return{columnsPerViewport:2,columnWidthPx:m,columnGapPx:x,contentMaxWidthPx:m}}let p=Math.max(120,Math.round((i-l-u)*1e3)/1e3);return{columnsPerViewport:1,columnWidthPx:p,columnGapPx:l+u,contentMaxWidthPx:p}}function qt(e){let a=Number.isFinite(e.condensePercent)?Number(e.condensePercent):100,i=Math.min(125,Math.max(75,Math.round(a/5)*5)),l=i/100,u=1/l,p=i!==100,x=e.columnWidthPx+e.marginLeftPx+e.marginRightPx,m=Number.isFinite(e.viewportWidthPx)&&Number(e.viewportWidthPx)>0?Number(e.viewportWidthPx):x,y=p?Math.round(e.columnWidthPx*u*1e3)/1e3:e.columnWidthPx,w=p?Math.round(e.columnGapPx*u*1e3)/1e3:e.columnGapPx,P=p?Math.round(m*u*1e3)/1e3:m,S=p&&l<1?`${(l*100).toFixed(4)}%`:"100%";return{active:p,condensePercent:i,scale:l,invScale:u,wrapperWidthPct:p?Math.round(100/l*1e4)/1e4:100,layoutContainerWidthPx:P,layoutPaddingLeftPx:p?Math.round(e.marginLeftPx*u*1e3)/1e3:e.marginLeftPx,layoutPaddingRightPx:p?Math.round(e.marginRightPx*u*1e3)/1e3:e.marginRightPx,layoutColumnWidthPx:y,layoutColumnGapPx:w,mediaMaxWidthCss:S}}function Gt(e,a,i){let l=Math.max(1,Number.isFinite(a)?a:1),u=Number.isFinite(i)&&i>0?i:1,p=Number.isFinite(e)?e:l;return Math.max(l,Math.ceil(p*u))}function Ut(e,a){let i=Math.max(1,a),u=(Math.max(i,e)-2)/i;return Math.max(1,Math.ceil(u))}function Yt(e,a){let i=Math.max(1,Math.floor(Number.isFinite(e)?e:1)),l=Math.max(1,Number.isFinite(a)?a:360);return Math.max(0,Math.round((i*l-1)*1e3)/1e3)}function Re(e,a){return!!(e&&!a)}function ae(e,a){if(!Number.isFinite(e))return 0;let i=Math.max(0,a-1);return Math.min(i,Math.max(0,Math.round(e)))}function Xt(e,a){return!e||!a?!0:e!==a}function ot(e,a,i){let l=Math.max(1,a),u=Math.max(1,i),p=P=>Number.isFinite(P)?Math.min(1,Math.max(0,P)):0,x=p(e.left/l),m=Math.max(x,p(e.right/l)),y=p(e.top/u),w=Math.max(y,p(e.bottom/u));return{left:x,top:y,right:m,bottom:w}}function rt(e){let a=Math.max(0,Number.isFinite(e.newMaxScroll)?e.newMaxScroll:0);if(a===0)return 0;let i=Math.max(0,Number.isFinite(e.oldScrollY)?e.oldScrollY:0);if(i===0)return 0;if(typeof e.anchorDeltaPx=="number"&&Number.isFinite(e.anchorDeltaPx)){let p=i+e.anchorDeltaPx;return Math.min(a,Math.max(0,Math.round(p)))}let l=Math.max(1,Number.isFinite(e.oldMaxScroll)?e.oldMaxScroll:1),u=Math.min(1,Math.max(0,i/l));return Math.min(a,Math.max(0,Math.round(u*a)))}function Kt(e){let a=Math.max(0,Number.isFinite(e.maxScrollY)?e.maxScrollY:0);if(a===0)return 0;let i=Number.isFinite(e.currentScrollY)?e.currentScrollY:0,l=Number.isFinite(e.elementTopPx)?e.elementTopPx:0,u=Number.isFinite(e.desiredTopPx)?e.desiredTopPx:0;return Math.min(a,Math.max(0,Math.round(i+(l-u))))}function Lo(e,a,i){if(a<4||i<4||e.length<a*i*4)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let l=0,u=0,p=0,x=0,m=0,y=Math.max(1,Math.floor(a/64)),w=Math.max(1,Math.floor(i/64)),P=Math.max(2,Math.floor(a*.04)),S=Math.max(2,Math.floor(i*.04));for(let W=0;W<i;W+=w)for(let U=0;U<a;U+=y){let Y=(W*a+U)*4,ie=e[Y],Z=e[Y+1],Q=e[Y+2];if(e[Y+3]<20)continue;let D=Math.max(ie,Z,Q),ee=Math.min(ie,Z,Q),v=D===0?0:(D-ee)/D,I=.2126*ie+.7152*Z+.0722*Q;m++,v>.22&&I>45&&I<225&&x++,(U<P||U>=a-P||W<S||W>=i-S)&&(l++,I>=218&&(v<=.16||D-ee<=16)?u++:I<=36&&(v<=.25||D-ee<=18)&&p++)}if(l===0||m===0)return{isTextLikeLightBg:!1,isTextLikeDarkBg:!1,borderWhiteRatio:0,borderDarkRatio:0};let k=u/l,R=p/l,C=x/m,T=k>=.78&&C<.35,q=R>=.78&&C<.35;return{isTextLikeLightBg:T,isTextLikeDarkBg:q,borderWhiteRatio:k,borderDarkRatio:R}}function ko(e){return e.isTextLikeLightBg}function Ro(e,a){let i=new Uint8ClampedArray(e.length);for(let l=0;l<e.length;l+=4){let u=e[l],p=e[l+1],x=e[l+2],m=e[l+3];if(m===0){i[l]=0,i[l+1]=0,i[l+2]=0,i[l+3]=0;continue}let y=Math.max(u,p,x),w=Math.min(u,p,x),P=y-w,S=.2126*u+.7152*p+.0722*x;if(a.sourceBgMode==="light"){let k=Math.max(255-u,255-p,255-x),R=m;if(a.transparentBg){if(k<=22&&P<=22)R=0;else if(k<85&&P<40){let C=(k-22)/63;R=Math.round(m*Math.min(1,Math.max(0,C)))}}if(a.targetDarkBg&&R>0)if(P<32){let C=Math.min(1,Math.max(0,(235-S)/215)),T=Math.round(135+C*106);u=T,p=T+2,x=Math.min(255,T+6)}else S<90&&(u=Math.min(255,Math.round(u*1.28+18)),p=Math.min(255,Math.round(p*1.28)),x=Math.min(255,Math.round(x*1.28)));i[l]=u,i[l+1]=p,i[l+2]=x,i[l+3]=R}else{let k=Math.max(u,p,x),R=m;if(a.transparentBg){if(k<=24&&P<=22)R=0;else if(k<80&&P<38){let C=(k-24)/56;R=Math.round(m*Math.min(1,Math.max(0,C)))}}if(!a.targetDarkBg&&R>0&&P<32){let C=Math.min(1,Math.max(0,(S-20)/215)),T=Math.round(110-C*88);u=T,p=T,x=T}i[l]=u,i[l+1]=p,i[l+2]=x,i[l+3]=R}}return i}var Ao=24,Jt=12*1024*1024,J=new Map,ge=0;function jt(e){if(e.startsWith("blob:")&&typeof URL<"u"&&typeof URL.revokeObjectURL=="function")try{URL.revokeObjectURL(e)}catch{}}function No(e,a){let i=J.get(e);if(i!==void 0&&(ge=Math.max(0,ge-i.length),i!==a&&jt(i),J.delete(e)),!(a.length>Jt)){for(;J.size>=Ao||ge+a.length>Jt&&J.size>0;){let l=J.keys().next().value;if(l===void 0)break;let u=J.get(l)||"";J.delete(l),jt(u),ge=Math.max(0,ge-u.length)}J.set(e,a),ge+=a.length}}function Fo(e){let a=2166136261;for(let i=0;i<e.length;i++)a^=e.charCodeAt(i),a=Math.imul(a,16777619);return(a>>>0).toString(36)}function Io(e,a){return`${a.isDarkTheme?"D":"L"}_${a.transparentImageBackground?"T":"0"}_${a.invertImageInDarkMode?"I":"0"}_${Fo(e)}_${e.length}`}function Zt(e){return e?/^data:image\/svg\+xml/i.test(e)||/\.svg(?:[?#].*)?$/i.test(e):!0}function Bo(e){return typeof e.toBlob=="function"&&typeof URL<"u"&&typeof URL.createObjectURL=="function"?new Promise(a=>{e.toBlob(i=>{a(i?URL.createObjectURL(i):e.toDataURL("image/png"))},"image/png")}):Promise.resolve(e.toDataURL("image/png"))}async function Oo(e,a){if(!e||!a.transparentImageBackground&&!(a.isDarkTheme&&a.invertImageInDarkMode))return{src:e,mode:"original"};if(Zt(e))return{src:e,mode:"original"};if(!a.transparentImageBackground)return{src:e,mode:a.isDarkTheme&&a.invertImageInDarkMode?"css-invert":"original"};let i=Io(e,a),l=J.get(i);if(l!==void 0)return J.delete(i),J.set(i,l),{src:l,mode:"transparent-text"};if(typeof document>"u"||typeof Image>"u")return{src:e,mode:"original"};try{let u=await new Promise((R,C)=>{let T=new Image;/^https?:/i.test(e)&&(T.crossOrigin="anonymous"),T.onload=()=>R(T),T.onerror=()=>C(new Error("Image load error")),T.src=e}),p=u.naturalWidth,x=u.naturalHeight;if(p<8||x<8||p>2400||x>2400||p*x>4e6)return{src:e,mode:"original"};let m=Math.min(p,64),y=Math.min(x,64),w=document.createElement("canvas");w.width=m,w.height=y;let P=w.getContext("2d",{willReadFrequently:!0});if(!P)return{src:e,mode:"original"};P.drawImage(u,0,0,m,y);let S=P.getImageData(0,0,m,y),k=Lo(S.data,m,y);if(ko(k)){let R=document.createElement("canvas");R.width=p,R.height=x;let C=R.getContext("2d",{willReadFrequently:!0});if(!C)return{src:e,mode:"original"};C.drawImage(u,0,0);let T=C.getImageData(0,0,p,x),q=Ro(T.data,{targetDarkBg:a.isDarkTheme,transparentBg:!0,sourceBgMode:"light"});T.data.set(q),C.putImageData(T,0,0);let W=await Bo(R);return No(i,W),{src:W,mode:"transparent-text"}}return a.isDarkTheme&&a.invertImageInDarkMode?{src:e,mode:"css-invert"}:{src:e,mode:"original"}}catch{return{src:e,mode:"original"}}}var Ae=0;function Qt(e,a,i){Ae+=1;let l=Ae,u=Array.from(e.querySelectorAll("img"));if(u.length===0)return;let p=a.transparentImageBackground||a.isDarkTheme&&a.invertImageInDarkMode,x=0;for(let m of u){if(m.hasAttribute("decoding")||(m.decoding="async"),m.getAttribute("data-bf-cover")==="true"||m.closest(".bf-cover-page")){m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let y=m.getAttribute("data-bf-orig-src")||m.getAttribute("src")||"";if(!y)continue;if(m.hasAttribute("data-bf-orig-src")||m.setAttribute("data-bf-orig-src",y),!p||Zt(y)){m.getAttribute("src")!==y&&m.setAttribute("src",y),m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed");continue}let w=m.dataset.bfResolvedUrl||m.currentSrc||m.src||y;w&&!w.startsWith("data:image/png")&&!w.startsWith("blob:")&&(m.dataset.bfResolvedUrl=w);let P=m.dataset.bfResolvedUrl||y;x+=1,Oo(P,a).then(S=>{l!==Ae||!e.contains(m)||(S.mode==="transparent-text"?(m.removeAttribute("data-bf-invert"),m.setAttribute("data-bf-processed","transparent"),m.setAttribute("src",S.src)):S.mode==="css-invert"?(m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y),m.setAttribute("data-bf-invert","true")):(m.removeAttribute("data-bf-invert"),m.removeAttribute("data-bf-processed"),m.getAttribute("src")!==y&&m.setAttribute("src",y)))}).finally(()=>{x-=1,x===0&&l===Ae&&i&&i()})}}function $o(e){return e.replace(/[.*+?^${}()|[\]\\]/g,"\\$&")}var _o=/[\p{L}\p{N}_]/u;function Ne(e){return!!e&&_o.test(e)}function en(e){return!Array.isArray(e)||e.length===0?[]:e.map((i,l)=>({rule:i,index:l})).filter(({rule:i})=>!!(i&&i.enabled!==!1&&i.originalTerm&&i.originalTerm.length>0)).sort((i,l)=>{let u=l.rule.originalTerm.length-i.rule.originalTerm.length;return u!==0?u:i.index-l.index}).map(({rule:i})=>({rule:i,wholeWord:i.wholeWord!==!1,startsWord:Ne(i.originalTerm[0]),endsWord:Ne(i.originalTerm[i.originalTerm.length-1]),regex:new RegExp($o(i.originalTerm),i.caseSensitive?"g":"gi")}))}function tn(e,a){if(!e||a.length===0)return[{text:e,ruleId:null,originalText:null}];let i=new Array(a.length);for(let p=0;p<a.length;p++)i[p]={start:-1,end:-1,matchedText:""};let l=[],u=0;for(;u<e.length;){let p=-1,x=-1,m=null,y="";for(let w=0;w<a.length;w++){let P=i[w];if(P.start===-2)continue;let S=a[w];if(P.start<u){S.regex.lastIndex=u;let k=S.regex.exec(e),R=!1;for(;k;){let C=k.index,T=C+k[0].length;if(S.wholeWord){let q=!S.startsWord||C===0||!Ne(e[C-1]),W=!S.endsWord||T>=e.length||!Ne(e[T]);if(!q||!W){S.regex.lastIndex=C+1,k=S.regex.exec(e);continue}}P.start=C,P.end=T,P.matchedText=k[0],R=!0;break}if(!R){P.start=-2;continue}}(p===-1||P.start<p||P.start===p&&P.end-P.start>x-p)&&(p=P.start,x=P.end,m=S.rule,y=P.matchedText)}if(m===null||p===-1){if(u===0)return[{text:e,ruleId:null,originalText:null}];l.push({text:e.slice(u),ruleId:null,originalText:null});break}p>u&&l.push({text:e.slice(u,p),ruleId:null,originalText:null}),l.push({text:m.replacementTerm??"",ruleId:m.id,originalText:y}),u=Math.max(x,p+1)}return l.length>0?l:[{text:e,ruleId:null,originalText:null}]}function st(e,a,i=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(e)?e:18)),p=Math.max(.7,Math.min(2,Number.isFinite(a)?a:1)),x=Math.max(.75,Math.min(1.35,Number.isFinite(i)?i:1)),m=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),y=Math.abs(x-m)>.03?x/m:1;return Math.round(u*p*y*10)/10}function nn(e,a){return e?`#bf-reader-content { text-shadow: ${a?"0 1px 1px rgba(0, 0, 0, 0.36)":"0 1px 1px rgba(0, 0, 0, 0.08)"}; }`:"#bf-reader-content, #bf-reader-content * { text-shadow: none !important; }"}function on(e){return e?"text-rendering: auto; font-kerning: normal; font-variant-ligatures: common-ligatures contextual; font-optical-sizing: auto;":"text-rendering: auto; font-kerning: normal; font-variant-ligatures: none; font-optical-sizing: auto;"}var Ho=[{pattern:/\broboto\b/i,weights:[400,500,700]},{pattern:/\batkinson\s+hyperlegible\b/i,weights:[400,700]},{pattern:/\bopendyslexic\b/i,weights:[400,700]}];function rn(e){if(!e)return null;let a=e.split(",")[0]?.trim().replace(/^['"]|['"]$/g,"")||"";for(let i of Ho)if(i.pattern.test(a))return i.weights;return null}function an(e,a){let i=Math.max(300,Math.min(800,Number.isFinite(e)?e:400));if(!a||a.length===0)return i;let l=a[0],u=Math.abs(i-l);for(let p=1;p<a.length;p++){let x=a[p],m=Math.abs(i-x);(m<u||m===u&&x<l)&&(l=x,u=m)}return l}function sn(e){if(!e)return!1;let a=/text-shadow\s*:\s*([^;!}]+)/gi,i=a.exec(e);for(;i;){let l=i[1].trim().toLowerCase();if(l&&l!=="none"&&l!=="initial"&&l!=="inherit"&&l!=="unset")return!0;i=a.exec(e)}return!1}function it(e){switch((e||"").trim().toLowerCase()){case"justify":return"justify";case"center":return"center";case"right":case"end":return"right";case"left":case"start":return"left";default:return"epub-default"}}var Wo=":not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)";function ln(e,a,i){if(i)return!1;let l=it(e),u=it(a);return l==="epub-default"?!0:u==="epub-default"?l==="left":l===u}function cn(e){return e?"":`
      html body #bf-reader-content p,
      html body #bf-reader-content li,
      html body #bf-reader-content dd,
      html body #bf-reader-content blockquote {
        font-family: var(--bf-font-family) !important;
      }`}function at(e){return e?String(e).replace(/\s*!important\s*$/i,"").replace(/<\/style/gi,"").replace(/[;{}<>]/g,"").trim():""}function Do(e){let a=String(e||"").replace(/\s+/g," ").trim();if(!a||/[{};<>]/.test(a)||a.startsWith("@"))return null;let i=a.toLowerCase();if(i==="html"||i===":root")return null;if(i==="body"||i==="html body")return"html body #bf-reader-content";if(a.includes("#bf-reader-content"))return a;let l=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(l){let[,x,m,y]=l;return y?`${x} ${m} #bf-reader-content ${y.trim()}`:`${x} ${m} #bf-reader-content`}let u=a.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(u){let[,x,m]=u;return m?`html ${x} #bf-reader-content ${m.trim()}`:`html ${x} #bf-reader-content`}let p=a.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);if(p){let[,x,m]=p;return m?`${x} body #bf-reader-content ${m.trim()}`:`${x} body #bf-reader-content`}return`html body #bf-reader-content ${a}`}function dn(e,a,i){if(!Array.isArray(e)||e.length===0)return"";let l=at(i),u=[],p=new Set;for(let w of e){if(!w||!Array.isArray(w.selectors)||w.selectors.length===0)continue;let P="";if(w.mode==="keep"){if(a||w.isBodyRole)continue;P=at(w.originalFontFamilyCss)}else w.mode==="body"?P=a?l:"var(--bf-font-family)":w.mode==="replace"&&(P=at(w.fontFamilyCss));if(!P)continue;let S=new Set,k=[];for(let R of w.selectors){let C=Do(R);C&&!S.has(C)&&(S.add(C),k.push(C),w.isBodyRole||p.add(C.toLowerCase()))}k.length!==0&&u.push({rule:w,scoped:k,targetValue:P})}let x=[],m=[];for(let w of u){let P=w.rule.isBodyRole?w.scoped.filter(k=>!p.has(k.toLowerCase())):w.scoped;if(P.length===0)continue;let S=`${P.join(`,
      `)} {
        font-family: ${w.targetValue} !important;
      }`;w.rule.isBodyRole?x.push(S):m.push(S)}let y=[...x,...m];return y.length===0?"":`
      ${y.join(`
      `)}`}function un(e){let a=e?"auto":"none",i=Wo;return`
      html body #bf-reader-content p${i},
      html body #bf-reader-content li${i},
      html body #bf-reader-content dd${i},
      html body #bf-reader-content blockquote${i},
      html body #bf-reader-content [data-bf-align-body="1"]${i} {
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
      }`}function ye(e){if(e.length===0)return 0;let a=[...e].sort((u,p)=>u.value-p.value),i=a.reduce((u,p)=>u+Math.max(1,p.weight),0),l=0;for(let u of a)if(l+=Math.max(1,u.weight),l>=i/2)return u.value;return a[a.length-1].value}function mn(e,a=1,i=!1){let l=Math.max(.5,Math.min(2,Number.isFinite(a)?a:1)),u=e.reduce((v,I)=>v+Math.max(0,I.chars),0);if(e.length===0||u<40)return{hasProse:!1,fontSizePx:18,fontWeight:400,fontItalic:!1,fontUnderline:!1,textShadow:i,lineHeight:1.7,paragraphSpacingEm:1.15,letterSpacingEm:0,textAlign:"epub-default",hyphenation:!1};let p=e.filter(v=>Number.isFinite(v.fontSizePx)&&v.fontSizePx>0).map(v=>({value:v.fontSizePx/l,weight:Math.max(1,v.chars)})),x=p.length>0?ye(p):18,m=Math.max(10,Math.min(36,Math.round(x))),y=e.filter(v=>Number.isFinite(v.fontWeight)&&v.fontWeight>0).map(v=>({value:v.fontWeight,weight:Math.max(1,v.chars)})),w=y.length>0?ye(y):400,P=Math.max(300,Math.min(800,Math.round(w/100)*100)),S=0,k=0,R=0,C={},T=[],q=[],W=[];for(let v of e){let I=Math.max(1,v.chars);v.isItalic&&(S+=I),v.isUnderline&&(k+=I),v.hyphenAuto&&(R+=I);let ce=it(v.textAlign);C[ce]=(C[ce]??0)+I;let de=Math.max(8,v.fontSizePx);v.lineHeightPx!==null&&Number.isFinite(v.lineHeightPx)&&v.lineHeightPx>0?T.push({value:v.lineHeightPx/de,weight:I}):T.push({value:1.5,weight:I}),Number.isFinite(v.marginBottomPx)&&v.marginBottomPx>=0&&q.push({value:v.marginBottomPx/de,weight:I}),Number.isFinite(v.letterSpacingPx)&&W.push({value:v.letterSpacingPx/de,weight:I})}let U=T.length>0?ye(T):1.7,Y=Math.max(1.1,Math.min(2.6,Math.round(U*20)/20)),ie=q.length>0?ye(q):1.15,Z=Math.max(0,Math.min(2.2,Math.round(ie*20)/20)),Q=W.length>0?ye(W):0,G=Math.max(-.04,Math.min(.24,Math.round(Q*100)/100)),D="epub-default",ee=0;for(let[v,I]of Object.entries(C))I>ee&&(D=v,ee=I);return{hasProse:!0,fontSizePx:m,fontWeight:P,fontItalic:S>u*.6,fontUnderline:k>u*.6,textShadow:i,lineHeight:Y,paragraphSpacingEm:Z,letterSpacingEm:G,textAlign:D,hyphenation:R>u*.5}}var lt=':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])',Ie=`:root #bf-page-frame #bf-reader-content div${lt}:not(:has(p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img))`,zo=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i,Vo=new Set(["p","li","dd","dt","td","blockquote","div"]);function fn(e,a,i=1,l=1){let u=Math.max(10,Math.min(36,Number.isFinite(a)?a:18)),p=st(u,1,i,l),x=Number.isFinite(e)?e:p;return Math.round((x-p)*10)/10}function Be(e,a,i=1,l=1,u=8,p=96){let x=Math.max(4,Math.min(120,Number.isFinite(e)?e:18)),m=Math.max(.75,Math.min(1.35,Number.isFinite(i)?i:1)),y=Math.max(.5,Math.min(2,Number.isFinite(l)?l:1)),w=Math.abs(m-y)>.03?m/y:1,P=Number.isFinite(a)?a:0,S=Math.max(u,Math.min(p,x*w+P));return Math.round(S*10)/10}function gn(e,a){let i=(e.tagName||"").toLowerCase();if(!Vo.has(i)||i==="div"&&!e.isLeafBlock||e.hasExplicitInlineFontSize||e.semanticHints&&zo.test(e.semanticHints))return!1;let l=Math.max(10,Math.min(36,Number.isFinite(a)?a:18));return!(e.origCssPx>=l+1.25||e.origCssPx<=l-1.25&&e.textLength<240)}function hn(e){return e?`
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
      }`:""}function pn(e,a,i){return`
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
        ${i?"text-decoration: underline !important;":""}
      }`}function bn(e,a){return e==="VERTICAL_SCROLL"?a?"bfChapterEnterVerticalNext":"bfChapterEnterVerticalPrev":a?"bfChapterEnterNext":"bfChapterEnterPrev"}function Fe(e){return(e||"").replace(/\s+/g," ").trim()}function xn(e){return(e||"").replace(/\r\n?/g,`
`).replace(/[ \t]+\n/g,`
`).trim()}function yn(e,a,i,l,u){let p=Fe(i);if(!p||!Array.isArray(e)||e.length===0)return null;let x=null,m=null;for(let y of e)if(!(!y||y.enabled===!1)&&!(l&&l.has(y.id))&&Fe(y.originalText)===p){if(y.elementPath&&y.elementPath!=="root"&&a&&y.elementPath===a)return y;!x&&typeof u=="number"&&typeof y.occurrenceIndex=="number"&&y.occurrenceIndex===u?x=y:!m&&typeof y.occurrenceIndex!="number"&&(m=y)}return x||m}var qo=/^(?:[\[(]?(?:\d{1,4}|[a-zA-Z])[\])]?|[*†‡§※]+)$/,Mn=/^(?:[↩↵⮐↶↑⤴▲▴←🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i,En=/(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i,Go=/(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;function wn(e,a,i,l,u){if((e||"").toLowerCase().includes("backlink"))return!0;let x=(a||"").trim();return x.length>0&&Mn.test(x)||i&&En.test(i)?!0:!!(l&&u)}function Pn(e,a,i){let l=(e||"").toLowerCase();if(l.includes("backlink"))return!1;let u=(a||"").trim();return u.length>0&&Mn.test(u)||i&&En.test(i)?!1:l.includes("noteref")||l.includes("footnote")||u.length>0&&u.length<=6&&qo.test(u)?!0:Go.test(i||"")}function Cn(e,a=""){let i=(e||"").trim();if(!i)return null;let l=i.indexOf("#");if(l<0)return null;let u=i.slice(l+1).trim();if(!u)return null;let p=i.slice(0,l).trim();if(!p)return u;if(/^[a-z][a-z0-9+.-]*:/i.test(p))return null;let x=w=>{try{return decodeURIComponent(w)}catch{return w}},m=x(p).replace(/\\/g,"/").replace(/^\.\//,""),y=x(a).replace(/\\/g,"/");if(!y)return null;if(y.toLowerCase().endsWith("/"+m.toLowerCase())||y.toLowerCase()===m.toLowerCase())return u;if(!m.includes("/")){let w=y.split("/").pop()||"";if(w&&w.toLowerCase()===m.toLowerCase())return u}return null}var Uo=new Set(["small","sup","sub","font"]);function Sn(e,a,i,l){let u=(e||"").toLowerCase();return!Uo.has(u)||l?!1:u==="sup"||u==="sub"?i>=60||a>=2&&i>=25:a>=3&&i>=80}(function(){if(typeof window>"u"||window.__bookflowRuntimeReady)return;window.__bookflowRuntimeReady=!0;let a=1,i=document.documentElement.getAttribute("data-bf-session")||document.querySelector('meta[name="bf-session-id"]')?.getAttribute("content")||"unknown",l="VERTICAL_SCROLL",u=0,p=0,x=0,m=1,y=null,w=null,P=null,S=null,k=null,R=null,C=null,T=null,q="",W=24,U=24,Y=24,ie=24,Z=1,Q=null,G=!1,D=!1,ee="",v=null,I=null,ce="",de="[]",ct="[]",dt="[]",ut="false:false",Oe="false:false:false",mt=!1,$e=!0,se=18,ft=null,gt=null,Me=new WeakMap,_e=[],Ee=new WeakMap,we=[];function z(){let t=window.visualViewport,s=!!(t&&Math.abs((t.scale||1)-1)<.01&&t.width>1&&t.height>1),o=(s?t.width:0)||window.innerWidth||document.documentElement.clientWidth||360,r=(s?t.height:0)||window.innerHeight||document.documentElement.clientHeight||640;return{vw:Math.max(1,o),vh:Math.max(1,r)}}function X(t,s){try{let o=JSON.stringify({schema:a,sessionId:i,type:t,payload:s});window.BookFlowBridge&&typeof window.BookFlowBridge.postMessage=="function"&&window.BookFlowBridge.postMessage(o)}catch{}}function He(){if(we.length>0)return;document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]').forEach(s=>{let o=s;o.tagName.toLowerCase()==="style"&&we.push({el:o,text:o.textContent||""})})}function ht(){try{let t=document.body||document.documentElement;if(!t)return 1;let s=document.createElement("span");s.setAttribute("style","font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;"),s.textContent="M",t.appendChild(s);let o=Number.parseFloat(window.getComputedStyle(s).fontSize||"100");t.removeChild(s);let r=Number.isFinite(o)&&o>0?o/100:1;return Math.max(.5,Math.min(2,r))}catch{return 1}}let Tn="h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font",vn=new Set(["h1","h2","h3","h4","h5","h6","p","div","li","dd","dt","td","th","blockquote","aside","figcaption","pre","label","caption","summary","legend"]),Ln=/(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;function kn(t,s){let o=[],r=t,n=0;for(;r&&r!==s&&n<3;){typeof r.className=="string"&&r.className&&o.push(r.className),r.id&&o.push(r.id);let c=r.getAttribute("role");c&&o.push(c);let d=r.getAttribute("epub:type");d&&o.push(d),r=r.parentElement,n+=1}return o.join(" ")}function Rn(){for(let t of _e)t.el.isConnected&&(t.origInlineFontSize?t.el.style.setProperty("font-size",t.origInlineFontSize,t.origInlinePriority||""):t.el.style.removeProperty("font-size"),t.el.removeAttribute("data-bf-fs-shifted"))}function An(t,s,o,r){let n=Math.max(.5,Math.min(2,Number.isFinite(s)?s:1)),c=[],d=new WeakMap,f=t.querySelectorAll(Tn),g=document.body&&window.getComputedStyle(document.body).textAlign||"";for(let b=0;b<f.length;b++){let h=f[b];if(h.hasAttribute("data-bf-glossary")||h.hasAttribute("data-bf-ann")||h.hasAttribute("data-bf-bionic")||h.hasAttribute("data-bf-firstword")||h.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style'))continue;let M=h.tagName.toLowerCase(),L=window.getComputedStyle(h),E=Number.parseFloat(L.fontSize||"");if(!Number.isFinite(E)||E<1)continue;let A=Math.round(E/n*100)/100,N=h.style.getPropertyValue("font-size"),B=h.style.getPropertyPriority("font-size"),F=!!N;if(vn.has(M)){let O=!h.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img");!h.closest("h1, h2, h3, h4, h5, h6, pre, code, .mono, .bx-terminal, .pl-mono, .chatlog")&&(M==="p"||M==="li"||M==="dd"||M==="blockquote"||M==="div"&&O)&&ln(L.textAlign,g,!1)?h.setAttribute("data-bf-align-body","1"):h.removeAttribute("data-bf-align-body");let $=(h.textContent||"").replace(/\s+/g," ").trim().length,_=kn(h,t),V=gn({tagName:M,origCssPx:A,textLength:$,hasExplicitInlineFontSize:F,semanticHints:_,isLeafBlock:O},o),j=!V&&A<o?8:9;d.set(h,A),c.push({el:h,tagName:M,origCssPx:A,origInlineFontSize:N,origInlinePriority:B,isUnifiedProse:V,minPx:j})}else{let O=o,$=h.parentElement;for(;$&&$!==t;){let ve=d.get($);if(ve!==void 0){O=ve;break}$=$.parentElement}let _=`${typeof h.className=="string"?h.className:""} ${h.id||""} ${h.getAttribute("role")||""} ${h.getAttribute("epub:type")||""}`,V=Ln.test(_),j=M==="small"||M==="sub"||M==="sup";if(!j&&!F&&!V&&Math.abs(A-O)<.75)continue;let oe=A<o||j?8:9;d.set(h,A),c.push({el:h,tagName:M,origCssPx:A,origInlineFontSize:N,origInlinePriority:B,isUnifiedProse:!1,minPx:oe})}}_e=c,ft=r}function Nn(t,s,o,r){let n=fn(t,se,s,o),c=r&&Math.abs(n)<.05;for(let d of _e){if(!d.el.isConnected)continue;if(c){if(d.isUnifiedProse&&Math.abs(d.origCssPx-se)>=.4){let b=Be(se,0,s,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else if(!d.isUnifiedProse&&$e&&(d.tagName==="p"||d.tagName==="li"||d.tagName==="dd"||d.tagName==="dt"||d.tagName==="td"||d.tagName==="blockquote"||d.tagName==="div")&&Math.abs(d.origCssPx-se)>=.5){let b=Be(d.origCssPx,0,s,o,d.minPx,96);d.el.style.setProperty("font-size",`${b}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}else d.el.hasAttribute("data-bf-fs-shifted")&&(d.origInlineFontSize?d.el.style.setProperty("font-size",d.origInlineFontSize,d.origInlinePriority||""):d.el.style.removeProperty("font-size"),d.el.removeAttribute("data-bf-fs-shifted"));continue}let f=d.isUnifiedProse?se:d.origCssPx,g=Be(f,n,s,o,d.minPx,96);d.el.style.setProperty("font-size",`${g}px`,"important"),d.el.setAttribute("data-bf-fs-shifted","1")}}function pt(t=!0,s=!0){let o=K();He();let r=ht(),n=we.some(b=>sn(b.text));if(!n){let b=o.querySelectorAll("p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li"),h=Math.min(40,b.length);for(let M=0;M<h;M++){let L=window.getComputedStyle(b[M]).textShadow;if(L&&L!=="none"){n=!0;break}}}let c=[],d=o.querySelectorAll("p, li, blockquote, dd");for(let b=0;b<d.length&&c.length<24;b++){let h=d[b];(h.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(h)}if(c.length<24){let b=o.querySelectorAll(`div${lt}`);for(let h=0;h<b.length&&c.length<24;h++){let M=b[h];if(M.querySelector("p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table"))continue;(M.textContent||"").replace(/\s+/g," ").trim().length>=16&&c.push(M)}}let f=c.map(b=>{let h=window.getComputedStyle(b),M=(b.textContent||"").replace(/\s+/g," ").trim().length,L=Number.parseFloat(h.fontSize||"18")||18,E=Number.parseInt(h.fontWeight||"400",10)||400,A=h.fontStyle==="italic"||h.fontStyle==="oblique",B=(h.textDecorationLine||h.textDecoration||"").toLowerCase().includes("underline"),F=Number.parseFloat(h.lineHeight||""),O=Number.isFinite(F)&&F>0?F:null,$=Number.parseFloat(h.marginBottom||"0")||0,_=Number.parseFloat(h.letterSpacing||"0"),V=Number.isFinite(_)?_:0,j=(h.hyphens||h.webkitHyphens||"").toLowerCase();return{chars:M,fontSizePx:L,fontWeight:E,isItalic:A,isUnderline:B,lineHeightPx:O,marginBottomPx:$,letterSpacingPx:V,textAlign:h.textAlign||"start",hyphenAuto:j==="auto"}}),g=mn(f,r,n);$e=g.hasProse,se=g.fontSizePx,An(o,r,se,s),t&&X("epubCss",{hasProse:g.hasProse,fontSizePx:g.fontSizePx,fontWeight:g.fontWeight,fontItalic:g.fontItalic,fontUnderline:g.fontUnderline,textShadow:g.textShadow,lineHeight:g.lineHeight,paragraphSpacingEm:g.paragraphSpacingEm,letterSpacingEm:g.letterSpacingEm,textAlign:g.textAlign,hyphenation:g.hyphenation,zoomScale:r})}function K(){if(S&&document.body.contains(S))return P=document.getElementById("bf-page-frame"),S;let t=document.getElementById("bf-reader-content");if(t)return S=t,t.classList.add("bookflow-reader-prose"),P=document.getElementById("bf-page-frame"),t;let s=document.createElement("div");s.id="bf-page-frame";let o=document.createElement("div");for(o.id="bf-reader-content",o.className="bookflow-reader-prose";document.body.firstChild;)o.appendChild(document.body.firstChild);return s.appendChild(o),document.body.appendChild(s),P=s,S=o,Fn(o),He(),o}function Fn(t){let s=t.querySelectorAll("p, li, dd, dt, blockquote"),o=[];for(let n=0;n<s.length;n++){let c=s[n];if(c.closest('aside, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], footer'))continue;let d=(c.textContent||"").replace(/\s+/g," ").trim().length;if(d<12||c.children.length!==1)continue;let f=c.children[0],g=f.tagName.toLowerCase();if(g!=="small"&&g!=="sup"&&g!=="sub"&&g!=="font")continue;let b=(f.textContent||"").replace(/\s+/g," ").trim().length;b<Math.floor(d*.92)||o.push({el:f,tag:g,len:b})}let r=0;for(;r<o.length;){let n=o[r].tag,c=r+1,d=o[r].len;for(;c<o.length&&o[c].tag===n;)o[c].len>d&&(d=o[c].len),c++;if(Sn(n,c-r,d,!1))for(let f=r;f<c;f++){let g=o[f].el,b=g.parentNode;if(b){for(;g.firstChild;)b.insertBefore(g.firstChild,g);b.removeChild(g)}}r=c}}function In(){if(k&&k.parentNode===document.body)return k;let t=document.getElementById("bf-end-spacer");if(t)return k=t,t;let s=document.createElement("div");return s.id="bf-end-spacer",s.setAttribute("aria-hidden","true"),s.setAttribute("style","position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;"),document.body.appendChild(s),k=s,s}function Bn(){if(y&&y.parentNode)return y;let t=document.createElement("style");return t.id="bf-runtime-style",(document.head||document.documentElement).appendChild(t),y=t,t}function On(){if(w&&w.parentNode)return w;let t=document.createElement("style");return t.id="bf-custom-fonts",(document.head||document.documentElement).appendChild(t),w=t,t}function te(t,s){let o=t.querySelectorAll(`span[${s}]`);o.length!==0&&(o.forEach(r=>{let n=r.parentNode;if(n){if(s==="data-bf-glossary"){let c=r.getAttribute("data-bf-orig");if(c!==null){n.replaceChild(document.createTextNode(c),r);return}}for(;r.firstChild;)n.insertBefore(r.firstChild,r);n.removeChild(r)}}),t.normalize())}function bt(t,s){let o=[],r=document.createTreeWalker(t,NodeFilter.SHOW_TEXT),n=r.nextNode();for(;n;){let c=n.parentElement;c&&n.nodeValue&&n.nodeValue.trim().length>0&&!c.closest(s)&&o.push(n),n=r.nextNode()}return o}function $n(t,s){if(te(t,"data-bf-glossary"),!s||s==="[]")return;let o=[];try{let c=JSON.parse(s);Array.isArray(c)&&(o=c)}catch{return}let r=en(o);if(r.length===0)return;let n=bt(t,"script, style, pre, code, [data-bf-glossary], [data-bf-ann]");for(let c of n){let d=c.nodeValue||"",f=tn(d,r);if(f.length===1&&f[0].ruleId===null)continue;let g=c.parentNode;if(!g)continue;let b=document.createDocumentFragment();for(let h of f)if(h.ruleId===null)h.text&&b.appendChild(document.createTextNode(h.text));else{let M=document.createElement("span");M.setAttribute("data-bf-glossary",h.ruleId),M.setAttribute("data-bf-orig",h.originalText??""),M.className="bf-glossary-term",M.textContent=h.text,b.appendChild(M)}g.replaceChild(b,c)}}let _n="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div",We="p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure";function Pe(t,s){let o=r=>{if(r.nodeType===Node.TEXT_NODE)return(r.nodeValue||"").replace(/\s+/g," ");if(r.nodeType!==Node.ELEMENT_NODE)return"";let n=r,c=n.tagName.toLowerCase();if(c==="script"||c==="style")return"";if(c==="br")return`
`;if(s&&n.hasAttribute("data-bf-glossary"))return n.getAttribute("data-bf-orig")??(n.textContent||"");let d="";for(let f=0;f<n.childNodes.length;f++)d+=o(n.childNodes[f]);return d};return o(t).split(`
`).map(r=>r.replace(/[ \t]+/g," ").trim()).join(`
`).trim()}function Hn(t){let s=[],o=t.querySelectorAll(_n);for(let r=0;r<o.length;r++){let n=o[r];n===t||n.closest("script, style, svg")||n.querySelector(We)||s.push(n)}return s}function Wn(t,s){let o=s;for(;o&&o!==t&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE){let r=o,n=r.tagName.toLowerCase();if((n==="p"||n==="blockquote"||n==="li"||n==="dd"||n==="dt"||/^h[1-6]$/.test(n))&&!r.querySelector(We)||n==="div"&&!r.querySelector(We))return r}o=o.parentNode}return null}function Dn(t){t.querySelectorAll("[data-bf-para-edit]").forEach(o=>{let r=o,n=Me.get(r);n&&(r.innerHTML=n.origHtml),r.removeAttribute("data-bf-para-edit"),r.classList.remove("bf-para-edited")})}function zn(t,s){if(Dn(t),!s||s==="[]")return;let o=[];try{let f=JSON.parse(s);Array.isArray(f)&&(o=f)}catch{return}let r=o.filter(f=>!!(f&&f.enabled!==!1&&f.originalText));if(r.length===0)return;let n=Hn(t),c=new Set,d=new Map;for(let f of n){let g=Me.get(f);if(!g){if(g={origHtml:f.innerHTML,origText:Pe(f,!0),elementPath:Ce(f)},!g.origText)continue;Me.set(f,g)}let b=Fe(g.origText),h=d.get(b)??0;d.set(b,h+1);let M=yn(r,g.elementPath,g.origText,c,h);if(!M)continue;c.add(M.id);let L=xn(M.editedText),E=document.createDocumentFragment();L.split(`
`).forEach((N,B)=>{B>0&&E.appendChild(document.createElement("br")),N.length>0&&E.appendChild(document.createTextNode(N))}),f.textContent="",f.appendChild(E),f.setAttribute("data-bf-para-edit",M.id),f.classList.add("bf-para-edited")}}function Vn(t,s){let o=t.replace("#","");if(o.length!==6)return`rgba(250, 204, 21, ${s})`;let r=parseInt(o.slice(0,2),16),n=parseInt(o.slice(2,4),16),c=parseInt(o.slice(4,6),16);return`rgba(${r}, ${n}, ${c}, ${s})`}function qn(t,s){if(te(t,"data-bf-ann"),!s||s==="[]")return;let o=[];try{let n=JSON.parse(s);Array.isArray(n)&&(o=n)}catch{return}if(o.length===0)return;let r=bt(t,"script, style, [data-bf-ann]");if(r.length!==0)for(let n of o){let c=(n.quoteExact||"").trim();if(c)for(let d=0;d<r.length;d++){let f=r[d],g=f.nodeValue||"",b=g.indexOf(c);if(b===-1)continue;let h=f.parentNode;if(!h)break;let M=document.createDocumentFragment(),L=b>0?document.createTextNode(g.slice(0,b)):null;L&&M.appendChild(L);let E=document.createElement("span");E.setAttribute("data-bf-ann",n.id),E.className=`bf-ann bf-ann-${n.style||"fill"}`,n.style==="underline"?(E.style.borderBottom=`2px solid ${n.colorHex||"#F59E0B"}`,E.style.paddingBottom="1px"):n.style==="strike"?(E.style.textDecoration="line-through",E.style.textDecorationColor=n.colorHex||"#F59E0B",E.style.textDecorationThickness="2px"):n.style==="wavy"?(E.style.textDecoration="underline wavy",E.style.textDecorationColor=n.colorHex||"#F59E0B"):(E.style.backgroundColor=Vn(n.colorHex||"#FACC15",.34),E.style.borderRadius="3px",E.style.padding="0 1px"),n.note&&n.note.trim().length>0&&E.setAttribute("data-bf-has-note","1"),E.textContent=g.slice(b,b+c.length),M.appendChild(E);let A=b+c.length<g.length?document.createTextNode(g.slice(b+c.length)):null;A&&M.appendChild(A),h.replaceChild(M,f);let N=[];L&&L.nodeValue&&L.nodeValue.trim().length>0&&N.push(L),A&&A.nodeValue&&A.nodeValue.trim().length>0&&N.push(A),r.splice(d,1,...N);break}}}function Gn(t,s,o){if(te(t,"data-bf-bionic"),te(t,"data-bf-firstword"),!s&&!o)return;t.querySelectorAll("p, li, blockquote, dd, td").forEach(n=>{let c=document.createTreeWalker(n,NodeFilter.SHOW_TEXT),d=[],f=c.nextNode();for(;f;){let b=f.parentElement;b&&f.nodeValue&&f.nodeValue.trim()&&!b.closest('pre, code, script, style, a[role="doc-noteref"]')&&d.push(f),f=c.nextNode()}let g=!1;for(let b of d){let h=b.nodeValue||"",M=b.parentNode;if(!M)continue;let L=h.split(/(\s+)/),E=document.createDocumentFragment(),A=!1;for(let N of L){if(!N||/^\s+$/.test(N)){E.appendChild(document.createTextNode(N));continue}let B=N.match(/^([("'“‘\[]*)([A-Za-z\u00C0-\u024F]{2,})(.*)$/);if(!g&&o&&/[A-Za-z0-9\u00C0-\u024F]/.test(N)){g=!0,A=!0;let F=document.createElement("span");F.setAttribute("data-bf-firstword","1"),F.style.fontWeight="700",F.style.color="var(--bf-link)",F.textContent=N,E.appendChild(F);continue}if(s&&B){A=!0;let F=B[1],O=B[2],$=B[3],_=O.length<=3?1:Math.ceil(O.length*.48);F&&E.appendChild(document.createTextNode(F));let V=document.createElement("span");V.setAttribute("data-bf-bionic","1"),V.style.fontWeight="700",V.textContent=O.slice(0,_),E.appendChild(V),E.appendChild(document.createTextNode(O.slice(_)+$));continue}E.appendChild(document.createTextNode(N))}A&&M.replaceChild(E,b)}})}function Un(t){He();for(let o of we)o.el.textContent=t?o.text:"";document.querySelectorAll('link[rel="stylesheet"]').forEach(o=>{o.disabled=!t})}function Yn(t,s,o){t.querySelectorAll("[style]").forEach(n=>{let c=n;if(c.hasAttribute("data-bf-ann")||c.hasAttribute("data-bf-bionic")||c.hasAttribute("data-bf-firstword"))return;if(o)c.style.removeProperty("color"),c.style.removeProperty("background-color");else if(s){let f=(c.style.color||"").trim().toLowerCase();(f==="black"||f==="#000"||f==="#000000"||f.startsWith("rgb(0,"))&&c.style.removeProperty("color")}let d=(c.style.fontSize||"").trim().toLowerCase();(d==="0"||d==="0px"||d==="0pt"||d==="0em")&&c.style.removeProperty("font-size"),(c.style.position==="fixed"||c.style.position==="absolute")&&(c.style.position="static")})}function Xn(t,s){t.querySelectorAll("p[style], div[style], li[style], dd[style], dt[style], blockquote[style], span[style], em[style], strong[style], i[style], b[style], u[style], s[style], a[style], font[style]").forEach(r=>{let n=r;if(!(n.hasAttribute("data-bf-ann")||n.hasAttribute("data-bf-bionic")||n.hasAttribute("data-bf-firstword"))&&!n.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], pre, code'))if(s){let c=Ee.get(n);c&&(c.margin?n.style.setProperty("margin",c.margin):(c.marginTop&&n.style.setProperty("margin-top",c.marginTop),c.marginBottom&&n.style.setProperty("margin-bottom",c.marginBottom)),c.lineHeight&&n.style.setProperty("line-height",c.lineHeight),Ee.delete(n))}else{if(Ee.has(n)||Ee.set(n,{lineHeight:n.style.getPropertyValue("line-height"),marginTop:n.style.getPropertyValue("margin-top"),marginBottom:n.style.getPropertyValue("margin-bottom"),marginLeft:n.style.getPropertyValue("margin-left"),marginRight:n.style.getPropertyValue("margin-right"),margin:n.style.getPropertyValue("margin")}),n.style.removeProperty("line-height"),n.style.getPropertyValue("margin")){let c=n.style.getPropertyValue("margin-left"),d=n.style.getPropertyValue("margin-right");n.style.removeProperty("margin"),c&&n.style.setProperty("margin-left",c),d&&n.style.setProperty("margin-right",d)}n.style.removeProperty("margin-top"),n.style.removeProperty("margin-bottom")}})}function xt(t){let s={...t};delete s.targetPage,delete s.scrollToEnd,Q=s,p+=1;let o=l;t.mode&&(l=t.mode==="PROTO_B_CONTROLLED_LAYOUT"?"PROTO_A_NATIVE_SCROLL":t.mode);let r=document.documentElement,n=K(),c=Bn(),d=On(),f=t.customFontsCss||"";f!==ee&&(d.textContent=f,ee=f);let g=!!(t.usePublisherStyles??!0);v!==g&&(Un(g),v=g,I=null),ft!==g&&(Rn(),c.textContent="",I=null,pt(!1,g));let{vw:b,vh:h}=z(),M=Math.max(4,Number(t.marginHorizontalPx??24)),L=Math.max(4,Number(t.marginVerticalPx??24)),E=Math.max(4,Number(t.marginLeftPx??M)),A=Math.max(4,Number(t.marginRightPx??M)),N=Math.max(4,Number(t.marginTopPx??L)),B=Math.max(4,Number(t.marginBottomPx??L));W=Math.round((N+B)/2),U=E,Y=N,ie=B;let F=Math.max(10,Math.min(36,Number(t.fontSizePx??18))),O=Math.max(.7,Math.min(2,Number(t.fontScale??1))),$=Math.max(.75,Math.min(1.35,Number(t.systemFontScale??1))),_=I??(I=ht()),V=st(F,O,$,_),j=t.fontFamilyCss||"'Literata', 'Noto Serif', Georgia, serif",oe=!!t.isEpubDefault,ve=Math.max(300,Math.min(800,Number(t.fontWeight??400))),no=oe?null:rn(j),wt=an(ve,no),Ye=!!(t.fontItalic??!1),Pt=!!(t.fontUnderline??!1),oo=!!(t.textShadow??!1),ro=!!(t.fontSmoothing??!0),ao=Math.max(1,Math.min(3,Number(t.lineHeight??1.7))),io=Math.max(0,Math.min(3,Number(t.paragraphSpacingEm??1.15))),so=Math.max(-.05,Math.min(.5,Number(t.letterSpacingEm??0))),lo=Number(t.condensePercent??100),Ct=t.textAlign||"epub-default",St=Ct!=="epub-default",pe=!!(t.preservePublisherTypography??(oe&&g)),co=t.backgroundColor||"#F7F3EA",uo=t.textColor||"#231F1A",mo=t.linkColor||"#1D4ED8",me=!!(t.isDarkTheme??!1),Xe=!!(t.overridePublisherColors??!0),fo=!!(t.hyphenation??!1),Tt=typeof t.indentFirstLineEm=="number"&&Number.isFinite(t.indentFirstLineEm)?Math.max(0,Math.min(3,t.indentFirstLineEm)):t.indentFirstLine?1.5:0,go=!!(t.trimBlankLines??!1),ho=!!(t.twoColumnOnWide??!1),Ke=!!(t.invertImageInDarkMode??!1),Je=!!(t.transparentImageBackground??!1),po=!!(t.hasBackgroundTexture??!1),vt=Vt({viewportWidthPx:b,marginLeftPx:E,marginRightPx:A,twoColumnOnWide:ho});r.style.setProperty("--bf-bg",co),r.style.setProperty("--bf-fg",uo),r.style.setProperty("--bf-link",mo),r.style.setProperty("--bf-font-family",j),r.style.setProperty("--bf-font-size",`${V}px`),r.style.setProperty("--bf-font-weight",String(wt)),r.style.setProperty("--bf-line-height",String(ao)),r.style.setProperty("--bf-para-gap",`${io}em`),r.style.setProperty("--bf-letter-spacing",`${so}em`),r.style.setProperty("--bf-margin-h",`${M}px`),r.style.setProperty("--bf-margin-v",`${L}px`),r.style.setProperty("--bf-text-align",St?Ct:"start");let Le=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",H=qt({condensePercent:lo,viewportWidthPx:b,marginLeftPx:E,marginRightPx:A,columnWidthPx:vt.columnWidthPx,columnGapPx:vt.columnGapPx,isColumnPaged:Le});Z=H.scale;let Lt=H.active?`transform: scaleX(${H.scale.toFixed(4)}) !important; transform-origin: left top !important;`:"",bo=H.active?`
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
      }`:"";n.style.transform="",P&&(P.style.height=""),q="";let xo=Xe?`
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
        height: ${h}px !important;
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
        height: ${h}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${h}px !important;
        padding: ${N}px ${H.layoutPaddingRightPx}px ${B}px ${H.layoutPaddingLeftPx}px !important;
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
        padding: ${N}px ${H.layoutPaddingRightPx}px ${B}px ${H.layoutPaddingLeftPx}px !important;
        overflow-x: hidden;
        ${Lt}
      }`,yo=Math.max(160,Math.floor(h)-N-B-24),je=Le?`${H.layoutColumnWidthPx}px`:"100%",Rt=po?"background-color: transparent !important;":"background-color: var(--bf-bg) !important;",be=oe?"":"font-family: var(--bf-font-family) !important;",At=cn(oe),ke="";if(t.fontRoleOverridesJson&&t.fontRoleOverridesJson!=="[]")try{let re=JSON.parse(t.fontRoleOverridesJson);if(Array.isArray(re)){let fe=typeof re[0]?.bodyFontFamilyCss=="string"?re[0].bodyFontFamilyCss:"";ke=dn(re,oe,fe)}}catch{ke=""}let Nt=St?'#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }':"",Ft=un(fo),Mo=Ye?"font-style: italic !important;":"font-style: normal !important;",It=Ye?"font-style: italic !important;":"",Bt=Pt?"text-decoration: underline !important;":"text-decoration: none;",Ot=nn(oo,me),xe=on(ro),Eo=Tt>0?`#bf-reader-content p { text-indent: ${Number(Tt.toFixed(2))}em !important; }`:"",wo=go?"#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none !important; }":"",Po=Math.abs($-_)>.03?`font-size: ${($/_*100).toFixed(2)}%;`:"",Co=hn($e),So=pn(be,It,Pt),To=pe?`
      html {
        ${Po}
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
      ${Co}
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
      ${So}
      ${At}
      ${Nt}
      ${Ft}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${g?"":be}
        ${It}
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
      ${Ot}
      ${ke}
      `;c.textContent=`
      *, *::before, *::after { box-sizing: border-box; }
      ${To}
      ${Eo}
      ${wo}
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
        max-height: ${yo}px !important;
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
      ${bo}
      ${xo}
    `;let $t=`${me}:${Xe}`;$t!==ce&&(Yn(n,me,Xe),ce=$t),gt!==pe&&(Xn(n,pe),gt=pe),Nn(V,$,_,pe);let Ze=t.paragraphEditsJson||"[]",Qe=t.glossaryJson||"[]",et=t.annotationsJson||"[]",_t=`${!!t.bionicReading}:${!!t.highlightFirstWord}`,Ht=Ze!==ct;Ht&&(te(n,"data-bf-bionic"),te(n,"data-bf-firstword"),te(n,"data-bf-ann"),te(n,"data-bf-glossary"),zn(n,Ze),ct=Ze);let Wt=Ht||Qe!==de,Dt=Wt||et!==dt,vo=Dt||_t!==ut;Wt&&($n(n,Qe),de=Qe),Dt&&(qn(n,et),dt=et),vo&&(Gn(n,!!t.bionicReading,!!t.highlightFirstWord),ut=_t);let tt=`${me}:${Je}:${Ke}`,zt=Je||me&&Ke;if(tt!==Oe&&(zt||mt)){Oe=tt,mt=zt;let re=p;Qt(n,{transparentImageBackground:Je,invertImageInDarkMode:Ke,isDarkTheme:me},()=>{if(re!==p)return;let fe=Re(G,D);ue(fe?Number.MAX_SAFE_INTEGER:x,!1,fe)})}else Oe=tt;!Le&&!t.scrollToEnd&&(o!==l||t.targetPage===0)&&window.scrollTo(0,0);let nt=document.fonts;if(!oe&&nt&&typeof nt.load=="function"){let re=j.split(",")[0]?.trim()||"Literata",fe=Ye?"italic ":"";nt.load(`${fe}${wt} ${V}px ${re}`).catch(()=>{})}Kn(p),Jn(n,p)}function Kn(t){let s=document.fonts;!s||!s.ready||s.status==="loaded"||s.ready.then(()=>{if(t!==p)return;let o=Re(G,D);ue(o?Number.MAX_SAFE_INTEGER:x,!o,o),X("fontsSettled",{epoch:t})}).catch(()=>{})}function Jn(t,s){t.querySelectorAll("img").forEach(r=>{let n=r;if(n.hasAttribute("decoding")||(n.decoding="async"),n.complete||n.dataset.bfLoadBound==="1")return;n.dataset.bfLoadBound="1";let c=()=>{if(s!==p)return;let d=Re(G,D);ue(d?Number.MAX_SAFE_INTEGER:x,!1,d)};n.addEventListener("load",c,{once:!0}),n.addEventListener("error",c,{once:!0})})}function ue(t,s=!1,o=!1,r){let n=performance.now(),{vw:c,vh:d}=z(),f=K(),g=In();g.style.display="none";let b=1,h=0,M=[],L=!1;if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let F=Z!==1?Gt(f.scrollWidth,c,Z):Math.max(c,document.documentElement.scrollWidth,f.scrollWidth);b=Ut(F,c),M=[];let O=o?Math.max(0,b-1):t??x;if(t===void 0&&!o&&r&&r.isConnected){let $=qe(r),_=Math.max(0,$.left+(window.scrollX||0));O=Math.floor((_+2)/c)}h=ae(O,b),g.style.display="block",g.style.left=`${Yt(b,c)}px`,window.scrollTo({left:h*c,top:0,behavior:"auto"})}else{let F=Math.max(d,document.documentElement.scrollHeight,f.scrollHeight);if(M=[],b=Math.max(1,Math.ceil(F/d)),o){let O=Math.max(0,F-d);window.scrollTo({top:O,left:0,behavior:"auto"}),h=Math.max(0,b-1)}else if(typeof t=="number"&&t>0){let O=ae(t,b),$=Math.max(0,F-d),_=O>=b-1?$:O*d;window.scrollTo({top:_,left:0,behavior:"auto"}),h=O}else h=ae(Math.round((window.scrollY||0)/d),b)}let E=`${l}:${b}:${Math.round(c*100)}x${Math.round(d*100)}:${M.length}:${M[M.length-1]??0}`;if(s&&E===q&&!o)return;q=E,u+=1,m=b,x=h;let A=Math.round((performance.now()-n)*100)/100,N=f.querySelector("p")||f,B=window.getComputedStyle(N);X("layout",{mode:l,layoutVersion:u,pageCount:m,currentPage:x,viewportWidth:Math.round(c),viewportHeight:Math.round(d),scrollWidth:document.documentElement.scrollWidth,scrollHeight:document.documentElement.scrollHeight,pageBreaksY:M,measureMs:A,layoutCacheHit:L,computedSample:{fontSizePx:Number.parseFloat(B.fontSize||"18")||18,lineHeightPx:Number.parseFloat(B.lineHeight||"27")||27,fontWeight:Number.parseInt(B.fontWeight||"400",10)||400}}),ne()}function Ce(t){let s=[],o=t,r=K();for(;o&&o!==r&&o!==document.body&&o!==document.documentElement;){if(o.nodeType===Node.ELEMENT_NODE&&o.parentNode){let n=o,c=n.parentNode.children,d=0;for(let f=0;f<c.length;f++)if(c[f]===n){d=f;break}s.unshift(`${n.tagName.toLowerCase()}[${d}]`)}o=o.parentNode}return s.join("/")||"root"}let jn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img",Zn="p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure";function De(t,s,o){let r=t.querySelectorAll(jn),n=l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL",c=Math.max(4,Math.min(o*.4,Y+4)),d=Math.max(4,Math.min(s*.4,U+4));for(let f=0;f<r.length;f++){let g=r[f],b=g.tagName.toLowerCase();if((b==="blockquote"||b==="li")&&g.querySelector(Zn))continue;let h=g.getBoundingClientRect();if(!(h.width<=0||h.height<=0)){if(n){if(h.right>d&&h.left<s-4&&h.bottom>0&&h.top<o)return g}else if(h.bottom>c&&h.top<o-4)return g}}return null}function Qn(){let t=K(),{vw:s,vh:o}=z(),r=Math.min(s-24,Math.max(48,U+16)),n=Math.min(o-24,Y+28),c="",d="root",f,g=De(t,s,o);if(g)d=Ce(g),g.id&&(f=g.id),c=(g.textContent||"").trim();else{let E=document.elementFromPoint(r,n);E&&E!==t&&t.contains(E)&&(d=Ce(E),E.id&&(f=E.id),c=(E.textContent||"").trim())}let b=c.replace(/\s+/g," ").trim(),h=b.slice(0,64),M=b.slice(64,96),L=m<=1?0:Math.min(1,Math.max(0,x/(m-1)));if(l==="VERTICAL_SCROLL"){let E=Math.max(0,document.documentElement.scrollHeight-o);L=E<=0?0:Math.min(1,Math.max(0,(window.scrollY||0)/E))}return{elementPath:d,elementId:f,textOffset:0,quotePrefix:"",quoteExact:h,quoteSuffix:M,chapterProgress:L}}function ne(){R=Qn();let{vw:t,vh:s}=z();X("location",{anchor:R,progressInChapter:R.chapterProgress,pageHint:{index:x,pageCount:m,layoutVersion:u,viewportWidth:Math.round(t),viewportHeight:Math.round(s)}})}function ze(t){let{vw:s,vh:o}=z();if(x=ae(t,m),l==="PROTO_A_JS_SCROLL"||l==="PROTO_A_NATIVE_SCROLL")window.scrollTo({left:x*s,top:0,behavior:"auto"});else{let r=Math.max(0,document.documentElement.scrollHeight-o),n=x>=m-1?r:x*o;window.scrollTo({top:n,left:0,behavior:"auto"})}ne()}function eo(t){if(!t||t==="root")return null;let s=K(),o=t.split("/").filter(Boolean);for(let r of o){let n=r.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);if(!n)return null;let c=Number.parseInt(n[2],10),d=s.children[c];if(!d)return null;s=d}return s}function Ve(t){let s=(t||"").trim();if(!s)return null;let o=document.getElementById(s);if(o)return o;let r=s;try{r=decodeURIComponent(s)}catch{r=s}if(r!==s){let f=document.getElementById(r);if(f)return f}let n=document.getElementsByName(s)[0]||(r!==s?document.getElementsByName(r)[0]:void 0);if(n)return n;let c=r.toLowerCase(),d=document.querySelectorAll("[id], a[name]");for(let f=0;f<d.length;f++){let g=d[f],b=g.getAttribute("id");if(b&&b.toLowerCase()===c)return g;let h=g.getAttribute("name");if(h&&h.toLowerCase()===c)return g}return null}function qe(t){let s=t.getBoundingClientRect();if(s.width>0||s.height>0)return s;let o=t.getClientRects()[0];if(o&&(o.width>0||o.height>0))return o;let r=t.parentElement;for(;r&&r!==document.body;){let n=r.getBoundingClientRect();if(n.width>0||n.height>0)return n;r=r.parentElement}return s}function he(t,s="center",o){let{vw:r,vh:n}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let c=qe(t),d=Math.max(0,c.left+(window.scrollX||0)),f=ae(Math.floor((d+2)/r),m);ze(f)}else if(s==="start"){let c=Math.max(0,document.documentElement.scrollHeight-n),d=qe(t).top,f=typeof o=="number"&&Number.isFinite(o)?o:Math.max(0,Y),g=Kt({currentScrollY:window.scrollY||0,elementTopPx:d,desiredTopPx:f,maxScrollY:c});window.scrollTo({top:g,left:0,behavior:"auto"}),ne()}else t.scrollIntoView({behavior:"auto",block:"center"}),ne()}function to(t){let s=t.align==="start"?"start":"center",o=(t.fragment?Ve(t.fragment):null)||(t.elementId?Ve(t.elementId):null)||(t.elementPath?eo(t.elementPath):null);if(!o){if(C=null,T=null,typeof t.chapterProgress=="number")if(l==="VERTICAL_SCROLL"){let{vh:n}=z(),c=Math.max(0,document.documentElement.scrollHeight-n);window.scrollTo({top:Math.round(t.chapterProgress*c),left:0,behavior:"auto"}),ne()}else m>1&&ze(Math.round(t.chapterProgress*(m-1)));return}let r=s==="start"&&C&&C===o&&typeof T=="number"&&Number.isFinite(T)?T:void 0;C=null,T=null,he(o,s,r)}function Ge(t){try{let s=typeof t.data=="string"?JSON.parse(t.data):t.data;if(!s||typeof s!="object"||Xt(i,s.sessionId))return;switch(s.type){case"applyStyle":{G=!!s.payload?.scrollToEnd,D=!1;let o=s.payload?.targetPage==null&&!G,{vw:r,vh:n}=z(),c=K(),d=l==="VERTICAL_SCROLL",f=d&&window.scrollY||0,g=d?Math.max(0,document.documentElement.scrollHeight-n):0,b=o?De(c,r,n):null,h=b&&d&&f>0?b.getBoundingClientRect().top:void 0;xt(s.payload||{});let M=l==="VERTICAL_SCROLL";if(o&&b&&b.isConnected&&M&&d&&f>0){let{vh:L}=z(),E=Math.max(0,document.documentElement.scrollHeight-L),A=h!==void 0?b.getBoundingClientRect().top-h:void 0,N=rt({oldScrollY:f,oldMaxScroll:g,newMaxScroll:E,anchorDeltaPx:A});window.scrollTo({top:N,left:0,behavior:"auto"}),C=b,T=h??null}else o&&b&&b.isConnected?(C=b,T=null):(C=null,T=null);ue(s.payload?.targetPage,!1,G,o?b:null);break}case"measure":ue(s.payload?.targetPage);break;case"goToPage":G=!1,ze(Number(s.payload?.index??0));break;case"goToEnd":{G=!0,D=!1;let{vh:o}=z(),r=Math.max(0,document.documentElement.scrollHeight-o);window.scrollTo({top:r,left:0,behavior:"auto"}),x=Math.max(0,m-1),ne();break}case"goToAnchor":to(s.payload||{});break;case"clearSelection":{window.getSelection()?.removeAllRanges(),X("selection",{active:!1,text:""});break}case"chapterEnter":{let o=K(),r=Math.max(150,Math.min(1200,Number(s.payload?.durationMs??320))),n=bn(l,s.payload?.forward!==!1);o.style.animation="none",o.offsetWidth,o.style.animation=`${n} ${r}ms cubic-bezier(0.22, 1, 0.36, 1)`;break}default:break}}catch{X("error",{code:"BRIDGE_PARSE_ERROR"})}}window.addEventListener("message",Ge),window.BookFlowBridge&&(typeof window.BookFlowBridge.addEventListener=="function"?window.BookFlowBridge.addEventListener("message",Ge):window.BookFlowBridge.onmessage=Ge);let yt='aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes',le=null;document.addEventListener("click",t=>{let s=t.target;if(!s)return;let o=s.closest("[data-bf-ann]");if(o){let E=o.getAttribute("data-bf-ann");if(E){X("annotationTapped",{id:E});return}}let r=s.closest("a[href]");if(!r)return;let n=r.getAttribute("href")||"",c=Cn(n,window.location.pathname||"");if(!c)return;let d=`${r.getAttribute("epub:type")||""} ${r.getAttribute("role")||""}`,f=(r.textContent||"").trim(),g=Ve(c),b=!!r.closest(yt),h=!!(g&&!g.closest(yt));if(wn(d,f,c,b,h)){t.preventDefault(),t.stopPropagation(),g?he(g):le&&le.isConnected&&he(le);return}if(Pn(d,f,c)&&g&&!b){t.preventDefault(),t.stopPropagation(),le=r;let E=g.closest("aside, li, p, div")||g,A=Pe(E,!1).slice(0,1600)||(E.textContent||"").trim().slice(0,1600),{vw:N,vh:B}=z(),F=ot(r.getBoundingClientRect(),N,B);X("footnoteTapped",{href:n,label:f||"Footnote",inlineHtml:A,bounds:F});return}g?(t.preventDefault(),t.stopPropagation(),he(g)):b&&le&&le.isConnected&&(t.preventDefault(),t.stopPropagation(),he(le))}),window.addEventListener("touchstart",()=>{D=!0,G=!1,C=null,T=null},{passive:!0});let Se=null,Mt=-1;window.addEventListener("scroll",()=>{Se!==null&&window.clearTimeout(Se);let t=l==="VERTICAL_SCROLL"?200:120;Se=window.setTimeout(()=>{Se=null;let{vw:s,vh:o}=z();if(l==="PROTO_A_NATIVE_SCROLL"||l==="PROTO_A_JS_SCROLL"){let r=ae(Math.round((window.scrollX||0)/s),m),n=r*s;Math.abs((window.scrollX||0)-n)>2&&window.scrollTo({left:n,top:0,behavior:"auto"}),r!==x&&(x=r,ne())}else if(l==="VERTICAL_SCROLL"){let r=Math.round(window.scrollY||0),n=ae(Math.round(r/o),m),c=n!==x;c&&(x=n),(c||Math.abs(r-Mt)>=8)&&(Mt=r,ne())}},t)},{passive:!0});let Te=null;window.addEventListener("resize",()=>{Te!==null&&window.clearTimeout(Te),Te=window.setTimeout(()=>{Te=null,I=null;let{vw:t,vh:s}=z(),o=K(),r=l==="VERTICAL_SCROLL",n=r&&window.scrollY||0,c=r?Math.max(0,document.documentElement.scrollHeight-s):0,d=r&&n>0?De(o,t,s):null,f=d?d.getBoundingClientRect().top:void 0;if(Q&&xt(Q),r&&n>0){let{vh:g}=z(),b=Math.max(0,document.documentElement.scrollHeight-g),h=d&&d.isConnected&&f!==void 0?d.getBoundingClientRect().top-f:void 0,M=rt({oldScrollY:n,oldMaxScroll:c,newMaxScroll:b,anchorDeltaPx:h});window.scrollTo({top:M,left:0,behavior:"auto"})}ue(r?void 0:x,!0)},80)},{passive:!0});let Ue=null;document.addEventListener("selectionchange",()=>{Ue!==null&&window.clearTimeout(Ue),Ue=window.setTimeout(()=>{let t=window.getSelection(),s=t?t.toString().trim():"";if(!s||!t||t.rangeCount===0){X("selection",{active:!1,text:""});return}let o=t.getRangeAt(0),r=o.getBoundingClientRect(),{vw:n,vh:c}=z(),d=ot(r,n,c),f=K(),g=Wn(f,o.commonAncestorContainer),b=null;if(g){let h=Me.get(g),M=h?h.origText:Pe(g,!0),L=Pe(g,!1),E=h?h.elementPath:Ce(g);(M||L)&&(b={elementPath:E,originalText:M.slice(0,16e3),currentText:L.slice(0,16e3)})}X("selection",{active:!0,text:s.slice(0,1200),rect:d,paragraph:b})},90)});async function Et(){K();let t=document.fonts;t&&t.ready&&t.status==="loading"&&await Promise.race([t.ready.catch(()=>{}),new Promise(s=>window.setTimeout(s,160))]),pt(),X("ready",{schema:a})}document.readyState==="loading"?document.addEventListener("DOMContentLoaded",()=>{Et()},{once:!0}):Et()})();})();
