import { ElMessage } from 'element-plus'
export function profileValid(f){
 if(!f.name?.trim()||f.name.length>50){ElMessage.warning('请输入50字以内的姓名');return false}
 if(f.phone&&!/^1[3-9]\d{9}$/.test(f.phone)){ElMessage.warning('手机号格式错误');return false}
 if(f.email&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.email)){ElMessage.warning('邮箱格式错误');return false}
 return true
}
export function addressValid(f){if(!f.name?.trim()||f.name.length>50||!f.address?.trim()||f.address.length>200||!/^1[3-9]\d{9}$/.test(f.phone||'')){ElMessage.warning('请填写收货人、有效手机号和200字以内的地址');return false}return true}
export function goodsValid(f){if(!f.name?.trim()||f.name.length>100||!f.categoryId||!f.status||f.price==null||String(f.price).trim()===''||!Number.isFinite(Number(f.price))||Number(f.price)<0||!/^\d+(\.\d{1,2})?$/.test(String(f.price))||f.store==null||String(f.store).trim()===''||!Number.isInteger(Number(f.store))||Number(f.store)<0||f.discount==null||String(f.discount).trim()===''||!Number.isFinite(Number(f.discount))||Number(f.discount)<0||Number(f.discount)>1){ElMessage.warning('请完善图书信息；价格非负且最多两位小数，库存为非负整数，折扣为0至1');return false}return true}
