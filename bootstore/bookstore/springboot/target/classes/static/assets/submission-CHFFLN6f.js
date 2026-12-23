import{L as a}from"./index-PpfwFtLz.js";function n(u){const t=a(!1);return{submit:async(...s)=>{if(!t.value){t.value=!0;try{return await u(...s)}catch{}finally{t.value=!1}}},busy:t}}export{n as u};
