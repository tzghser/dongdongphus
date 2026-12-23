package com.example.utils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public final class Passwords {
 private static final BCryptPasswordEncoder ENCODER=new BCryptPasswordEncoder();
 public static boolean encoded(String p){return p!=null&&p.startsWith("$2");}
 public static String hashLegacy(String p){return ENCODER.encode(p);}
 public static String hash(String p){Checks.password(p);return ENCODER.encode(p);}
 public static boolean matches(String raw,String saved){return raw!=null&&saved!=null&&(encoded(saved)?ENCODER.matches(raw,saved):saved.equals(raw));}
}
