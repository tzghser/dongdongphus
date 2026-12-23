package com.example.service;

import com.example.entity.*;
import com.example.mapper.*;
import com.example.utils.*;
import com.example.exception.CustomException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.mockito.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SafetyTest {
 private OrdersService service;
 private OrdersMapper orders;
 private UserMapper users;
 private GoodsMapper goods;
 private OrderDetailMapper details;
 private MockedStatic<TokenUtils> token;
 private User me;
 @BeforeEach void setup(){
  me=new User();me.setId(1);me.setRole("USER");me.setAccount(new BigDecimal("100.00"));
  token=mockStatic(TokenUtils.class);token.when(TokenUtils::getCurrentUser).thenReturn(me);
  service=new OrdersService();orders=mock(OrdersMapper.class);users=mock(UserMapper.class);goods=mock(GoodsMapper.class);details=mock(OrderDetailMapper.class);
  ReflectionTestUtils.setField(service,"ordersMapper",orders);ReflectionTestUtils.setField(service,"userMapper",users);ReflectionTestUtils.setField(service,"goodsMapper",goods);ReflectionTestUtils.setField(service,"orderDetailMapper",details);
  when(users.lockById(1)).thenReturn(me);
 }
 @AfterEach void close(){token.close();}
 private Orders order(String status){Orders o=new Orders();o.setId(10);o.setUserId(1);o.setTotal(new BigDecimal("30.00"));o.setStatus(status);when(orders.lockById(10)).thenReturn(o);doAnswer(a->{o.setStatus(((Orders)a.getArgument(0)).getStatus());return null;}).when(orders).updateById(any());return o;}
 @Test void paymentCannotRepeat(){Orders o=order("待支付");service.pay(10);assertEquals("待发货",o.getStatus());assertThrows(CustomException.class,()->service.pay(10));verify(users,times(1)).updateAccount(1,new BigDecimal("-30.00"));}
 @Test void paymentRejectsAnotherUser(){order("待支付").setUserId(2);assertThrows(CustomException.class,()->service.pay(10));verify(users,never()).updateAccount(any(),any());}
 @Test void paymentRejectsInsufficientBalance(){order("待支付");me.setAccount(BigDecimal.ZERO);assertThrows(CustomException.class,()->service.pay(10));verify(orders,never()).updateById(any());}
 @Test void cancellationRestoresOnce(){order("待支付");OrderDetail d=new OrderDetail();d.setGoodsId(4);d.setNum(2);when(details.selectByOrderId(10)).thenReturn(List.of(d));Orders input=new Orders();input.setId(10);input.setStatus("已取消");service.updateById(input);assertThrows(CustomException.class,()->service.updateById(input));verify(goods,times(1)).restore(4,2);}
 @Test void completionCountsOnce(){order("待收货");OrderDetail d=new OrderDetail();d.setGoodsId(4);d.setNum(2);when(details.selectByOrderId(10)).thenReturn(List.of(d));Orders input=new Orders();input.setId(10);input.setStatus("已完成");service.updateById(input);assertThrows(CustomException.class,()->service.updateById(input));verify(goods,times(1)).sold(4,2);}
 @Test void userCannotShip(){order("待发货");Orders input=new Orders();input.setId(10);input.setStatus("待收货");assertThrows(CustomException.class,()->service.updateById(input));}
 @Test void checkoutRejectsEmpty(){assertThrows(CustomException.class,()->service.add(1,List.of()));}
 @Test void checkoutRejectsNegativeQuantity(){
  AddressMapper addresses=mock(AddressMapper.class);CartMapper carts=mock(CartMapper.class);ReflectionTestUtils.setField(service,"addressMapper",addresses);ReflectionTestUtils.setField(service,"cartMapper",carts);
  Address address=new Address();address.setUserId(1);when(addresses.selectById(1)).thenReturn(address);Cart cart=new Cart();cart.setId(3);cart.setUserId(1);cart.setNum(-2);cart.setGoodsId(4);when(carts.selectById(3)).thenReturn(cart);
  assertThrows(CustomException.class,()->service.add(1,List.of(cart)));verify(goods,never()).reserve(any(),any());
 }
 @Test void passwordsNeverSerialize() throws Exception {
  for(Account a:List.of(new User(),new Admin(),new Account())){a.setPassword("secret");assertFalse(new ObjectMapper().writeValueAsString(a).contains("secret"));}
  User user=new ObjectMapper().readValue("{\"password\":\"secret\"}",User.class);assertEquals("secret",user.getPassword());
 }
 @Test void legacyPasswordAndHash(){assertTrue(Passwords.matches("1234","1234"));String hash=Passwords.hashLegacy("1234");assertTrue(Passwords.matches("1234",hash));assertFalse(Passwords.matches("wrong",hash));assertThrows(CustomException.class,()->Passwords.hash("short"));}
 @Test void profileCannotChangeSensitiveFields(){
  UserService svc=new UserService();ReflectionTestUtils.setField(svc,"userMapper",users);User input=new User();input.setId(1);input.setName("Test");input.setRole("ADMIN");input.setPassword("changed");input.setAccount(new BigDecimal("9999"));svc.updateById(input);
  ArgumentCaptor<User> saved=ArgumentCaptor.forClass(User.class);verify(users).updateById(saved.capture());assertNull(saved.getValue().getPassword());assertNull(saved.getValue().getRole());assertNull(saved.getValue().getAccount());
 }
 @Test void unconfiguredEmailIsExplicit(){PasswordResetService svc=new PasswordResetService();ReflectionTestUtils.setField(svc,"host","");ReflectionTestUtils.setField(svc,"username","");ReflectionTestUtils.setField(svc,"password","");assertThrows(CustomException.class,()->svc.send("test","test@example.com"));}
 @Test void resetCodeRateLimitAndSingleUse(){
  PasswordResetService svc=new PasswordResetService();ReflectionTestUtils.setField(svc,"users",users);ReflectionTestUtils.setField(svc,"host","smtp.example.com");ReflectionTestUtils.setField(svc,"port",587);ReflectionTestUtils.setField(svc,"username","sender@example.com");ReflectionTestUtils.setField(svc,"password","configured");
  User u=new User();u.setId(1);u.setEmail("test@example.com");when(users.selectByUsername("test")).thenReturn(u);
  try(MockedConstruction<JavaMailSenderImpl> mail=mockConstruction(JavaMailSenderImpl.class,(m,c)->when(m.getJavaMailProperties()).thenReturn(new Properties()))){
   svc.send("test","test@example.com");assertThrows(CustomException.class,()->svc.send("test","test@example.com"));ArgumentCaptor<SimpleMailMessage> message=ArgumentCaptor.forClass(SimpleMailMessage.class);verify(mail.constructed().get(0)).send(message.capture());String code=message.getValue().getText().replaceAll(".*验证码为：([0-9]{6}).*","$1");
   assertThrows(CustomException.class,()->svc.reset("test","test@example.com","wrong","newpass123"));svc.reset("test","test@example.com",code,"newpass123");assertThrows(CustomException.class,()->svc.reset("test","test@example.com",code,"newpass123"));
   ArgumentCaptor<User> saved=ArgumentCaptor.forClass(User.class);verify(users).updateById(saved.capture());assertTrue(Passwords.matches("newpass123",saved.getValue().getPassword()));
  }
 }
}
