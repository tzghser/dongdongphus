package com.example.service;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.example.entity.*;
import com.example.mapper.*;
import com.example.utils.*;
import com.github.pagehelper.*;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;
@Service
public class OrdersService {
 @Resource private OrdersMapper ordersMapper;
 @Resource private AddressMapper addressMapper;
 @Resource private GoodsMapper goodsMapper;
 @Resource private CartMapper cartMapper;
 @Resource private UserMapper userMapper;
 @Resource private OrderDetailMapper orderDetailMapper;
 @Transactional
 public void add(Integer addressId,List<Cart> carts){
  Account me=Checks.current();Checks.require("USER".equals(me.getRole()),"请使用普通用户账号下单");
  Checks.require(carts!=null&&!carts.isEmpty()&&carts.size()<=100,"请选择1至100项商品");
  // Serialize checkout for one user and always lock user before order in payment.
  userMapper.lockById(me.getId());
  Address address=addressMapper.selectById(addressId);Checks.require(address!=null&&me.getId().equals(address.getUserId()),"收货地址无效");
  List<Cart> selected=new ArrayList<>();Set<Integer> seen=new HashSet<>();
  for(Cart item:carts){
   Checks.require(item.getId()!=null&&seen.add(item.getId()),"购物车条目无效或重复");
   Cart cart=cartMapper.selectById(item.getId());Checks.require(cart!=null&&me.getId().equals(cart.getUserId()),"购物车条目不属于本人");
   Checks.require(cart.getNum()!=null&&cart.getNum()>0&&cart.getNum()<=10000,"购买数量无效");selected.add(cart);
  }
  createOrder(me,addressId,selected,true);
 }
 @Transactional
 public void buyNow(Integer addressId,Integer goodsId,Integer num){
  Account me=Checks.current();Checks.require("USER".equals(me.getRole()),"请使用普通用户账号下单");
  Checks.require(goodsId!=null&&goodsId>0,"请选择有效图书");
  Checks.require(num!=null&&num>0&&num<=10000,"购买数量须为1至10000的整数");
  userMapper.lockById(me.getId());
  Address address=addressMapper.selectById(addressId);
  Checks.require(address!=null&&me.getId().equals(address.getUserId()),"收货地址无效");
  Cart item=new Cart();item.setGoodsId(goodsId);item.setNum(num);
  List<Cart> selected=new ArrayList<>();selected.add(item);
  createOrder(me,addressId,selected,false);
 }
 private void createOrder(Account me,Integer addressId,List<Cart> selected,boolean clearCart){
  selected.sort(Comparator.comparing(Cart::getGoodsId));
  BigDecimal total=BigDecimal.ZERO;List<OrderDetail> details=new ArrayList<>();
  for(Cart cart:selected){
   Goods g=goodsMapper.lockById(cart.getGoodsId());Checks.require(g!=null&&"上架".equals(g.getStatus()),"商品不存在或已下架");
   Checks.require(g.getPrice()!=null&&g.getPrice().signum()>=0,"商品价格无效");
   BigDecimal discount=g.getDiscount()==null?BigDecimal.ONE:g.getDiscount();Checks.require(discount.signum()>=0&&discount.compareTo(BigDecimal.ONE)<=0,"商品折扣无效");
   Checks.require(goodsMapper.reserve(g.getId(),cart.getNum())==1,"商品库存不足");
   BigDecimal price=g.getPrice().multiply(discount).setScale(2,RoundingMode.HALF_UP);
   total=total.add(price.multiply(BigDecimal.valueOf(cart.getNum())));
   OrderDetail d=new OrderDetail();d.setGoodsId(g.getId());d.setGoodsName(g.getName());d.setGoodsImg(g.getImg());d.setNum(cart.getNum());d.setPrice(g.getPrice());d.setDiscount(discount);details.add(d);
  }
  Orders order=new Orders();order.setUserId(me.getId());order.setAddressId(addressId);order.setOrderNo(IdUtil.getSnowflakeNextIdStr());order.setTime(DateUtil.now());order.setStatus("待支付");order.setTotal(total);order.setName(details.get(0).getGoodsName()+"等"+details.size()+"项商品");ordersMapper.insert(order);
  for(OrderDetail d:details){d.setOrderId(order.getId());orderDetailMapper.insert(d);}
  if(clearCart)for(Cart c:selected)cartMapper.deleteById(c.getId());
 }
 @Transactional
 public void updateById(Orders input){
  Checks.require(input.getId()!=null,"缺少订单编号");Orders old=ordersMapper.lockById(input.getId());Checks.require(old!=null,"订单不存在");
  String target=input.getStatus();boolean admin=Checks.admin();
  if("已取消".equals(target)){Checks.require(Checks.current().getId().equals(old.getUserId())||admin,"只能操作本人订单");Checks.require("待支付".equals(old.getStatus()),"仅待支付订单可以取消");
   for(OrderDetail d:orderDetailMapper.selectByOrderId(old.getId()))goodsMapper.restore(d.getGoodsId(),d.getNum());
  }else if("待收货".equals(target)){Checks.adminOnly();Checks.require("待发货".equals(old.getStatus()),"仅待发货订单可以发货");
  }else if("已完成".equals(target)){Checks.require(Checks.current().getId().equals(old.getUserId()),"只能确认本人的订单");Checks.require("待收货".equals(old.getStatus()),"仅待收货订单可以确认收货");for(OrderDetail d:orderDetailMapper.selectByOrderId(old.getId()))goodsMapper.sold(d.getGoodsId(),d.getNum());
  }else{Checks.require(false,"不允许的订单状态变更");}
  Orders patch=new Orders();patch.setId(old.getId());patch.setStatus(target);ordersMapper.updateById(patch);
 }
 @Transactional
 public void pay(Integer id){
  Account me=Checks.current();Checks.require("USER".equals(me.getRole()),"请使用普通用户账号支付");
  User user=userMapper.lockById(me.getId());Orders order=ordersMapper.lockById(id);
  Checks.require(order!=null&&me.getId().equals(order.getUserId()),"订单不存在或不属于本人");Checks.require("待支付".equals(order.getStatus()),"订单已支付或不可支付");
  Checks.require(order.getTotal()!=null&&order.getTotal().signum()>=0,"订单金额无效");Checks.require(user.getAccount()!=null&&user.getAccount().compareTo(order.getTotal())>=0,"余额不足，请模拟充值");
  userMapper.updateAccount(user.getId(),order.getTotal().negate());Orders patch=new Orders();patch.setId(id);patch.setStatus("待发货");ordersMapper.updateById(patch);
 }
 public void deleteById(Integer id){Checks.require(false,"为保留交易记录，不支持删除订单");}
 public void deleteBatch(List<Integer> ids){Checks.require(false,"为保留交易记录，不支持删除订单");}
 public Orders selectById(Integer id){Orders o=ordersMapper.selectById(id);Checks.require(o!=null,"订单不存在");Checks.owner(o.getUserId());return o;}
 private Orders scope(Orders o){if(o==null)o=new Orders();if(!Checks.admin())o.setUserId(Checks.current().getId());return o;}
 public List<Orders> selectAll(Orders o){return ordersMapper.selectAll(scope(o));}
 public PageInfo<Orders> selectPage(Orders o,Integer pageNum,Integer pageSize){
  Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
  // Resolve the logged-in user before enabling PageHelper: authentication queries also access MyBatis.
  Orders filter=scope(o);
  PageInfo<Orders> result;
  try(Page<Orders> page=PageHelper.startPage(pageNum,pageSize)){
   result=PageInfo.of(ordersMapper.selectAll(filter));
  }
  // Keep order detail queries outside the pagination context and retain the order total.
  for(Orders order:result.getList())order.setOrderDetailList(orderDetailMapper.selectByOrderId(order.getId()));
  return result;
 }

 public List<Orders> selectByDate(String date){Checks.adminOnly();return ordersMapper.selectByDate(date);}
}
