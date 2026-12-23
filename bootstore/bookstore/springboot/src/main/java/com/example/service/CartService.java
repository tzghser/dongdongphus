package com.example.service;

import cn.hutool.core.date.DateUtil;
import com.example.entity.Account;
import com.example.entity.Cart;
import com.example.mapper.CartMapper;
import com.example.utils.TokenUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import com.example.utils.Checks;

/**
 * 业务层方法
 */
@Service
public class CartService {

    @Resource
    private CartMapper cartMapper;

    public void add(Cart cart) {
        cart.setId(null);cart.setUserId(Checks.current().getId());Checks.require(cart.getNum()!=null&&cart.getNum()>0&&cart.getNum()<=10000,"数量须为1至10000的整数");Checks.require(cart.getGoodsId()!=null,"请选择商品");
        // 如果用户加入过同样的商品到购物车的话  那就更新商品的数量即可
        Cart dbCart = cartMapper.selectByUserIdAndGoodsId(cart.getUserId(), cart.getGoodsId());
        if (dbCart != null) {
            dbCart.setNum(cart.getNum() + dbCart.getNum());
            cartMapper.updateById(dbCart);
        } else {
            cartMapper.insert(cart);
        }
    }

    public void updateById(Cart cart) {
        Cart old=selectById(cart.getId());cart.setUserId(old.getUserId());cart.setGoodsId(old.getGoodsId());Checks.require(cart.getNum()!=null&&cart.getNum()>0&&cart.getNum()<=10000,"数量须为1至10000的整数");Checks.require(cart.getGoodsId()!=null,"请选择商品");
        cartMapper.updateById(cart);
    }

    public void deleteById(Integer id) {
        selectById(id);
        cartMapper.deleteById(id);
    }

    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            deleteById(id);
        }
    }

    public Cart selectById(Integer id) {
        Cart item=cartMapper.selectById(id);Checks.require(item!=null,"记录不存在");Checks.owner(item.getUserId());return item;
    }

    public List<Cart> selectAll(Cart cart) {
        if(cart==null)cart=new Cart();if(!Checks.admin())cart.setUserId(Checks.current().getId());
        return cartMapper.selectAll(cart);
    }

    public PageInfo<Cart> selectPage(Cart cart, Integer pageNum, Integer pageSize) {
        com.example.utils.Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
        if(cart==null)cart=new Cart();if(!Checks.admin())cart.setUserId(Checks.current().getId());
        PageHelper.startPage(pageNum, pageSize);
        List<Cart> list = cartMapper.selectAll(cart);
        return PageInfo.of(list);
    }

}
