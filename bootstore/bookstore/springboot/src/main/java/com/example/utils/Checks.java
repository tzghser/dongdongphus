package com.example.utils;
import com.example.entity.Account;
import com.example.exception.CustomException;
public final class Checks {
 public static void require(boolean ok,String message){if(!ok)throw new CustomException("400",message);}
 public static void text(String value,int max,String label){require(value!=null&&!value.isBlank()&&value.length()<=max,label+"不能为空且长度不能超过"+max);}
 public static void password(String value){require(value!=null&&value.length()>=8&&value.length()<=64&&value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,"密码长度须为8至64位且UTF-8长度不超过72字节");}
 public static Account current(){Account a=TokenUtils.getCurrentUser();if(a==null)throw new CustomException("401","请重新登录");return a;}
 public static boolean admin(){return "ADMIN".equals(current().getRole());}
 public static void adminOnly(){if(!admin())throw new CustomException("403","无权执行此操作");}
 public static void owner(Integer id){require(admin()||current().getId().equals(id),"只能操作本人数据");}
 public static void contact(String phone,String email){require(phone==null||phone.isBlank()||phone.matches("^1[3-9]\\d{9}$"),"手机号格式错误");require(email==null||email.isBlank()||(email.length()<=100&&email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")),"邮箱格式错误");}
}
