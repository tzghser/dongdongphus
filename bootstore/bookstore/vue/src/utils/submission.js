import { ref } from 'vue'
export function useSubmission(action) {
  const busy=ref(false)
  const submit=async (...args)=>{if(busy.value)return;busy.value=true;try{return await action(...args)}catch{}finally{busy.value=false}}
  return {submit,busy}
}
