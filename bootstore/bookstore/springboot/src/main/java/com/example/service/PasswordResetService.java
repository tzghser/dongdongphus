package com.example.service;
import com.example.entity.User;
import com.example.mapper.UserMapper;
import com.example.utils.*;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.util.*;
@Service
public class PasswordResetService {
 @Resource private UserMapper users;
 @Value("${password-reset.demo:false}") private boolean demo;
 private java.time.Clock clock=java.time.Clock.systemUTC();
 public record Delivery(boolean simulated,String demoCode){}
 @Value("${MAIL_HOST:}") private String host;
 @Value("${MAIL_PORT:587}") private int port;
 @Value("${MAIL_USERNAME:}") private String username;
 @Value("${MAIL_PASSWORD:}") private String password;
 private record Code(String email,String value,long sent,int attempts){}
 private final Map<String,Code> codes=new HashMap<>();
 private final SecureRandom random=new SecureRandom();
 public synchronized Delivery send(String name,String email){
  Checks.text(name,50,"账号");Checks.text(email,100,"邮箱");Checks.contact(null,email);
  Checks.require(demo||(!host.isBlank()&&!username.isBlank()&&!password.isBlank()),"邮件服务未配置，请联系管理员配置邮箱服务");
  long now=clock.millis();codes.entrySet().removeIf(e->now-e.getValue().sent()>300000);
  Checks.require(codes.size()<10000,"请求繁忙，请稍后重试");
  Code old=codes.get(name);Checks.require(old==null||now-old.sent()>=60000,"请60秒后再发送验证码");
  User u=users.selectByUsername(name);Checks.require(u!=null&&email.equalsIgnoreCase(u.getEmail()),"账号与绑定邮箱不匹配");
  if(demo){
   codes.put(name,new Code(email,"123456",now,0));
   return new Delivery(true,"123456");
  }
  String value=String.format(java.util.Locale.ROOT,"%06d",random.nextInt(1000000));
  JavaMailSenderImpl sender=new JavaMailSenderImpl();sender.setHost(host);sender.setPort(port);sender.setUsername(username);sender.setPassword(password);
  Properties props=sender.getJavaMailProperties();props.setProperty("mail.smtp.auth","true");props.setProperty("mail.smtp.starttls.enable","true");props.setProperty("mail.smtp.starttls.required","true");props.setProperty("mail.smtp.connectiontimeout","5000");props.setProperty("mail.smtp.timeout","5000");props.setProperty("mail.smtp.writetimeout","5000");
  SimpleMailMessage mail=new SimpleMailMessage();mail.setFrom(username);mail.setTo(email);mail.setSubject("东东弗书店密码重置");mail.setText("您的验证码为："+value+"，5分钟内有效。如非本人操作，请忽略。");
  try{sender.send(mail);}catch(Exception ex){throw new com.example.exception.CustomException("500","邮件发送失败，请稍后重试或联系管理员");}
  codes.put(name,new Code(email,value,now,0));
  return new Delivery(false,null);
 }
 public synchronized void reset(String name,String email,String value,String newPassword){
  Checks.password(newPassword);Code c=codes.get(name);
  Checks.require(c!=null&&clock.millis()-c.sent()<300000,"验证码已过期，请重新获取");
  Checks.require(c.attempts()<5,"验证码错误次数过多，请重新获取");
  if(!c.email().equalsIgnoreCase(email==null?"":email)||!c.value().equals(value)){
   codes.put(name,new Code(c.email(),c.value(),c.sent(),c.attempts()+1));Checks.require(false,"验证码错误");
  }
  User u=users.selectByUsername(name);Checks.require(u!=null&&c.email().equalsIgnoreCase(u.getEmail()),"绑定邮箱已变更，请重新获取验证码");
  User patch=new User();patch.setId(u.getId());patch.setPassword(Passwords.hash(newPassword));users.updateById(patch);codes.remove(name);
 }
}
